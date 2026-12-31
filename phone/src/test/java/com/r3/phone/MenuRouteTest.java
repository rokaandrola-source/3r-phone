package com.r3.phone;

import android.app.Activity;
import android.content.Intent;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import java.io.File;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/** The long-press menu and the stranger's profile page both ask new-vs-existing before saving. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class MenuRouteTest {

    private void prep() throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", "en").putInt("theme", 0).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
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

    @Test public void longPressOnStrangerAsksFirst() throws Exception {
        prep();
        FakeContacts.LIST = new String[][]{{"Mama", "01000000001"}};
        FakeContacts.FIRST = null;
        ContactsCache.loaded = false;
        ContactsCache.load(RuntimeEnvironment.getApplication(), null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }

        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        java.lang.reflect.Method m = DialerActivity.class.getDeclaredMethod("numberMenu",
                String.class, String.class, long.class, String.class, boolean.class);
        m.setAccessible(true);
        m.invoke(a, "01099999999", "Stranger", 0L, "", true);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();

        android.app.Dialog dlg = ShadowAlertDialog.getLatestDialog();
        assertNotNull("menu did not open", dlg);
        android.widget.ListView list = ((android.app.AlertDialog) dlg).getListView();
        assertNotNull(list);
        list.performItemClick(null, 4, 4);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();

        Intent next = org.robolectric.Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull("no screen opened from the save row", next);
        assertEquals(SaveContactActivity.class.getName(), next.getComponent().getClassName());
        assertEquals("01099999999", next.getStringExtra("number"));
    }

    @Test public void knownNumberStillEdits() throws Exception {
        prep();
        FakeContacts.LIST = new String[][]{{"Mama", "01000000001"}};
        FakeContacts.FIRST = null;
        ContactsCache.loaded = false;
        ContactsCache.load(RuntimeEnvironment.getApplication(), null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }

        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        java.lang.reflect.Method m = DialerActivity.class.getDeclaredMethod("numberMenu",
                String.class, String.class, long.class, String.class, boolean.class);
        m.setAccessible(true);
        m.invoke(a, "01000000001", "Mama", 7L, "", true);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();

        android.app.Dialog dlg = ShadowAlertDialog.getLatestDialog();
        assertNotNull(dlg);
        android.widget.ListView list = ((android.app.AlertDialog) dlg).getListView();
        list.performItemClick(null, 4, 4);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();

        Intent next = org.robolectric.Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(next);
        assertEquals(ContactEditActivity.class.getName(), next.getComponent().getClassName());
    }

    @Test public void strangerProfileAsksFirst() throws Exception {
        prep();
        FakeContacts.LIST = new String[][]{{"Mama", "01000000001"}};
        FakeContacts.FIRST = null;
        ContactsCache.loaded = false;
        ContactsCache.load(RuntimeEnvironment.getApplication(), null);
        for (int i = 0; i < 40 && !ContactsCache.loaded; i++) { Thread.sleep(50); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }

        Activity a = Robolectric.buildActivity(ProfileActivity.class,
                new Intent(RuntimeEnvironment.getApplication(), ProfileActivity.class)
                        .putExtra("number", "01099999999").putExtra("name", "Stranger")
                        .putExtra("id", 0L).putExtra("photo", "")).setup().get();
        java.lang.reflect.Method m = ProfileActivity.class.getDeclaredMethod("editContact");
        m.setAccessible(true);
        m.invoke(a);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();

        Intent next = org.robolectric.Shadows.shadowOf(a).getNextStartedActivity();
        assertNotNull(next);
        assertEquals(SaveContactActivity.class.getName(), next.getComponent().getClassName());
        assertEquals("01099999999", next.getStringExtra("number"));
    }
}
