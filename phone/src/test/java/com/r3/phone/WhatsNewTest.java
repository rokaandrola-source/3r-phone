package com.r3.phone;

import android.app.Activity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The update note reads any number of lines, and it never stands in front of the keypad. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class WhatsNewTest {

    private void prep(int seenVc) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", "en").putInt("theme", 0).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", seenVc).apply();
        new File(app.getFilesDir(), "wall.jpg").delete();
        app.getSharedPreferences("p", 0).edit().putInt("wall", 0).apply();
        com.r3.common.G.invalidateWall();
        com.r3.common.Loc.setMode(app, "en");
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogFrequent.class).create("call_log").get();
        org.robolectric.Shadows.shadowOf((android.app.Application) app).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_CALL_LOG, android.Manifest.permission.WRITE_CONTACTS);
    }

    private String message(android.app.Dialog d) {
        if (d == null) return null;
        android.view.View v = d.findViewById(android.R.id.message);
        return v instanceof android.widget.TextView ? ((android.widget.TextView) v).getText().toString() : null;
    }

    @Test public void emptyAndSingleAndDoubleAllRead() {
        assertEquals("", WhatsNew.body(null));
        assertEquals("", WhatsNew.body(new String[]{}));
        assertEquals("", WhatsNew.body(new String[]{null, "   "}));
        assertEquals("one", WhatsNew.body(new String[]{"one"}));
        assertEquals("one\n\ntwo", WhatsNew.body(new String[]{"one", "two"}));
        assertEquals("one\n\ntwo", WhatsNew.body(new String[]{"one", null, "", "two"}));
    }

    @Test public void theNotesOfThisBuildReadAsOneMessage() {
        String msg = WhatsNew.body(WhatsNew.notesForTest(BuildConfig.VERSION_CODE));
        assertTrue("this build has no note", msg != null && !msg.isEmpty());
        assertTrue("this build's note is one line of nothing", msg.trim().length() > 20);
    }

    @Test public void openingTheAppPutsNoNoteInFrontOfTheKeypad() throws Exception {
        prep(BuildConfig.VERSION_CODE - 1);      // a version behind: the note used to open by itself
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        assertNull("an update note opened over the keypad", ShadowAlertDialog.getLatestDialog());
        assertTrue(a != null);
    }

    @Test public void theNoteOpensWhenItIsAskedFor() throws Exception {
        prep(BuildConfig.VERSION_CODE - 1);
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        WhatsNew.show(a);
        ShadowLooper.idleMainLooper();
        String msg = message(ShadowAlertDialog.getLatestDialog());
        assertTrue("the note did not open from About", msg != null && msg.trim().length() > 20);
    }
}
