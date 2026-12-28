package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;

import com.r3.common.G;
import com.r3.common.Supporters;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Draws the real supporters screen, straight out of {@link SupportersActivity}, so what is checked
 * here is the screen the app builds rather than a mock of it. Test-only: nothing here ships.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class SupportersScreenShot {

    private void theme() {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6).putInt("wall", 0).apply();
    }

    /** What ships today: the backend list is empty, so the page shows its empty state. */
    @Test public void emptyState() throws Exception {
        theme();
        SupportersActivity.PREVIEW = new ArrayList<>();
        shot("app-supporters-empty");
        SupportersActivity.PREVIEW = null;
    }

    /** The same screen with a list, to show the row shape the backend will fill in. */
    @Test public void listState() throws Exception {
        theme();
        List<Supporters.Entry> l = new ArrayList<>();
        String[][] rows = {{"أحمد س.", "250"}, {"فاعل خير", "150"}, {"محمود ع.", "100"}, {"سارة م.", "75"}};
        for (String[] r : rows) {
            Supporters.Entry e = new Supporters.Entry();
            e.name = r[0];
            e.amount = Long.parseLong(r[1]);
            l.add(e);
        }
        SupportersActivity.PREVIEW = l;
        shot("app-supporters-list");
        SupportersActivity.PREVIEW = null;
    }

    /** The same page in English and in Arabic on the light glass page, with real names in it. */
    @Test public void bothLanguagesOnTheGlassPage() throws Exception {
        for (String lang : new String[]{"en", "ar"}) {
            RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                    .edit().putString("lang", lang).putInt("theme", 0).putInt("accent", 0).putInt("wall", 0).apply();
            com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), lang);
            List<Supporters.Entry> l = new ArrayList<>();
            String[][] rows = {{"Ahmed S.", "250"}, {"A kind stranger", "150"}, {"Mahmoud A.", "100"}, {"Sara M.", "75"}};
            for (String[] r : rows) {
                Supporters.Entry e = new Supporters.Entry();
                e.name = r[0];
                e.amount = Long.parseLong(r[1]);
                l.add(e);
            }
            SupportersActivity.PREVIEW = l;
            shot("app-supporters-" + lang);
            SupportersActivity.PREVIEW = null;
        }
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }

    /** The dialer's top bar, so the gold badge is checked where it lives. */
    @Test public void dialerHeader() throws Exception {
        theme();
        ActivityController<DialerActivity> c = Robolectric.buildActivity(DialerActivity.class).setup();
        Activity a = c.get();
        View decor = a.getWindow().getDecorView();
        lay(a, decor);
        save(a, decor, "app-dialer-header");
    }

    private void shot(String name) throws Exception {
        ActivityController<SupportersActivity> c = Robolectric.buildActivity(SupportersActivity.class).setup();
        Activity a = c.get();
        View decor = a.getWindow().getDecorView();
        lay(a, decor);
        save(a, decor, name);
    }

    private static void lay(Activity a, View decor) {
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        if (Build.VERSION.SDK_INT >= 29) {
            WindowInsets ins = new WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.systemBars(), android.graphics.Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48)))
                    .build();
            decor.dispatchApplyWindowInsets(ins);
        }
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    private static void save(Activity a, View decor, String name) throws Exception {
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File dir = new File("/tmp/shots");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name + " " + w + "x" + h);
    }
}
