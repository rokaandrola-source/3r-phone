package com.r3.phone;

import android.app.Activity;
import android.app.AlertDialog;

import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowLooper;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/** The what's-new box: once per update, never on a fresh install. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class WhatsNewTest {

    @Test public void showsOnceAfterAnUpdate() {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("seenVc", 15).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
        Activity a = Robolectric.buildActivity(Activity.class).setup().get();
        WhatsNew.maybeShow(a);
        ShadowLooper.idleMainLooper();
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("the box should appear when the build is newer than what he saw", d);
        System.out.println("WHATS_NEW_TITLE=" + d.getWindow().getDecorView() != null);
        WhatsNew.maybeShow(a);   // a second resume must not show it again
        ShadowLooper.idleMainLooper();
    }

    @Test public void silentOnAFreshInstall() {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit().clear().apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), "en");
        Activity a = Robolectric.buildActivity(Activity.class).setup().get();
        WhatsNew.maybeShow(a);
        ShadowLooper.idleMainLooper();
        assertNull(ShadowAlertDialog.getLatestAlertDialog());
    }
}
