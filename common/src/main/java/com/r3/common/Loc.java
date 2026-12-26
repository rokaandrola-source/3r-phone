package com.r3.common;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.widget.EditText;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Language + font switch for every 3R app. Three languages, one switch:
 *   "ar"  فصحى        - Arabic text from ArDict, Tajawal font, right-to-left layout.
 *   "arz" مصري        - Egyptian Arabic from EgDict, same font and layout.
 *   "en"  English     - the original English text and the system font.
 * A key missing from the chosen Arabic register falls back to the other register, then to English.
 */
public final class Loc {
    private static final Map<String, String> AR = new HashMap<>();
    private static final Map<String, String> EG = new HashMap<>();
    /** "en", "ar" (فصحى) or "arz" (مصري). */
    private static volatile String mode = "en";
    private static Context app;
    private static Typeface cairoReg, cairoBold, cairoLight;

    static {
        // A translation table must never be able to stop the app from starting: if loading one
        // fails, the app falls back to English text instead of crashing on the first screen.
        try { ArDict.fill(AR); } catch (Throwable ignored) {}
        try { EgDict.fill(EG); } catch (Throwable ignored) {}
    }

    private Loc() {}

    public static boolean isAr() { return !"en".equals(mode); }

    /** True in مصري mode. */
    public static boolean isEg() { return "arz".equals(mode); }

    /** The saved language code: "en", "ar" or "arz". */
    public static String mode() { return mode; }

    /** Saves the language and reloads the switch. */
    public static void setMode(Context c, String m) {
        if (!"ar".equals(m) && !"arz".equals(m)) m = "en";
        c.getApplicationContext().getSharedPreferences("phone", 0).edit().putString("lang", m).apply();
        init(c);
    }

    /** Reads the saved language. Called from attachBaseContext of every screen, and after a language change. */
    public static void init(Context c) {
        app = c.getApplicationContext();
        String m = c.getSharedPreferences("phone", 0).getString("lang", "en");
        mode = ("ar".equals(m) || "arz".equals(m)) ? m : "en";
        cairoReg = cairoBold = cairoLight = null;
    }

    /** Gives an activity a context in the chosen language (with right-to-left layout for Arabic). */
    public static Context wrap(Context base) {
        init(base);
        if (!isAr()) return base;
        Configuration cfg = new Configuration(base.getResources().getConfiguration());
        Locale l = new Locale("ar");
        cfg.setLocale(l);
        cfg.setLayoutDirection(l);
        return base.createConfigurationContext(cfg);
    }

    /** The text to show: the chosen language's translation, else the other Arabic register, else the original. */
    public static String t(String s) {
        if (!isAr() || s == null) return s;
        Map<String, String> first = isEg() ? EG : AR;
        Map<String, String> second = isEg() ? AR : EG;
        String r = first.get(s);
        if (r == null) r = second.get(s);
        return r == null ? s : r;
    }

    /** The Arabic text for a key even while the app is in English: the tour shows both languages. */
    public static String ar(String s) {
        if (s == null) return s;
        String r = AR.get(s);
        if (r == null) r = EG.get(s);
        return r == null ? s : r;
    }

    /** The Egyptian text for a key even while the app is in English. */
    public static String eg(String s) {
        if (s == null) return s;
        String r = EG.get(s);
        if (r == null) r = AR.get(s);
        return r == null ? s : r;
    }

    private static Typeface cairo(String file) {
        try { if (app != null) return Typeface.createFromAsset(app.getAssets(), "fonts/" + file); }
        catch (Exception ignored) {}
        return Typeface.DEFAULT;
    }

    public static Typeface regular() {
        if (!isAr()) return Typeface.DEFAULT;
        if (cairoReg == null) cairoReg = cairo("Tajawal-Regular.ttf");
        return cairoReg;
    }

    public static Typeface bold() {
        if (!isAr()) return Typeface.DEFAULT_BOLD;
        if (cairoBold == null) cairoBold = cairo("Tajawal-Bold.ttf");
        return cairoBold;
    }

    public static Typeface light() {
        if (!isAr()) return Typeface.create("sans-serif-thin", Typeface.NORMAL);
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
