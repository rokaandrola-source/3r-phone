package com.r3.phone;

import android.app.Activity;
import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** The contacts page has its people on it from the copy on disk, before the phone is asked. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class ContactsSnapshotTest {

    @Test public void thePeopleAreThereBeforeAnyRead() throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", "en").putInt("theme", 0).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        app.getSharedPreferences("p", 0).edit().putInt("wall", 0).apply();
        com.r3.common.G.invalidateWall();
        com.r3.common.Loc.setMode(app, "en");
        Robolectric.buildContentProvider(FakeContacts.class).create(android.provider.ContactsContract.AUTHORITY).get();
        Robolectric.buildContentProvider(FakeCallLogFrequent.class).create("call_log").get();
        org.robolectric.Shadows.shadowOf((android.app.Application) app).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_PHONE_STATE,
                android.Manifest.permission.READ_CALL_LOG, android.Manifest.permission.WRITE_CONTACTS);

        String rows = "Saved Person\t01055550001\t\t7\t0\t\nSecond Person\t01055550002\t\t8\t1\t\n";
        FileOutputStream fo = new FileOutputStream(new File(app.getFilesDir(), "contacts.txt"));
        fo.write(rows.getBytes("UTF-8"));
        fo.close();

        List<ContactsCache.C> kept = ContactsSnapshot.load(app);
        assertEquals("the copy did not come back", 2, kept.size());
        assertEquals("Saved Person", kept.get(0).name);

        ContactsCache.all.clear();
        ContactsCache.loaded = false;
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 2);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        layout(a);

        boolean found = false;
        for (ContactsCache.C c : ContactsCache.all) if ("Saved Person".equals(c.name)) found = true;
        assertTrue("the people from the copy are not in the list", found);
        TextView empty = findText(a.getWindow().getDecorView(), "Loading contacts\u2026");
        assertTrue("the page still says it is loading while it has people",
                empty == null || empty.getVisibility() != View.VISIBLE);
    }

    private TextView findText(View v, String text) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && text.contentEquals(t)) return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView r = findText(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    private void layout(Activity a) {
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        if (Build.VERSION.SDK_INT >= 29) {
            WindowInsets ins = new WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.systemBars(), Insets.of(0, com.r3.common.G.dp(a, 24), 0, com.r3.common.G.dp(a, 48))).build();
            decor.dispatchApplyWindowInsets(ins);
        }
        for (int i = 0; i < 2; i++) {
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
        }
    }
}
