package com.r3.phone;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.ListView;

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

/** The recents search, with a contact that was never called: the row must be found from the log tab. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class SearchShot {

    private static int dp(Context c, float v) { return G.dp(c, v); }

    private static View byText(View v, String text) {
        if (v instanceof android.widget.TextView && text.equals(((android.widget.TextView) v).getText().toString())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byText(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static View searchBox(View v) {
        if (v instanceof EditText) {
            CharSequence hint = ((EditText) v).getHint();
            if (hint != null && hint.toString().contains("جهات الاتصال")) return v;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = searchBox(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    private static void lay(Activity a, View decor) {
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        WindowInsets ins = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(), android.graphics.Insets.of(0, dp(a, 24), 0, dp(a, 48)))
                .build();
        decor.dispatchApplyWindowInsets(ins);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    @Test public void aContactThatWasNeverCalledIsFoundFromTheLogTab() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6)
                .putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_CALL_LOG);
        // The address book in memory, the way the app holds it after a load: one saved name that is
        // in no call at all.
        ContactsCache.C saved = new ContactsCache.C();
        saved.name = "تجربة واحدة"; saved.number = "01000000000";
        saved.digits = ContactsCache.digits("01000000000"); saved.id = 1;
        ContactsCache.all.clear();
        ContactsCache.all.add(saved);
        ContactsCache.loaded = true;
        Robolectric.buildContentProvider(FakeCallLog.class).create("call_log").get();

        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View decor = a.getWindow().getDecorView();
        lay(a, decor);
        ShadowLooper.idleMainLooper();

        java.lang.reflect.Method showTab = DialerActivity.class.getDeclaredMethod("showTab", int.class);
        showTab.setAccessible(true);
        showTab.invoke(a, 1);
        for (int k = 0; k < 6; k++) { Thread.sleep(150); ShadowLooper.idleMainLooper(); }
        lay(a, decor);

        // "تجربة" is a saved contact and is not in the call log at all.
        View box = searchBox(decor);
        if (box instanceof EditText) ((EditText) box).setText("تجربة");
        for (int k = 0; k < 4; k++) { Thread.sleep(150); ShadowLooper.idleMainLooper(); }
        lay(a, decor);
        ShadowLooper.idleMainLooper();

        Bitmap bmp = Bitmap.createBitmap(a.getResources().getDisplayMetrics().widthPixels,
                a.getResources().getDisplayMetrics().heightPixels, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File out = new File("/tmp/study/20-search-unified.png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("DIAG loaded=" + ContactsCache.loaded + " all=" + ContactsCache.all.size());
        View list = findList(decor);
        int rows = list instanceof ListView ? ((ListView) list).getAdapter().getCount() : -1;
        System.out.println("SHOT search rows=" + rows);
        org.junit.Assert.assertEquals("the saved contact shows in the log tab", 1, rows);
    }

    private static View findList(View v) {
        if (v instanceof ListView) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findList(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }
}
