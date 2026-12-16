package com.r3.common;

import org.json.JSONObject;

/**
 * A .3rtheme package: colours, shape and font names for one of the 3R apps.
 *
 * Parsing never throws: {@link #parse(String)} returns a Theme with {@code error} set when the
 * file must be refused, so the caller keeps whatever theme is already on the phone.
 */
public final class Theme {
    /** The built-in calm theme, used when nothing better is available. */
    public static final String DEFAULT_ID = "calm-sage";

    public String id = "";
    public String name = "";
    public String app = "";
    public int version = 0;

    public int primary = 0xFF8FAF9F, onPrimary = 0xFFFFFFFF;
    public int background = 0xFFFAFAF8, surface = 0xFFFFFFFF, border = 0xFFECECE7;
    public int text = 0xFF1B1B1B, textMuted = 0xFF8A8A85, accent = 0xFF5E8574, pillBg = 0xFFEFF5F1;

    public int cardRadius = 28, innerRadius = 20, borderWidth = 2;
    public boolean dashedBorders = true;
    public String fontFamily = "Tajawal", fontRegular = "Tajawal-Regular.ttf", fontBold = "Tajawal-Bold.ttf";

    /** Arabic reason the file was refused, or null when the theme is usable. */
    public String error;

    public boolean ok() { return error == null; }

    public static Theme parse(String json) {
        Theme t = new Theme();
        if (json == null || json.trim().isEmpty()) { t.error = "الملف فاضي"; return t; }
        if (json.length() > 8 * 1024) { t.error = "الملف أكبر من 8 كيلوبايت"; return t; }
        JSONObject o;
        try { o = new JSONObject(json); } catch (Exception e) { t.error = "الملف مش صالح (مش JSON)"; return t; }

        String format = o.optString("format", "3rtheme");
        if (!"3rtheme".equals(format)) { t.error = "الملف مش ملف ثيم من 3R"; return t; }
        if (o.optInt("version", 0) != 1) { t.error = "الإصدار ده مش مدعوم في التطبيق"; return t; }
        t.version = 1;
        t.id = o.optString("id", "");
        if (!t.id.matches("[a-z0-9\\-]{1,32}")) { t.error = "المعرّف (id) غلط"; return t; }
        t.name = o.optString("name", "").trim();
        if (t.name.isEmpty() || t.name.length() > 40) { t.error = "الاسم مطلوب وأقل من 40 حرف"; return t; }
        // The published config carries the theme without "app"; a file must name the app it is for.
        t.app = o.optString("app", "phone");
        if (!t.app.isEmpty() && !"phone".equals(t.app)) { t.error = "الثيم ده مش بتاع تطبيق المكالمات"; return t; }

        JSONObject c = o.optJSONObject("colors");
        if (c == null) { t.error = "مفيش ألوان في الملف"; return t; }
        int[] v = new int[1];
        if (!color(c, "primary", v)) return fail(t, "primary");
        t.primary = v[0];
        if (!color(c, "onPrimary", v)) return fail(t, "onPrimary");
        t.onPrimary = v[0];
        if (!color(c, "background", v)) return fail(t, "background");
        t.background = v[0];
        if (!color(c, "surface", v)) return fail(t, "surface");
        t.surface = v[0];
        if (!color(c, "border", v)) return fail(t, "border");
        t.border = v[0];
        if (!color(c, "text", v)) return fail(t, "text");
        t.text = v[0];
        if (!color(c, "textMuted", v)) return fail(t, "textMuted");
        t.textMuted = v[0];
        if (!color(c, "accent", v)) return fail(t, "accent");
        t.accent = v[0];
        if (!color(c, "pillBg", v)) return fail(t, "pillBg");
        t.pillBg = v[0];

        JSONObject s = o.optJSONObject("shape");
        if (s != null) {
            int cr = s.optInt("cardRadius", t.cardRadius);
            int ir = s.optInt("innerRadius", t.innerRadius);
            int bw = s.optInt("borderWidth", t.borderWidth);
            if (cr < 0 || cr > 40 || ir < 0 || ir > 40 || bw < 0 || bw > 4) {
                t.error = "أرقام الشكل خارج المدى المسموح";
                return t;
            }
            t.cardRadius = cr; t.innerRadius = ir; t.borderWidth = bw;
            t.dashedBorders = s.optBoolean("dashedBorders", true);
        }

        JSONObject f = o.optJSONObject("fonts");
        if (f != null) {
            String fam = f.optString("family", "Tajawal");
            if (!"Tajawal".equals(fam)) { t.error = "الخط " + fam + " مش موجود في التطبيق"; return t; }
            t.fontFamily = fam;
            String reg = f.optString("regular", "Tajawal-Regular.ttf");
            String bold = f.optString("bold", "Tajawal-Bold.ttf");
            if (!"Tajawal-Regular.ttf".equals(reg) || !"Tajawal-Bold.ttf".equals(bold)) {
                t.error = "أسماء ملفات الخط مش معروفة للتطبيق";
                return t;
            }
            t.fontRegular = reg; t.fontBold = bold;
        }
        return t;
    }

    private static Theme fail(Theme t, String key) {
        t.error = "اللون " + key + " ناقص أو مش صالح (#RRGGBB)";
        return t;
    }

    private static boolean color(JSONObject c, String key, int[] out) {
        String s = c.optString(key, "");
        if (s.length() != 7 || s.charAt(0) != '#') return false;
        for (int i = 1; i < 7; i++) if (Character.digit(s.charAt(i), 16) < 0) return false;
        out[0] = 0xFF000000 | Integer.parseInt(s.substring(1), 16);
        return true;
    }

    /** Short label for the admin list, e.g. "Calm Sage · v1". */
    public String label() { return name + " · v" + version; }
}
