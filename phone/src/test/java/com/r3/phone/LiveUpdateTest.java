package com.r3.phone;

import android.content.Context;
import android.content.pm.PackageInfo;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowLooper;
import org.robolectric.shadows.ShadowPackageManager;

import java.io.File;
import java.security.MessageDigest;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import com.r3.common.Updater;

import static org.junit.Assert.*;

/**
 * Drives the shipped updater against the live feed, as a phone on an older build would: it must see
 * the new version, download it and get the file the feed describes.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class LiveUpdateTest {

    private static final String FEED = "https://rokaandrola-source.github.io/3r-phone/update.json";

    @Test public void seesAndDownloadsTheLiveRelease() throws Exception {
        Context c = RuntimeEnvironment.getApplication();
        ShadowPackageManager spm = Shadows.shadowOf(c.getPackageManager());
        PackageInfo pi = spm.getInternalMutablePackageInfo(c.getPackageName());
        pi.versionCode = 9;                         // a phone one build behind the live feed

        final Updater.Info[] got = new Updater.Info[1];
        final String[] err = new String[1];
        final CountDownLatch checked = new CountDownLatch(1);
        Updater.check(c, FEED, (info, e) -> { got[0] = info; err[0] = e; checked.countDown(); });
        pump(checked, 25000);
        assertNull("check failed: " + err[0], err[0]);
        assertNotNull("a phone one build behind did not see the live release", got[0]);
        assertEquals(10, got[0].code);
        assertEquals("1.0.9", got[0].name);
        System.out.println("LIVE check -> " + got[0].code + " " + got[0].name + " " + got[0].url);

        final File[] file = new File[1];
        final String[] derr = new String[1];
        final CountDownLatch done = new CountDownLatch(1);
        Updater.download(c, got[0], (g, t, sp, eta, r) -> {}, (f, e, cancelled) -> { file[0] = f; derr[0] = e; done.countDown(); });
        pump(done, 60000);
        assertNull("download failed: " + derr[0], derr[0]);
        assertNotNull(file[0]);
        assertTrue("downloaded file is empty", file[0].length() > 1000000);
        assertEquals("the downloaded apk does not match the feed's sha256", got[0].sha256, sha256(file[0]));
        System.out.println("LIVE download -> " + file[0].getAbsolutePath() + " " + file[0].length() + " bytes");
    }

    private static void pump(CountDownLatch l, long ms) throws Exception {
        long end = System.currentTimeMillis() + ms;
        while (l.getCount() > 0 && System.currentTimeMillis() < end) {
            Thread.sleep(100);
            ShadowLooper.idleMainLooper();
        }
        assertTrue("timed out waiting for the network", l.await(1, TimeUnit.SECONDS));
    }

    private static String sha256(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        java.io.FileInputStream in = new java.io.FileInputStream(f);
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        in.close();
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b));
        return sb.toString();
    }
}
