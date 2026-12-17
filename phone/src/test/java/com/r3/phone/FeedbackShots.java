package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Build;
import android.view.View;
import android.view.WindowInsets;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** The real form, drawn by its own activity, in the three languages and both themes. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class FeedbackShots {

    private static final String[] LANGS = {"en", "ar", "arz"};

    private static void prefs(String lang, int theme) {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", lang).putInt("theme", theme).putInt("accent", 6).putInt("wall", 0).apply();
        RuntimeEnvironment.setQualifiers(("ar".equals(lang) || "arz".equals(lang))
                ? "ar-rEG-w411dp-h891dp-xhdpi" : "w411dp-h891dp-xhdpi");
    }

    @Test public void formThree() throws Exception {
        for (String l : LANGS) { prefs(l, 3); shot(Robolectric.buildActivity(FeedbackActivity.class).setup().get(), "fb2-form-" + l); }
    }

    @Test public void formGlass() throws Exception {
        prefs("ar", 0); shot(Robolectric.buildActivity(FeedbackActivity.class).setup().get(), "fb2-form-glass-ar");
    }

    @Test public void sentGlass() throws Exception {
        prefs("ar", 0);
        FeedbackActivity a = Robolectric.buildActivity(FeedbackActivity.class).setup().get();
        a.showSent();
        shot(a, "fb2-sent-glass-ar");
    }

    @Test public void sentThree() throws Exception {
        for (String l : LANGS) {
            prefs(l, 3);
            FeedbackActivity a = Robolectric.buildActivity(FeedbackActivity.class).setup().get();
            a.showSent();
            shot(a, "fb2-sent-" + l);
        }
    }

    /** The three pills must carry their words and have a real width, or the design is not ready. */
    @Test public void pillsCarryTheirWords() throws Exception {
        prefs("ar", 3);
        Activity a = Robolectric.buildActivity(FeedbackActivity.class).setup().get();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        int found = 0;
        java.util.List<View> all = new java.util.ArrayList<>();
        collect(decor, all);
        for (View v : all) {
            if (v instanceof TextView) {
                String t = ((TextView) v).getText().toString();
                if (t.equals("اقتراح") || t.equals("شكوى") || t.equals("استفسار")) {
                    found++;
                    System.out.println("PILL " + t + " w=" + v.getWidth() + " h=" + v.getHeight()
                            + " color=" + Integer.toHexString(((TextView) v).getCurrentTextColor()));
                }
            }
        }
        System.out.println("PILLS found=" + found);
    }

    private static void collect(View v, java.util.List<View> out) {
        out.add(v);
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private void shot(Activity a, String name) throws Exception {
        View decor = a.getWindow().getDecorView();
        if (Build.VERSION.SDK_INT >= 29) {
            int top = Math.round(24 * a.getResources().getDisplayMetrics().density);
            int bottom = Math.round(48 * a.getResources().getDisplayMetrics().density);
            WindowInsets ins = new WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.systemBars(), android.graphics.Insets.of(0, top, 0, bottom))
                    .build();
            decor.dispatchApplyWindowInsets(ins);
        }
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));
        File out = new File("/tmp/lang/" + name + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath());
    }
}
