package com.r3.phone.admin;

import android.app.Activity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33)
public class AdminSmokeTest {

    @Test public void startsWithoutACrash() {
        Activity a = Robolectric.buildActivity(MainActivity.class).setup().get();
        assertNotNull(a);
        assertNotNull(a.findViewById(android.R.id.content));
    }

    @Test public void shippedCalmSagePackageIsAccepted() throws Exception {
        java.io.File f = new java.io.File("../themes/calm-sage.3rtheme");
        assertTrue("theme file missing", f.exists());
        StringBuilder sb = new StringBuilder();
        java.io.BufferedReader br = new java.io.BufferedReader(new java.io.FileReader(f));
        String l;
        while ((l = br.readLine()) != null) sb.append(l).append('\n');
        br.close();
        com.r3.common.Theme t = com.r3.common.Theme.parse(sb.toString());
        assertTrue(t.error == null ? "ok" : t.error, t.ok());
        assertTrue(t.id.equals("calm-sage"));
    }
}
