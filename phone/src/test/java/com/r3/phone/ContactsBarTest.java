package com.r3.phone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.robolectric.Shadows.shadowOf;

import android.app.Activity;
import android.app.Application;
import android.view.View;

import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

/**
 * The yellow bar on the Phone screen: one tap asks for the permission, and the bar is gone the moment
 * the permission is given, without the screen being rebuilt.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class ContactsBarTest {

    private Application app() {
        Application app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().putString("lang", "ar").putBoolean(Tour.KEY_DONE, true)
                .putBoolean("askedContacts", false).apply();
        Loc.setMode(app, "ar");
        return app;
    }

    private View bar(Activity a) {
        return a.getWindow().getDecorView().findViewWithTag("contacts:banner");
    }

    /**
     * One tap is never a dead tap: it asks the system for the permission while the system still
     * shows its dialog, and otherwise opens the app's own settings page. Robolectric always reports
     * that the system will not ask again, so this test accepts either route and names both.
     */
    @Test public void oneTapAsksOrOpensSettings() {
        Application app = app();
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View b = bar(a);
        assertNotNull("the bar is shown while contacts are off", b);
        shadowOf(a).clearNextStartedActivities();
        b.performClick();
        org.robolectric.shadows.ShadowActivity.PermissionsRequest asked = shadowOf(a).getLastRequestedPermission();
        boolean asks = asked != null && java.util.Arrays.asList(asked.requestedPermissions)
                .contains(android.Manifest.permission.READ_CONTACTS);
        android.content.Intent next = shadowOf(a).getNextStartedActivity();
        boolean toSettings = next != null && android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
                .equals(next.getAction());
        org.junit.Assert.assertTrue("the tap asks for contacts or opens the app's settings", asks || toSettings);
    }

    @Test public void theBarGoesTheMomentThePermissionIsGiven() {
        Application app = app();
        org.robolectric.android.controller.ActivityController<DialerActivity> c =
                Robolectric.buildActivity(DialerActivity.class).setup();
        Activity a = c.get();
        ShadowLooper.idleMainLooper();
        assertNotNull("the bar is shown while contacts are off", bar(a));
        shadowOf(app).grantPermissions(android.Manifest.permission.READ_CONTACTS);
        c.pause().resume();
        ShadowLooper.idleMainLooper();
        assertNull("the bar is gone once contacts are allowed", bar(a));
    }

    @Test public void onceTheSystemStopsAskingTheBarSaysSettings() {
        Application app = app();
        app.getSharedPreferences("phone", 0).edit().putBoolean("askedContacts", true).apply();
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View b = bar(a);
        assertNotNull(b);
        assertEquals("the words change when only settings can help",
                Loc.t("Contacts are not allowed: names will not show. Tap to open Settings."),
                ((android.widget.TextView) b).getText().toString());
    }
}
