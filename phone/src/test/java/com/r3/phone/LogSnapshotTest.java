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

/** The log is on screen from the copy on disk, before the system has been asked anything. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class LogSnapshotTest {

    @Test public void theRowsAreThereBeforeAnyQuery() throws Exception {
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

        long now = System.currentTimeMillis();
        String line = "01055550001\tSaved Person\t1\t" + now + "\t1\t\t\n";
        FileOutputStream fo = new FileOutputStream(new File(app.getFilesDir(), "recents.txt"));
        fo.write(line.getBytes("UTF-8"));
        fo.close();

        List<DialerActivity.Rec> kept = LogSnapshot.load(app);
        assertEquals("the copy did not come back", 1, kept.size());
        assertEquals("01055550001", kept.get(0).number);
        assertEquals("Saved Person", kept.get(0).name);

        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 1);
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        layout(a);

        java.lang.reflect.Field raF = DialerActivity.class.getDeclaredField("ra");
        raF.setAccessible(true);
        Object adapter = raF.get(a);
        java.lang.reflect.Field allF = adapter.getClass().getDeclaredField("all");
        allF.setAccessible(true);
        @SuppressWarnings("unchecked")
        List<DialerActivity.Rec> all = (List<DialerActivity.Rec>) allF.get(adapter);
        assertTrue("the list is empty on the first frame", all != null && !all.isEmpty());

        TextView empty = findEmpty(a.getWindow().getDecorView());
        assertTrue("«No calls» is on screen while the copy has rows", empty == null || empty.getVisibility() != View.VISIBLE);
    }

    private TextView findEmpty(View v) {
        if (v instanceof TextView) {
            CharSequence t = ((TextView) v).getText();
            if (t != null && ("No calls".contentEquals(t) || "No calls match this filter".contentEquals(t))) return (TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                TextView r = findEmpty(g.getChildAt(i));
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
