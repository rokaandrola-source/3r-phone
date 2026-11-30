package com.r3.contacts;

import com.r3.common.Loc;

import android.content.Context;
import android.content.SharedPreferences;

import com.r3.common.G;

import java.util.ArrayList;
import java.util.List;

/** How a person is related to you, and the look (colour, flying effect, photo frame) each relation gets. */
final class Relations {
    static class R {
        String key, en, ar;
        int color, effect, frame;
        String label() { return com.r3.common.Loc.isAr() ? ar : en + com.r3.common.Loc.t(" \u2022 ") + ar; }
    }

    static final String[] EFFECTS = {com.r3.common.Loc.t("None"), com.r3.common.Loc.t("Hearts"), com.r3.common.Loc.t("Stars"), com.r3.common.Loc.t("Sparkles"), com.r3.common.Loc.t("Flowers"), com.r3.common.Loc.t("Bubbles"), com.r3.common.Loc.t("Party")};
    static final String[] FRAMES = {com.r3.common.Loc.t("Circle"), com.r3.common.Loc.t("Heart"), com.r3.common.Loc.t("Star"), com.r3.common.Loc.t("Squircle"), com.r3.common.Loc.t("Flower")};
    static final int[] COLORS = {0xFFFF4D8D, 0xFFFF8A65, 0xFFFFB300, 0xFF66BB6A, 0xFF26A69A,
            0xFF29B6F6, 0xFF4D8DFF, 0xFF7E57C2, 0xFFBA68C8, 0xFF90A4AE};

    // key, English, Arabic, colour, effect, frame
    private static final Object[][] BASE = {
            {"wife", com.r3.common.Loc.t("Wife"), com.r3.common.Loc.t("\u0632\u0648\u062c\u0629"), 0xFFFF4D8D, 1, 1},
            {"husband", com.r3.common.Loc.t("Husband"), com.r3.common.Loc.t("\u0632\u0648\u062c"), 0xFF4D8DFF, 1, 1},
            {"mother", com.r3.common.Loc.t("Mother"), com.r3.common.Loc.t("\u0623\u0645"), 0xFFFF8A65, 4, 4},
            {"father", com.r3.common.Loc.t("Father"), com.r3.common.Loc.t("\u0623\u0628"), 0xFF5C6BC0, 2, 3},
            {"brother", com.r3.common.Loc.t("Brother"), com.r3.common.Loc.t("\u0623\u062e"), 0xFF26A69A, 5, 0},
            {"sister", com.r3.common.Loc.t("Sister"), com.r3.common.Loc.t("\u0623\u062e\u062a"), 0xFFBA68C8, 3, 4},
            {"grandfather", com.r3.common.Loc.t("Grandfather"), com.r3.common.Loc.t("\u062c\u062f"), 0xFFFFB300, 2, 3},
            {"grandmother", com.r3.common.Loc.t("Grandmother"), com.r3.common.Loc.t("\u062c\u062f\u0629"), 0xFFF06292, 4, 4},
            {"son", com.r3.common.Loc.t("Son"), com.r3.common.Loc.t("\u0627\u0628\u0646"), 0xFF29B6F6, 6, 0},
            {"daughter", com.r3.common.Loc.t("Daughter"), com.r3.common.Loc.t("\u0627\u0628\u0646\u0629"), 0xFFFF80AB, 1, 1},
            {"uncle", com.r3.common.Loc.t("Uncle"), com.r3.common.Loc.t("\u0639\u0645 / \u062e\u0627\u0644"), 0xFF8D6E63, 0, 3},
            {"aunt", com.r3.common.Loc.t("Aunt"), com.r3.common.Loc.t("\u0639\u0645\u0629 / \u062e\u0627\u0644\u0629"), 0xFFAB47BC, 3, 0},
            {"friend", com.r3.common.Loc.t("Friend"), com.r3.common.Loc.t("\u0635\u062f\u064a\u0642"), 0xFF66BB6A, 6, 2},
            {"colleague", com.r3.common.Loc.t("Colleague"), com.r3.common.Loc.t("\u0632\u0645\u064a\u0644"), 0xFF78909C, 0, 0},
            {"boss", com.r3.common.Loc.t("Boss"), com.r3.common.Loc.t("\u0645\u062f\u064a\u0631"), 0xFFFFD54F, 2, 0},
    };

    private Relations() {}

    private static SharedPreferences sp(Context c) { return T.sp(c); }

    static List<R> all(Context c) {
        List<R> l = new ArrayList<>();
        for (Object[] b : BASE) l.add(make(c, b));
        return l;
    }

    private static R make(Context c, Object[] b) {
        SharedPreferences s = sp(c);
        R r = new R();
        r.key = (String) b[0];
        r.en = (String) b[1];
        r.ar = (String) b[2];
        r.color = s.getInt("relc_" + r.key, (Integer) b[3]);
        r.effect = s.getInt("rele_" + r.key, (Integer) b[4]);
        r.frame = s.getInt("relf_" + r.key, (Integer) b[5]);
        return r;
    }

    static R get(Context c, String key) {
        if (key == null || key.isEmpty()) return null;
        for (Object[] b : BASE) if (b[0].equals(key)) return make(c, b);
        return null;
    }

    /** The relation chosen for this contact (by contact id, or by number for unsaved numbers). */
    static R of(Context c, long contactId, String number) {
        SharedPreferences s = sp(c);
        String k = contactId > 0 ? s.getString("rel_" + contactId, "") : "";
        if (k.isEmpty() && number != null && !number.isEmpty()) k = s.getString("relk_" + G.key(number), "");
        return get(c, k);
    }

    static void set(Context c, long contactId, String number, String key) {
        SharedPreferences.Editor e = sp(c).edit();
        if (contactId > 0) { if (key == null) e.remove("rel_" + contactId); else e.putString("rel_" + contactId, key); }
        if (number != null && !number.isEmpty() && !G.key(number).isEmpty()) {
            if (key == null) e.remove("relk_" + G.key(number)); else e.putString("relk_" + G.key(number), key);
        }
        e.apply();
    }

    static void choose(android.app.Activity a, java.util.function.Consumer<String> cb) {
        final List<R> l = all(a);
        String[] names = new String[l.size() + 1];
        for (int i = 0; i < l.size(); i++) names[i] = l.get(i).label();
        names[l.size()] = com.r3.common.Loc.t("None");
        new android.app.AlertDialog.Builder(a).setTitle(com.r3.common.Loc.t("How is this person related to you?")).setItems(names, (d, w) ->
                cb.accept(w < l.size() ? l.get(w).key : "")).show();
    }

    static void save(Context c, String key, int color, int effect, int frame) {
        sp(c).edit().putInt("relc_" + key, color).putInt("rele_" + key, effect).putInt("relf_" + key, frame).apply();
    }

    static void reset(Context c, String key) {
        sp(c).edit().remove("relc_" + key).remove("rele_" + key).remove("relf_" + key).apply();
    }
}
