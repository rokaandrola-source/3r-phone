package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.ScrollView;

import com.r3.common.G;
import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

/** The new settings sections, and the blocked-numbers screen, drawn from the real activities. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class FeatureShots {

    private static void lay(Activity a, View decor) {
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        WindowInsets ins = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(), android.graphics.Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48)))
                .build();
        decor.dispatchApplyWindowInsets(ins);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    private static ScrollView scroll(View v) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ScrollView s = scroll(g.getChildAt(i));
                if (s != null) return s;
            }
        }
        return null;
    }

    private static void save(Activity a, View decor, String name) throws Exception {
        Bitmap bmp = Bitmap.createBitmap(a.getResources().getDisplayMetrics().widthPixels,
                a.getResources().getDisplayMetrics().heightPixels, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File out = new File("/tmp/study/" + name + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
    }

    private static void prefs(String lang) {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", lang).putInt("theme", 3).putInt("accent", 6)
                .putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), lang);
    }

    @Test public void theNewSettingsSections() throws Exception {
        prefs("ar");
        Blocked.block(RuntimeEnvironment.getApplication(), "01012345678");
        Blocked.block(RuntimeEnvironment.getApplication(), "01198765432");
        Activity a = Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View decor = a.getWindow().getDecorView();
        lay(a, decor);
        ScrollView sv = scroll(decor);
        if (sv != null && sv.getChildCount() > 0) {
            View page = sv.getChildAt(0);
            sv.scrollTo(0, Math.max(0, page.getHeight() - sv.getHeight() - G.dp(a, 340)));
        }
        ShadowLooper.idleMainLooper();
        lay(a, decor);
        save(a, decor, "21-settings-new");
    }

    @Test public void theBlockedScreen() throws Exception {
        prefs("ar");
        Blocked.block(RuntimeEnvironment.getApplication(), "01012345678");
        Blocked.block(RuntimeEnvironment.getApplication(), "01198765432");
        Activity a = Robolectric.buildActivity(BlockedActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View decor = a.getWindow().getDecorView();
        lay(a, decor);
        ShadowLooper.idleMainLooper();
        save(a, decor, "22-blocked");
    }


    /** Scrolls the page until a row with this title sits near the top of the screen. */
    private static void scrollToText(Activity a, ScrollView sv, String text) {
        if (sv == null || sv.getChildCount() == 0) return;
        View page = sv.getChildAt(0);
        android.widget.TextView hit = find(page, text);
        if (hit == null) return;
        int y = 0;
        View v = hit;
        while (v != null && v != page) { y += v.getTop(); v = (View) v.getParent(); }
        sv.scrollTo(0, Math.max(0, y - G.dp(a, 150)));
    }

    private static android.widget.TextView find(View v, String text) {
        if (v instanceof android.widget.TextView) {
            CharSequence t = ((android.widget.TextView) v).getText();
            if (t != null && t.toString().equals(text)) return (android.widget.TextView) v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.TextView hit = find(g.getChildAt(i), text);
                if (hit != null) return hit;
            }
        }
        return null;
    }




    /** 1.0.18: the minutes badge as it really draws, in the app's own header. */
    @Test public void theMinutesBadge() throws Exception {
        prefs("ar");
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .grantPermissions(android.Manifest.permission.READ_CALL_LOG, android.Manifest.permission.READ_CONTACTS,
                        android.Manifest.permission.READ_PHONE_STATE);
        Robolectric.buildContentProvider(Features1018Test.FakeLog.class).create("call_log").get();
        long now = System.currentTimeMillis();
        Features1018Test.FakeLog.rows = new long[][]{{now - 3600_000L, 2520L}};
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        for (int i = 0; i < 5; i++) { Thread.sleep(90); ShadowLooper.idleMainLooper(); }
        View decor = a.getWindow().getDecorView();
        lay(a, decor);
        save(a, decor, "31-minutes-badge");
    }

    /** 1.0.18: the sheet that comes up when a call ends, drawn from the real activity. */
    @Test public void theNoteSheet() throws Exception {
        prefs("ar");
        T.sp(RuntimeEnvironment.getApplication()).edit().putBoolean(Notes.KEY_ON, true).apply();
        android.content.Intent i = new android.content.Intent(RuntimeEnvironment.getApplication(), NoteSheetActivity.class)
                .putExtra("number", "01002846010").putExtra("name", "أبو ركان").putExtra("seconds", 134L);
        Activity a = Robolectric.buildActivity(NoteSheetActivity.class, i).setup().get();
        ShadowLooper.idleMainLooper();
        View decor = a.getWindow().getDecorView();
        lay(a, decor);
        Bitmap bmp = Bitmap.createBitmap(a.getResources().getDisplayMetrics().widthPixels,
                a.getResources().getDisplayMetrics().heightPixels, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        cv.drawColor(0xFFEDEFE9);
        decor.draw(cv);
        File out = new File("/tmp/study/30-note-sheet.png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
    }

    /** 1.0.17: the statistics page and the private numbers page, drawn from the real activities. */
    @Test public void theStatsAndPrivateScreens() throws Exception {
        prefs("ar");
        Robolectric.buildContentProvider(Features1017Test.FakeStatsLog.class).create("call_log").get();
        Activity a = Robolectric.buildActivity(StatsActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View decor = a.getWindow().getDecorView();
        lay(a, decor);
        save(a, decor, "26-stats");

        prefs("ar");
        Private.setPin(RuntimeEnvironment.getApplication(), "1234");
        Private.unlock(RuntimeEnvironment.getApplication());
        Private.add(RuntimeEnvironment.getApplication(), "01002846010");
        Private.add(RuntimeEnvironment.getApplication(), "01198765432");
        Activity b = Robolectric.buildActivity(PrivateActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View decor2 = b.getWindow().getDecorView();
        lay(b, decor2);
        save(b, decor2, "27-private");
    }

    /** 1.0.16: the missed-call reminder rows, and the Excel export row. */
    @Test public void theReminderAndExportRows() throws Exception {
        prefs("ar");
        Activity a = Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View decor = a.getWindow().getDecorView();
        lay(a, decor);
        ScrollView sv = scroll(decor);
        scrollToText(a, sv, Loc.t("Remind me about a missed call"));
        ShadowLooper.idleMainLooper();
        lay(a, decor);
        save(a, decor, "24-settings-reminder");

        Activity b = Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View decor2 = b.getWindow().getDecorView();
        lay(b, decor2);
        ScrollView sv2 = scroll(decor2);
        scrollToText(b, sv2, Loc.t("Export names and calls to Excel"));
        ShadowLooper.idleMainLooper();
        lay(b, decor2);
        save(b, decor2, "25-settings-export");
    }

    /** The two lines a phone that already ran 1.0.14 sees once after this update. */
    @Test public void whatsNewAfterUpdate() throws Exception {
        prefs("ar");
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        for (int i = 0; i < 6; i++) { Thread.sleep(80); ShadowLooper.idleMainLooper(); }
        // Say he last saw an older build now, then ask for the box directly: the startup path is
        // already covered by WhatsNewTest, and this test is only after the picture of the box.
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putInt("seenVc", 15).apply();
        WhatsNew.maybeShow(a);
        ShadowLooper.idleMainLooper();
        android.app.Dialog d = org.robolectric.shadows.ShadowAlertDialog.getLatestAlertDialog();
        if (d == null) throw new AssertionError("no what's-new dialog");
        View decor = d.getWindow().getDecorView();
        lay(a, decor);
        ShadowLooper.idleMainLooper();
        lay(a, decor);
        Bitmap bmp = Bitmap.createBitmap(decor.getWidth(), decor.getHeight(), Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File out = new File("/tmp/study/23-whatsnew.png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
    }
}
