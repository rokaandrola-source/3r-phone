package com.r3.phone;

import com.r3.common.Supporters;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

/**
 * The supporters list must survive Google's redirect and must never overwrite a good cache with junk.
 * A tiny socket server stands in for the Apps Script endpoint.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class SupportersFetchTest {
    private ServerSocket server;
    private Thread worker;
    private volatile String mode = "redirect";

    @Before public void up() throws Exception {
        server = new ServerSocket(0, 20, InetAddress.getByName("127.0.0.1"));
        worker = new Thread(() -> {
            while (!server.isClosed()) {
                try (Socket s = server.accept()) {
                    BufferedReader in = new BufferedReader(new InputStreamReader(s.getInputStream()));
                    String req = in.readLine();
                    String l;
                    while ((l = in.readLine()) != null && !l.isEmpty()) { /* drain */ }
                    String path = req == null ? "" : req.split(" ")[1];
                    String resp;
                    if (path.startsWith("/exec") && "redirect".equals(mode)) {
                        resp = "HTTP/1.1 302 Found\r\nLocation: http://127.0.0.1:" + server.getLocalPort()
                                + "/real\r\nContent-Length: 0\r\nConnection: close\r\n\r\n";
                    } else if (path.startsWith("/empty")) {
                        String body = "{\"supporters\":[]}";
                        resp = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: "
                                + body.getBytes("UTF-8").length + "\r\nConnection: close\r\n\r\n" + body;
                    } else if (path.startsWith("/real")) {
                        String body = "{\"supporters\":[{\"name\":\"Mohamed\",\"amount\":100}]}";
                        resp = "HTTP/1.1 200 OK\r\nContent-Type: application/json\r\nContent-Length: "
                                + body.getBytes("UTF-8").length + "\r\nConnection: close\r\n\r\n" + body;
                    } else {
                        String body = "{\"ok\":true}";
                        resp = "HTTP/1.1 200 OK\r\nContent-Length: " + body.getBytes("UTF-8").length
                                + "\r\nConnection: close\r\n\r\n" + body;
                    }
                    OutputStream os = s.getOutputStream();
                    os.write(resp.getBytes("UTF-8"));
                    os.flush();
                } catch (Exception ignored) {}
            }
        }, "fake-endpoint");
        worker.setDaemon(true);
        worker.start();
    }

    @After public void down() throws Exception { if (server != null) server.close(); }

    private String url() { return "http://127.0.0.1:" + server.getLocalPort() + "/exec"; }

    /** Robolectric pauses the main looper, so the callback only runs when we pump it. */
    private static boolean await(CountDownLatch latch) throws Exception {
        for (int i = 0; i < 200 && latch.getCount() > 0; i++) {
            ShadowLooper.idleMainLooper();
            Thread.sleep(50);
        }
        ShadowLooper.idleMainLooper();
        return latch.await(1, TimeUnit.SECONDS);
    }

    @Test public void followsRedirectAndReturnsTheList() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger size = new AtomicInteger(-1);
        AtomicBoolean ok = new AtomicBoolean(false);
        Supporters.load(RuntimeEnvironment.getApplication(), url(), (list, good) -> {
            size.set(list.size());
            ok.set(good);
            latch.countDown();
        });
        assertTrue("no callback", await(latch));
        assertEquals(1, size.get());
        assertTrue(ok.get());
    }

    /** Nobody has supported yet: the list is empty, and that is a good answer, not a failure. */
    @Test public void anEmptyListIsAnAnswer() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger size = new AtomicInteger(-1);
        AtomicBoolean ok = new AtomicBoolean(false);
        Supporters.load(RuntimeEnvironment.getApplication(),
                "http://127.0.0.1:" + server.getLocalPort() + "/empty", (list, good) -> {
                    size.set(list.size());
                    ok.set(good);
                    latch.countDown();
                });
        assertTrue("no callback", await(latch));
        assertTrue("an empty list must count as a good answer", ok.get());
        assertEquals(0, size.get());
    }

    /** The endpoint the app actually calls, as a phone on a normal network would reach it. */
    @Test public void theLiveEndpointAnswers() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicBoolean ok = new AtomicBoolean(false);
        AtomicInteger size = new AtomicInteger(-1);
        Supporters.load(RuntimeEnvironment.getApplication(), AppInfo.SUPPORTERS_URL, (list, good) -> {
            ok.set(good);
            size.set(list.size());
            latch.countDown();
        });
        for (int i = 0; i < 400 && latch.getCount() > 0; i++) {
            ShadowLooper.idleMainLooper();
            Thread.sleep(50);
        }
        assertTrue("the live endpoint gave no answer", latch.await(1, TimeUnit.SECONDS));
        assertTrue("the live endpoint must count as a good answer", ok.get());
        System.out.println("LIVE supporters -> " + size.get() + " entries, ok=" + ok.get());
    }

    @Test public void junkResponseNeverCountsAsAnEmptyList() throws Exception {
        mode = "junk";
        CountDownLatch latch = new CountDownLatch(1);
        AtomicBoolean ok = new AtomicBoolean(true);
        Supporters.load(RuntimeEnvironment.getApplication(), url(), (list, good) -> {
            ok.set(good);
            latch.countDown();
        });
        assertTrue("no callback", await(latch));
        assertFalse("junk must not be treated as a good empty list", ok.get());
    }
}
