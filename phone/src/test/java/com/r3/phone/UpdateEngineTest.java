package com.r3.phone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.r3.common.Updater;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.MessageDigest;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/** The download engine against a real HTTP server: streaming, resume after a break, speed and eta. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class UpdateEngineTest {

    private static final int SIZE = 4_000_000;
    private static final byte[] PAYLOAD = new byte[SIZE];

    static {
        for (int i = 0; i < SIZE; i++) PAYLOAD[i] = (byte) (i * 31 + 7);
    }

    private ServerSocket server;
    private Thread acceptor;
    private String url;
    private final AtomicInteger rangeRequests = new AtomicInteger();
    private final AtomicInteger fullRequests = new AtomicInteger();

    @Before public void up() throws Exception {
        File part = new File(RuntimeEnvironment.getApplication().getCacheDir(), "update.apk.part");
        if (part.exists()) part.delete();
        File done = new File(RuntimeEnvironment.getApplication().getCacheDir(), "update.apk");
        if (done.exists()) done.delete();

        server = new ServerSocket(0, 20, java.net.InetAddress.getByName("127.0.0.1"));
        acceptor = new Thread(() -> {
            while (!server.isClosed()) {
                try {
                    Socket s = server.accept();
                    new Thread(() -> serve(s)).start();
                } catch (Exception e) { return; }
            }
        }, "test-http");
        acceptor.setDaemon(true);
        acceptor.start();
        url = "http://127.0.0.1:" + server.getLocalPort() + "/update.apk";
    }

    /** A one-request HTTP/1.0 responder that honours Range, so the resume path is really exercised. */
    private void serve(Socket s) {
        try (Socket sock = s) {
            BufferedReader in = new BufferedReader(new InputStreamReader(sock.getInputStream(), "UTF-8"));
            String line = in.readLine();
            int start = 0;
            String l;
            while ((l = in.readLine()) != null && !l.isEmpty()) {
                if (l.toLowerCase().startsWith("range: bytes=")) {
                    rangeRequests.incrementAndGet();
                    start = Integer.parseInt(l.substring(l.indexOf('=') + 1).split("-")[0].trim());
                }
            }
            if (line == null) return;
            if (start == 0) fullRequests.incrementAndGet();
            int len = SIZE - start;
            OutputStream out = sock.getOutputStream();
            String head = "HTTP/1.1 " + (start > 0 ? "206 Partial Content" : "200 OK") + "\r\n"
                    + "Content-Type: application/octet-stream\r\n"
                    + "Accept-Ranges: bytes\r\n"
                    + "Content-Length: " + len + "\r\n"
                    + (start > 0 ? "Content-Range: bytes " + start + "-" + (SIZE - 1) + "/" + SIZE + "\r\n" : "")
                    + "Connection: close\r\n\r\n";
            out.write(head.getBytes("UTF-8"));
            int off = start;
            while (off < SIZE) {
                int n = Math.min(16_384, SIZE - off);
                out.write(PAYLOAD, off, n);
                out.flush();
                off += n;
                try { Thread.sleep(2); } catch (InterruptedException ignored) { return; }
            }
        } catch (Exception ignored) {}
    }

    @After public void down() { try { if (server != null) server.close(); } catch (Exception ignored) {} }

    /** Robolectric's main looper is paused: the posted progress callbacks need pumping. */
    private static void await(CountDownLatch l, String what) throws Exception {
        long end = System.currentTimeMillis() + 25_000;
        while (l.getCount() > 0 && System.currentTimeMillis() < end) {
            Thread.sleep(20);
            org.robolectric.shadows.ShadowLooper.idleMainLooper();
        }
        assertTrue(what + " timed out", l.await(2, TimeUnit.SECONDS));
    }

    private static String sha256(byte[] b) throws Exception {
        StringBuilder s = new StringBuilder();
        for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", x));
        return s.toString();
    }

    private Updater.Info info() throws Exception {
        Updater.Info i = new Updater.Info();
        i.code = 2;
        i.name = "1.0.1";
        i.url = url;
        i.size = SIZE;
        i.sha256 = sha256(PAYLOAD);
        return i;
    }

    /** A broken transfer keeps what arrived, and the next attempt asks only for the rest. */
    @Test public void aBrokenDownloadResumesWhereItStopped() throws Exception {
        final CountDownLatch first = new CountDownLatch(1);
        final AtomicReference<Boolean> cancelled = new AtomicReference<>(false);
        Updater.Task task = Updater.download(RuntimeEnvironment.getApplication(), info(),
                (got, total, speed, eta, resumed) -> {}, (file, err, wasCancelled) -> {
                    cancelled.set(wasCancelled);
                    first.countDown();
                });
        Thread.sleep(60);
        task.cancel();
        await(first, "the first attempt");
        assertEquals(Boolean.TRUE, cancelled.get());
        File part = new File(RuntimeEnvironment.getApplication().getCacheDir(), "update.apk.part");
        assertTrue("the part file must stay for the next attempt", part.exists());
        long have = part.length();
        assertTrue("nothing was written before the break", have > 0);
        assertTrue("the break happened after the start, not at the end", have < SIZE);

        // second attempt: it must continue from 'have', not from zero
        final CountDownLatch second = new CountDownLatch(1);
        final AtomicReference<String> err = new AtomicReference<>();
        final AtomicReference<Long> firstGot = new AtomicReference<>(0L);
        final AtomicReference<Long> speedSeen = new AtomicReference<>(0L);
        final AtomicReference<Long> etaSeen = new AtomicReference<>(-2L);
        Updater.download(RuntimeEnvironment.getApplication(), info(),
                (got, total, speed, eta, resumed) -> {
                    if (firstGot.get() == 0L) {
                        firstGot.set(got);
                        speedSeen.set(speed);
                        etaSeen.set(eta);
                    }
                    assertTrue("progress must never go backwards", got <= total);
                }, (file, e, wasCancelled) -> { err.set(e); second.countDown(); });
        await(second, "the second attempt");
        assertEquals("the resume must ask the server for the rest only", 1, rangeRequests.get());
        assertEquals("the first attempt should have been a plain full request", 1, fullRequests.get());
        assertTrue("the first progress of the second run starts where the first stopped, was " + firstGot.get(),
                firstGot.get() >= have);
        // The bytes assembled correctly: the only thing left to fail is that this is not a real APK.
        assertNotNull("the download reported no error at all", err.get());
        assertTrue("sha256 must pass before the package check, got: " + err.get(),
                err.get().contains("not an update for this app"));
    }

    /** Speed and time-left are real numbers while bytes are moving. */
    @Test public void progressCarriesSpeedAndTimeLeft() throws Exception {
        final CountDownLatch done = new CountDownLatch(1);
        final AtomicReference<Long> speed = new AtomicReference<>(0L), eta = new AtomicReference<>(-99L);
        Updater.download(RuntimeEnvironment.getApplication(), info(), (got, total, sp, e, resumed) -> {
            if (sp > 0) speed.set(sp);
            if (e >= 0) eta.set(e);
        }, (file, err, cancelled) -> done.countDown());
        await(done, "the download");
        assertTrue("a moving download must report a speed, got " + speed.get(), speed.get() > 0);
        assertTrue("and a time left that is never negative, got " + eta.get(), eta.get() >= 0);
    }

    /** The eta rule on its own. */
    @Test public void etaIsTheRemainingBytesAtTheCurrentSpeed() {
        assertEquals(4000, Updater.eta(0, 1_000_000, 250_000, 0));
        assertEquals(0, Updater.eta(1_000_000, 1_000_000, 250_000, 0));
        assertEquals(-1, Updater.eta(0, -1, 250_000, 0));
        assertEquals(-1, Updater.eta(0, 1_000_000, 0, 0));
    }
}
