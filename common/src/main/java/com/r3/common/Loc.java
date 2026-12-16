package com.r3.common;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.widget.EditText;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Language + font switch for every 3R app. Arabic mode: Arabic text from ArDict, Cairo font and right-to-left layout.
 * English mode: the original English text and the system font.
 */
public final class Loc {
    private static final Map<String, String> AR = new HashMap<>();
    private static volatile boolean ar = false;
    private static Context app;
    private static Typeface cairoReg, cairoBold, cairoLight;

    static { ArDict.fill(AR); }

    private Loc() {}

    public static boolean isAr() { return ar; }

    /** Reads the saved language. Called from attachBaseContext of every screen, and after a language change. */
    public static void init(Context c) {
        app = c.getApplicationContext();
        ar = "ar".equals(c.getSharedPreferences("phone", 0).getString("lang", "en"));
        cairoReg = cairoBold = cairoLight = null;
    }

    /** Gives an activity a context in the chosen language (with right-to-left layout for Arabic). */
    public static Context wrap(Context base) {
        init(base);
        if (!ar) return base;
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        Locale l = new Locale("ar");
        cfg.setLocale(l);
        cfg.setLayoutDirection(l);
        return base.createConfigurationContext(cfg);
    }

    /** The text to show: Arabic if the language is Arabic and we have a translation, otherwise the original. */
    public static String t(String s) {
        if (!ar || s == null) return s;
        String r = AR.get(s);
        return r == null ? s : r;
    }

    private static Typeface cairo(String file) {
        try { if (app != null) return Typeface.createFromAsset(app.getAssets(), "fonts/" + file); }
        catch (Exception ignored) {}
        return Typeface.DEFAULT;
    }

    public static Typeface regular() {
        if (!ar) return Typeface.DEFAULT;
        if (cairoReg == null) cairoReg = cairo("Tajawal-Regular.ttf");
        return cairoReg;
    }

    public static Typeface bold() {
        if (!ar) return Typeface.DEFAULT_BOLD;
        if (cairoBold == null) cairoBold = cairo("Tajawal-Bold.ttf");
        return cairoBold;
    }

    public static Typeface light() {
        if (!ar) return Typeface.create("sans-serif-thin", Typeface.NORMAL);
        if (cairoLight == null) cairoLight = cairo("Tajawal-Light.ttf");
        return cairoLight;
    }

    public static Typeface italic() { return Typeface.create(regular(), Typeface.ITALIC); }

    /** An input box that uses the right font. */
    public static EditText edit(Context c) {
        EditText e = new EditText(c);
        e.setTypeface(regular());
        return e;
    }
}
