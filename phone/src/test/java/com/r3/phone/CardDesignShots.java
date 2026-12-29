package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The three card looks, drawn as renders: studio, ticket and seal, light and dark, Latin and
 * Arabic. Each carries a profile photo and a list of details whose length he sets, and the card
 * grows with the list instead of squeezing the type.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34)
public class CardDesignShots {

    private static final int W = 1080;
    private int H = 1350;                 // set per card: the card grows with its rows

    private static final int L_PAGE = 0xFFFAFAF8, L_CARD = 0xFFFFFFFF, L_INK = 0xFF1A1F24,
            L_SUB = 0xFF7B8794, L_LINE = 0xFFE6EAED;
    private static final int D_PAGE = 0xFF10161F, D_CARD = 0xFF1B2530, D_INK = 0xFFF2F4F8,
            D_SUB = 0xFF9AA7B4, D_LINE = 0xFF2C3947;

    private static final int SAGE = 0xFF7EA69B, SAGE_DEEP = 0xFF4F6F66, SAGE_PALE = 0xFFE7EFEB;
    private static final int DARK_SAGE_PALE = 0xFF243B36;

    private Typeface bold, regular, light;
    private int labelInk = SAGE_DEEP;     // the sage that reads on this card's own ground
    private Bitmap badge;   // his own badge, cut out of its black field, transparent outside the gold

    // The details he puts on the card: any number of them, each a number or a link for a platform.
    private static final String[][] TWO = {
            {"mobile", "01006962478"},
            {"whatsapp", "+20 100 696 2478"}};
    private static final String[][] THREE = {
            {"mobile", "01006962478"},
            {"whatsapp", "+20 100 696 2478"},
            {"facebook", "fb.com/aburakan"}};
    private static final String[][] SIX = {
            {"mobile", "01006962478"},
            {"whatsapp", "+20 100 696 2478"},
            {"facebook", "fb.com/aburakan"},
            {"telegram", "@aburakan"},
            {"instagram", "@abu.rakan"},
            {"linkedin", "in/aburakan"}};

    @Test public void threeLooks() throws Exception {
        bold = Typeface.createFromAsset(RuntimeEnvironment.getApplication().getAssets(), "fonts/Tajawal-Bold.ttf");
        regular = Typeface.createFromAsset(RuntimeEnvironment.getApplication().getAssets(), "fonts/Tajawal-Regular.ttf");
        light = Typeface.createFromAsset(RuntimeEnvironment.getApplication().getAssets(), "fonts/Tajawal-Light.ttf");
        badge = BitmapFactory.decodeFile("/downloads/badge-3r.png");
        String[][] who = {{"Abu Rakan", "01006962478", "latin"}, {"أبو راكان", "01006962478", "arabic"}};
        for (int theme = 0; theme < 2; theme++) {
            for (String[] p : who) {
                studio(theme == 0, p[0], p[1], p[2], THREE, "");
                ticket(theme == 0, p[0], p[1], p[2], THREE, "");
                seal(theme == 0, p[0], p[1], p[2], THREE, "");
            }
        }
        // his badge as a corner stamp: top-left or bottom-right, placed literally in both languages
        for (String corner : new String[]{"A", "B"}) {
            for (int theme = 0; theme < 2; theme++) {
                for (String[] p : who) {
                    seal(theme == 0, p[0], p[1], p[2], THREE, "-stamp" + corner, corner);
                }
            }
        }
        // how the same card behaves when the list is short, and when it is long
        seal(false, "Abu Rakan", "01006962478", "latin", TWO, "-2rows");
        seal(false, "Abu Rakan", "01006962478", "latin", SIX, "-6rows");
        seal(true, "أبو راكان", "01006962478", "arabic", SIX, "-6rows");
        studio(false, "Abu Rakan", "01006962478", "latin", SIX, "-6rows");
        studio(true, "أبو راكان", "01006962478", "arabic", TWO, "-2rows");
        ticket(false, "Abu Rakan", "01006962478", "latin", SIX, "-6rows");
    }


    private static final String[][] FIVE = {
            {"mobile", "01006962478"},
            {"whatsapp", "+20 100 696 2478"},
            {"facebook", "fb.com/aburakan"},
            {"telegram", "@aburakan"},
            {"instagram", "@abu.rakan"}};
    private static final String[][] LONG = {
            {"mobile", "01006962478"},
            {"whatsapp", "+20 100 696 2478"},
            {"facebook", "facebook.com/mohamed.gamil.aburakan.official"},
            {"linkedin", "linkedin.com/in/mohamed-gamil-aburakan-3rphone"},
            {"telegram", "@aburakan_3r_support_account"}};
    private static final String[][] HANDLES = {
            {"telegram", "@aburakan"},
            {"instagram", "@abu.rakan"},
            {"x", "@aburakan"},
            {"tiktok", "@abu.rakan"},
            {"linkedin", "in/aburakan"},
            {"snapchat", "@aburakan"}};

    @Test public void gridLooks() throws Exception {
        bold = Typeface.createFromAsset(RuntimeEnvironment.getApplication().getAssets(), "fonts/Tajawal-Bold.ttf");
        regular = Typeface.createFromAsset(RuntimeEnvironment.getApplication().getAssets(), "fonts/Tajawal-Regular.ttf");
        light = Typeface.createFromAsset(RuntimeEnvironment.getApplication().getAssets(), "fonts/Tajawal-Light.ttf");
        badge = BitmapFactory.decodeFile("/downloads/badge-3r.png");
        String[][] who = {{"Abu Rakan", "01006962478", "latin"}, {"\u0623\u0628\u0648 \u0631\u0627\u0643\u0627\u0646", "01006962478", "arabic"}};
        for (int theme = 0; theme < 2; theme++) {
            for (String[] p : who) {
                sealGrid(theme == 0, p[0], p[1], p[2], THREE, "-3rows");
                sealGrid(theme == 0, p[0], p[1], p[2], SIX, "-6rows");
                sealGrid(theme == 0, p[0], p[1], p[2], FIVE, "-5rows");
            }
        }
        // a long link, and a list where every value is short enough to sit three abreast
        sealGrid(false, "Abu Rakan", "01006962478", "latin", LONG, "-long");
        sealGrid(true, "\u0623\u0628\u0648 \u0631\u0627\u0643\u0627\u0646", "01006962478", "arabic", LONG, "-long");
        sealGrid(false, "Abu Rakan", "01006962478", "latin", HANDLES, "-3col");
    }

    // ---------------- the three looks ----------------

    /** A studio card: the mark in a sage square, the photo beside the name, the rows, the code on a rule. */
    private void studio(boolean dark, String name, String number, String lang, String[][] rows, String suffix) throws Exception {
        int page = dark ? D_PAGE : L_PAGE, card = dark ? D_CARD : L_CARD;
        int ink = dark ? D_INK : L_INK, sub = D_SUB, line = dark ? D_LINE : L_LINE;
        boolean rtl = "arabic".equals(lang);
        labelInk = dark ? 0xFF9FC0B6 : SAGE_DEEP;

        float ly = 620;                                  // first detail
        float rowsEnd = ly + (rows.length - 1) * 96 + 44;
        float ruleY = rowsEnd + 56;
        float qTop = ruleY + 34;
        float powY = qTop + 240 + 74;
        H = (int) (powY + 96);

        Canvas c = page(page);
        RectF f = new RectF(60, 60, W - 60, H - 60);
        fill(c, f, 56, card);

        RectF mark = rtl ? new RectF(W - 130 - 112, 132, W - 130, 240) : new RectF(130, 132, 242, 240);
        markBadge(c, mark);
        text(c, "3R PHONE", 30, labelInk, bold, rtl ? mark.left - 26 : mark.right + 26, mark.centerY() + 10,
                rtl ? Paint.Align.RIGHT : Paint.Align.LEFT);

        RectF photo = rtl ? new RectF(W - 130 - 208, 300, W - 130, 508) : new RectF(130, 300, 338, 508);
        portrait(c, photo, dark, line);

        float x = rtl ? photo.left - 40 : photo.right + 40;
        Paint.Align align = rtl ? Paint.Align.RIGHT : Paint.Align.LEFT;
        text(c, name, 88, ink, bold, x, 382, align);
        text(c, spaced(number), 46, sub, regular, x, 452, align);

        for (int i = 0; i < rows.length; i++) {
            row(c, rtl, label(lang, rows[i][0]), rows[i][1], ly + i * 96, ink, sub, line);
        }

        line(c, 130, W - 130, ruleY, line, 2);

        float qs = 240;
        float qx = rtl ? W - 130 - qs : 130;
        RectF codeBox = new RectF(qx, qTop, qx + qs, qTop + qs);
        fill(c, codeBox, 22, 0xFFFFFFFF);
        stroke(c, codeBox, 22, line, 2);
        code(c, number, name, new RectF(qx + 20, qTop + 20, qx + qs - 20, qTop + qs - 20));

        float tx = rtl ? 130 : W - 130;
        Paint.Align tal = rtl ? Paint.Align.LEFT : Paint.Align.RIGHT;
        text(c, rtl ? "امسح الكود" : "Scan to save", 40, ink, bold, tx, qTop + 70, tal);
        text(c, rtl ? "بيوصل لبطاقتي" : "it opens my card", 30, sub, regular, tx, qTop + 120, tal);
        text(c, "3R Phone", 30, labelInk, bold, tx, qTop + 192, tal);

        text(c, "Powered by Mohamed Gamil", 26, sub, light, W / 2f, powY, Paint.Align.CENTER);
        save(c, "card-studio-" + (dark ? "dark" : "light") + "-" + lang + suffix);
    }

    /** A ticket: a sage spine, the photo and the name, the rows, a perforation, the code on the stub. */
    private void ticket(boolean dark, String name, String number, String lang, String[][] rows, String suffix) throws Exception {
        int page = dark ? D_PAGE : L_PAGE, card = dark ? D_CARD : L_CARD;
        int ink = dark ? D_INK : L_INK, sub = D_SUB, line = dark ? D_LINE : L_LINE;
        boolean rtl = "arabic".equals(lang);
        labelInk = dark ? 0xFF9FC0B6 : SAGE_DEEP;

        float ly = 560;                                  // first detail
        float rowsEnd = ly + (rows.length - 1) * 92 + 44;
        float dashY = rowsEnd + 56;
        float qTop = dashY + 80;
        float powY = qTop + 250 + 74;
        H = (int) (powY + 96);

        Canvas c = page(page);
        RectF f = new RectF(60, 60, W - 60, H - 60);
        fill(c, f, 56, card);

        RectF spine = rtl ? new RectF(f.right - 34, f.top + 4, f.right - 4, f.bottom - 4)
                : new RectF(f.left + 4, f.top + 4, f.left + 34, f.bottom - 4);
        fill(c, spine, 30, SAGE);

        float x = rtl ? W - 170 : 170;
        Paint.Align align = rtl ? Paint.Align.RIGHT : Paint.Align.LEFT;
        text(c, "3R PHONE", 28, labelInk, bold, x, 190, align);

        RectF photo = rtl ? new RectF(W - 170 - 200, 236, W - 170, 436) : new RectF(170, 236, 370, 436);
        portrait(c, photo, dark, line);

        float nx = rtl ? photo.left - 36 : photo.right + 36;
        text(c, name, 92, ink, bold, nx, 352, align);
        text(c, spaced(number), 50, sub, regular, nx, 428, align);

        for (int i = 0; i < rows.length; i++) {
            row(c, rtl, label(lang, rows[i][0]), rows[i][1], ly + i * 92, ink, sub, line);
        }

        dash(c, 140, W - 140, dashY, line);
        notch(c, 60, dashY, page);
        notch(c, W - 60, dashY, page);

        float qs = 250;
        float qx = rtl ? W - 170 - qs : 170;
        RectF codeBox = new RectF(qx, qTop, qx + qs, qTop + qs);
        fill(c, codeBox, 22, 0xFFFFFFFF);
        stroke(c, codeBox, 22, line, 2);
        code(c, number, name, new RectF(qx + 20, qTop + 20, qx + qs - 20, qTop + qs - 20));

        float tx = rtl ? 140 : W - 140;
        Paint.Align tal = rtl ? Paint.Align.LEFT : Paint.Align.RIGHT;
        text(c, rtl ? "امسح الكود" : "Scan to save", 40, ink, bold, tx, qTop + 70, tal);
        text(c, rtl ? "بيوصل لبطاقتي" : "it opens my card", 30, sub, regular, tx, qTop + 120, tal);
        text(c, "3R Phone", 30, labelInk, bold, tx, qTop + 192, tal);
        text(c, "Powered by Mohamed Gamil", 26, sub, light, W / 2f, powY, Paint.Align.CENTER);
        save(c, "card-ticket-" + (dark ? "dark" : "light") + "-" + lang + suffix);
    }

    /**
     * A seal: his badge stamped on the top of the photo, then the name, the rows and the code,
     * all on one centre line.
     */
    private void seal(boolean dark, String name, String number, String lang, String[][] rows, String suffix) throws Exception {
        seal(dark, name, number, lang, rows, suffix, null);
    }

    /** The seal with his badge stamped in a corner of the card: "A" top-left, "B" bottom-right. */
    private void seal(boolean dark, String name, String number, String lang, String[][] rows, String suffix,
                      String corner) throws Exception {
        int page = dark ? D_PAGE : L_PAGE, card = dark ? D_CARD : L_CARD;
        int ink = dark ? D_INK : L_INK, sub = D_SUB, line = dark ? D_LINE : L_LINE;
        boolean rtl = "arabic".equals(lang);
        labelInk = dark ? 0xFF9FC0B6 : SAGE_DEEP;

        float cx = W / 2f;
        float ly = 830;                                  // first detail label
        float rowsEnd = ly + (rows.length - 1) * 96 + 44;
        float ruleY = rowsEnd + 56;
        float qTop = ruleY + 40;
        float capY = qTop + 280 + 52;
        float powY = capY + 52;
        H = (int) (powY + 96);

        Canvas c = page(page);
        RectF f = new RectF(60, 60, W - 60, H - 60);
        fill(c, f, 56, card);

        portrait(c, new RectF(cx - 140, 262, cx + 140, 542), dark, line);
        // The stamp: literally the corner he named, in both languages, at a size that reads as a
        // mark on the card and still keeps the crown and the word.
        float bs = 208;
        if ("A".equals(corner)) {
            markBadge(c, new RectF(110, 100, 110 + bs, 100 + bs));
        } else if ("B".equals(corner)) {
            markBadge(c, new RectF(W - 110 - bs, H - 100 - bs, W - 110, H - 100));
        }

        text(c, name, 92, ink, bold, cx, 648, Paint.Align.CENTER);
        text(c, spaced(number), 46, sub, regular, cx, 736, Paint.Align.CENTER);

        for (int i = 0; i < rows.length; i++) {
            float y = ly + i * 96;
            text(c, label(lang, rows[i][0]), 24, labelInk, bold, cx, y, Paint.Align.CENTER);
            text(c, rows[i][1], 32, ink, regular, cx, y + 42, Paint.Align.CENTER);
        }

        line(c, 330, W - 330, ruleY, line, 2);

        float qs = 280;
        RectF codeBox = new RectF(cx - qs / 2, qTop, cx + qs / 2, qTop + qs);
        fill(c, codeBox, 24, 0xFFFFFFFF);
        stroke(c, codeBox, 24, line, 2);
        code(c, number, name, new RectF(codeBox.left + 22, qTop + 22, codeBox.right - 22, codeBox.bottom - 22));

        text(c, rtl ? "امسح الكود · بيوصل لبطاقتي" : "scan to save · it opens my card", 30, sub, regular, cx, capY,
                Paint.Align.CENTER);
        text(c, "Powered by Mohamed Gamil", 26, sub, light, cx, powY, Paint.Align.CENTER);
        save(c, "card-seal-" + (dark ? "dark" : "light") + "-" + lang + suffix);
    }


    // ---------------- the grid of details ----------------

    private static final float V_SIZE = 34, L_SIZE = 23;

    /** Breaks a value into at most two lines inside its cell; a value that will not fit is
     *  shortened in the middle, so both ends stay readable and the full value lives in the contact. */
    private java.util.List<String> wrap(Paint p, String s, float maxW) {
        java.util.List<String> out = new java.util.ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String w : s.split(" ")) {
            String cand = cur.length() == 0 ? w : cur + " " + w;
            if (p.measureText(cand) <= maxW) { cur = new StringBuilder(cand); continue; }
            if (cur.length() > 0) out.add(cur.toString());
            if (p.measureText(w) > maxW) { out.add(mid(w, p, maxW)); cur = new StringBuilder(); }
            else cur = new StringBuilder(w);
        }
        if (cur.length() > 0) out.add(cur.toString());
        if (out.size() > 2) {
            StringBuilder rest = new StringBuilder(out.get(1));
            for (int i = 2; i < out.size(); i++) rest.append(' ').append(out.get(i));
            java.util.List<String> two = new java.util.ArrayList<>();
            two.add(out.get(0));
            two.add(mid(rest.toString(), p, maxW));
            return two;
        }
        return out;
    }

    private String mid(String s, Paint p, float maxW) {
        if (p.measureText(s) <= maxW) return s;
        String ell = "\u2026";
        for (int keep = s.length() - 1; keep > 2; keep--) {
            int head = (keep + 1) / 2, tail = keep / 2;
            String cand = s.substring(0, head) + ell + s.substring(s.length() - tail);
            if (p.measureText(cand) <= maxW) return cand;
        }
        return ell;
    }

    /**
     * The details as a grid: two per line, three when every value is short enough to sit three
     * abreast. Label over value in each cell, reading in the card's own direction.
     */
    private void grid(Canvas c, boolean rtl, String lang, String[][] rows, float top, int ink) {
        grid(c, rtl, lang, rows, top, ink, 130, W - 130, 56);
    }

    private void grid(Canvas c, boolean rtl, String lang, String[][] rows, float top, int ink,
                      float left, float right, float gap) {
        Paint pv = new Paint(Paint.ANTI_ALIAS_FLAG);
        pv.setTypeface(regular);
        pv.setTextSize(V_SIZE);
        float widest = 0;
        for (String[] r : rows) widest = Math.max(widest, pv.measureText(r[1]));
        int cols = widest <= (right - left - 2 * gap) / 3f ? 3 : 2;
        float colW = (right - left - gap * (cols - 1)) / cols;

        float y = top;
        for (int i = 0; i < rows.length; i += cols) {
            java.util.List<java.util.List<String>> cells = new java.util.ArrayList<>();
            float h = 0;
            for (int ci = 0; ci < cols; ci++) {
                int idx = i + ci;
                if (idx >= rows.length) { cells.add(null); continue; }
                java.util.List<String> ls = wrap(pv, rows[idx][1], colW);
                cells.add(ls);
                h = Math.max(h, L_SIZE + 14 + ls.size() * (V_SIZE * 1.32f));
            }
            for (int ci = 0; ci < cols; ci++) {
                java.util.List<String> ls = cells.get(ci);
                if (ls == null) continue;
                float x = rtl ? right - ci * (colW + gap) : left + ci * (colW + gap);
                Paint.Align a = rtl ? Paint.Align.RIGHT : Paint.Align.LEFT;
                text(c, label(lang, rows[i + ci][0]), L_SIZE, labelInk, bold, x, y, a);
                for (int k = 0; k < ls.size(); k++) {
                    text(c, ls.get(k), V_SIZE, ink, regular, x, y + L_SIZE + 14 + V_SIZE * 1.02f + k * V_SIZE * 1.32f, a);
                }
            }
            y += h + 54;
        }
    }

    /** The height the grid takes, worked out before the card is drawn. */
    private float gridHeight(String lang, String[][] rows) {
        return gridHeight(lang, rows, 130, W - 130, 56);
    }

    private float gridHeight(String lang, String[][] rows, float left, float right, float gap) {
        Paint pv = new Paint(Paint.ANTI_ALIAS_FLAG);
        pv.setTypeface(regular);
        pv.setTextSize(V_SIZE);
        float widest = 0;
        for (String[] r : rows) widest = Math.max(widest, pv.measureText(r[1]));
        int cols = widest <= (right - left - 2 * gap) / 3f ? 3 : 2;
        float colW = (right - left - gap * (cols - 1)) / cols;
        float total = 0;
        for (int i = 0; i < rows.length; i += cols) {
            float h = 0;
            for (int ci = 0; ci < cols; ci++) {
                int idx = i + ci;
                if (idx >= rows.length) continue;
                java.util.List<String> ls = wrap(pv, rows[idx][1], colW);
                h = Math.max(h, L_SIZE + 14 + ls.size() * (V_SIZE * 1.32f));
            }
            total += h + 54;
        }
        return total;
    }

    /**
     * The seal with the badge stamped top-left, a bigger code, and the details in a grid.
     */
    private void sealGrid(boolean dark, String name, String number, String lang, String[][] rows, String suffix) throws Exception {
        int page = dark ? D_PAGE : L_PAGE, card = dark ? D_CARD : L_CARD;
        int ink = dark ? D_INK : L_INK, sub = D_SUB, line = dark ? D_LINE : L_LINE;
        boolean rtl = "arabic".equals(lang);
        labelInk = dark ? 0xFF9FC0B6 : SAGE_DEEP;

        float cx = W / 2f;
        float gridTop = 800;
        float gridH = gridHeight(lang, rows);
        float ruleY = gridTop + gridH + 10;
        float qs = 380;
        float qTop = ruleY + 44;
        float capY = qTop + qs + 56;
        float powY = capY + 52;
        H = (int) (powY + 96);

        Canvas c = page(page);
        RectF f = new RectF(60, 60, W - 60, H - 60);
        fill(c, f, 56, card);

        portrait(c, new RectF(cx - 140, 262, cx + 140, 542), dark, line);
        markBadge(c, new RectF(110, 100, 318, 308));

        text(c, name, 92, ink, bold, cx, 648, Paint.Align.CENTER);
        text(c, spaced(number), 46, sub, regular, cx, 736, Paint.Align.CENTER);

        grid(c, rtl, lang, rows, gridTop, ink);
        line(c, 130, W - 130, ruleY, line, 2);

        RectF codeBox = new RectF(cx - qs / 2, qTop, cx + qs / 2, qTop + qs);
        fill(c, codeBox, 26, 0xFFFFFFFF);
        stroke(c, codeBox, 26, line, 2);
        code(c, number, name, new RectF(codeBox.left + 24, qTop + 24, codeBox.right - 24, codeBox.bottom - 24));

        text(c, rtl ? "\u0627\u0645\u0633\u062d \u0627\u0644\u0643\u0648\u062f \u00b7 \u0628\u064a\u0648\u0635\u0644 \u0644\u0628\u0637\u0627\u0642\u062a\u064a" : "scan to save \u00b7 it opens my card", 30, sub, regular, cx, capY,
                Paint.Align.CENTER);
        text(c, "Powered by Mohamed Gamil", 26, sub, light, cx, powY, Paint.Align.CENTER);
        save(c, "card-grid-" + (dark ? "dark" : "light") + "-" + lang + suffix);
    }

    // ---------------- four new directions, English ----------------

    @Test public void styles() throws Exception {
        bold = Typeface.createFromAsset(RuntimeEnvironment.getApplication().getAssets(), "fonts/Tajawal-Bold.ttf");
        regular = Typeface.createFromAsset(RuntimeEnvironment.getApplication().getAssets(), "fonts/Tajawal-Regular.ttf");
        light = Typeface.createFromAsset(RuntimeEnvironment.getApplication().getAssets(), "fonts/Tajawal-Light.ttf");
        badge = BitmapFactory.decodeFile("/downloads/badge-3r.png");
        for (int theme = 0; theme < 2; theme++) {
            boolean dark = theme == 1;
            String sfx = dark ? "-dark" : "-light";
            panelStyle(dark, "Abu Rakan", "01006962478", SIX, sfx);
            duoStyle(dark, "Abu Rakan", "01006962478", SIX, sfx);
            bandStyle(dark, "Abu Rakan", "01006962478", SIX, sfx);
            editorialStyle(dark, "Abu Rakan", "01006962478", SIX, sfx);
        }
    }

    /** 1. Panel: the photo stands as a tall rounded panel, the name and number beside it, the code
     *  low on the left with its words to the right. */
    private void panelStyle(boolean dark, String name, String number, String[][] rows, String suffix) throws Exception {
        int page = dark ? D_PAGE : L_PAGE, card = dark ? D_CARD : L_CARD;
        int ink = dark ? D_INK : L_INK, sub = D_SUB, line = dark ? D_LINE : L_LINE;
        labelInk = dark ? 0xFF9FC0B6 : SAGE_DEEP;

        float gridTop = 650;
        float gridH = gridHeight("latin", rows);
        float qTop = gridTop + gridH + 30;
        float qs = 340;
        float capY = qTop + qs + 56;
        float powY = capY + 54;
        H = (int) (powY + 96);

        Canvas c = page(page);
        RectF f = new RectF(60, 60, W - 60, H - 60);
        fill(c, f, 56, card);

        portraitPanel(c, new RectF(100, 130, 400, 560), dark, line, 40);
        markBadge(c, new RectF(830, 110, 980, 260));

        text(c, name, 84, ink, bold, 440, 350, Paint.Align.LEFT);
        text(c, spaced(number), 44, sub, regular, 440, 430, Paint.Align.LEFT);
        text(c, "3R PHONE", 26, labelInk, bold, 440, 512, Paint.Align.LEFT);

        grid(c, false, "latin", rows, gridTop, ink);
        line(c, 130, W - 130, qTop - 14, line, 2);

        RectF codeBox = new RectF(130, qTop, 130 + qs, qTop + qs);
        fill(c, codeBox, 26, 0xFFFFFFFF);
        stroke(c, codeBox, 26, line, 2);
        code(c, number, name, new RectF(codeBox.left + 24, qTop + 24, codeBox.right - 24, codeBox.bottom - 24));

        float tx = 130 + qs + 46;
        text(c, "Scan to save", 42, ink, bold, tx, qTop + 90, Paint.Align.LEFT);
        text(c, "it opens my card", 32, sub, regular, tx, qTop + 150, Paint.Align.LEFT);
        text(c, "3R Phone", 30, labelInk, bold, tx, qTop + 236, Paint.Align.LEFT);

        text(c, "Powered by Mohamed Gamil", 26, sub, light, W / 2f, powY, Paint.Align.CENTER);
        save(c, "card-style-panel" + suffix);
    }

    /** 2. Two-tone: a sage block across the top carries the photo, the name and the number; the
     *  rest is white paper with the details and the code. */
    private void duoStyle(boolean dark, String name, String number, String[][] rows, String suffix) throws Exception {
        int page = dark ? D_PAGE : L_PAGE, card = dark ? D_CARD : L_CARD;
        int ink = dark ? D_INK : L_INK, sub = D_SUB, line = dark ? D_LINE : L_LINE;
        labelInk = dark ? 0xFF9FC0B6 : SAGE_DEEP;
        int block = dark ? 0xFF2E4A43 : SAGE_DEEP;
        int onBlock = 0xFFF6FAF8, onBlockSub = 0xFFC9DCD6;

        float blockBottom = 570;
        float gridTop = 650;
        float gridH = gridHeight("latin", rows);
        float qTop = gridTop + gridH + 30;
        float qs = 340;
        float capY = qTop + qs + 56;
        float powY = capY + 54;
        H = (int) (powY + 96);

        Canvas c = page(page);
        RectF f = new RectF(60, 60, W - 60, H - 60);
        fill(c, f, 56, card);
        fill(c, new RectF(60, 60, W - 60, blockBottom), 56, block);
        c.drawRect(60, blockBottom - 60, W - 60, blockBottom, solid(block));

        float cx = W / 2f;
        portrait(c, new RectF(cx - 100, 130, cx + 100, 330), dark, block);
        text(c, name, 84, onBlock, bold, cx, 440, Paint.Align.CENTER);
        text(c, spaced(number), 42, onBlockSub, regular, cx, 512, Paint.Align.CENTER);

        grid(c, false, "latin", rows, gridTop, ink);

        RectF codeBox = new RectF(cx - qs / 2, qTop, cx + qs / 2, qTop + qs);
        fill(c, codeBox, 26, 0xFFFFFFFF);
        stroke(c, codeBox, 26, line, 2);
        code(c, number, name, new RectF(codeBox.left + 24, qTop + 24, codeBox.right - 24, codeBox.bottom - 24));
        text(c, "scan to save \u00b7 it opens my card", 30, sub, regular, cx, capY, Paint.Align.CENTER);

        markBadge(c, new RectF(100, 108, 248, 256));
        text(c, "Powered by Mohamed Gamil", 26, sub, light, cx, powY, Paint.Align.CENTER);
        save(c, "card-style-duo" + suffix);
    }

    /** 3. Side band: a sage band down the left with the photo at its head and the badge at its
     *  foot, the whole card living in the column beside it. */
    private void bandStyle(boolean dark, String name, String number, String[][] rows, String suffix) throws Exception {
        int page = dark ? D_PAGE : L_PAGE, card = dark ? D_CARD : L_CARD;
        int ink = dark ? D_INK : L_INK, sub = D_SUB, line = dark ? D_LINE : L_LINE;
        labelInk = dark ? 0xFF9FC0B6 : SAGE_DEEP;
        int band = dark ? 0xFF2E4A43 : SAGE_DEEP;

        float left = 360, right = W - 110;
        float gridTop = 400;
        float gridH = gridHeight("latin", rows, left, right, 48);
        float qTop = gridTop + gridH + 40;
        float qs = 340;
        float powY = qTop + qs + 76;
        H = (int) (powY + 70);

        Canvas c = page(page);
        RectF f = new RectF(60, 60, W - 60, H - 60);
        fill(c, f, 56, card);
        c.save();
        Path clip = new Path();
        clip.addRoundRect(f, 56, 56, Path.Direction.CW);
        c.clipPath(clip);
        c.drawRect(60, 60, 300, H - 60, solid(band));
        c.restore();

        portrait(c, new RectF(105, 150, 255, 300), dark, band);
        markBadge(c, new RectF(105, H - 100 - 150, 255, H - 100));

        text(c, name, 78, ink, bold, left, 230, Paint.Align.LEFT);
        text(c, spaced(number), 42, sub, regular, left, 300, Paint.Align.LEFT);

        grid(c, false, "latin", rows, gridTop, ink, left, right, 48);

        float qx = right - qs;
        RectF codeBox = new RectF(qx, qTop, right, qTop + qs);
        fill(c, codeBox, 26, 0xFFFFFFFF);
        stroke(c, codeBox, 26, line, 2);
        code(c, number, name, new RectF(codeBox.left + 24, qTop + 24, codeBox.right - 24, codeBox.bottom - 24));

        text(c, "Scan to save", 38, ink, bold, left, qTop + 110, Paint.Align.LEFT);
        text(c, "it opens my card", 30, sub, regular, left, qTop + 166, Paint.Align.LEFT);
        text(c, "3R Phone", 28, labelInk, bold, left, qTop + 240, Paint.Align.LEFT);

        text(c, "Powered by Mohamed Gamil", 26, sub, light, (left + right) / 2f, powY, Paint.Align.CENTER);
        save(c, "card-style-band" + suffix);
    }

    /** 4. Editorial: no frame at all, the page is the card, a very large name, cells separated by
     *  hairlines, and the code given real room at the foot. */
    private void editorialStyle(boolean dark, String name, String number, String[][] rows, String suffix) throws Exception {
        int page = dark ? D_PAGE : L_PAGE;
        int ink = dark ? D_INK : L_INK, sub = D_SUB, line = dark ? D_LINE : L_LINE;
        labelInk = dark ? 0xFF9FC0B6 : SAGE_DEEP;

        float left = 100, right = W - 100;
        float rowsTop = 600;
        int cols = 2;
        float colW = (right - left - 56) / cols;
        float rowsH = (rows.length + cols - 1) / cols * 118f;
        float qs = 400;
        float qTop = rowsTop + rowsH + 50;
        float powY = qTop + qs + 84;
        H = (int) (powY + 60);

        Canvas c = page(page);
        markBadge(c, new RectF(right - 150, 100, right, 250));
        portrait(c, new RectF(left, 120, left + 190, 310), dark, line);

        text(c, name, 116, ink, bold, left, 470, Paint.Align.LEFT);
        text(c, spaced(number), 44, sub, regular, left, 540, Paint.Align.LEFT);

        // cells, each line held apart by a hairline rather than a box
        Paint pv = new Paint(Paint.ANTI_ALIAS_FLAG);
        pv.setTypeface(regular);
        pv.setTextSize(V_SIZE);
        for (int i = 0; i < rows.length; i += cols) {
            float y = rowsTop + (i / cols) * 118f;
            line(c, left, right, y, line, 2);
            for (int ci = 0; ci < cols && i + ci < rows.length; ci++) {
                float x = left + ci * (colW + 56);
                text(c, label("latin", rows[i + ci][0]), L_SIZE, labelInk, bold, x, y + 40, Paint.Align.LEFT);
                java.util.List<String> ls = wrap(pv, rows[i + ci][1], colW);
                for (int k = 0; k < ls.size() && k < 2; k++) {
                    text(c, ls.get(k), V_SIZE, ink, regular, x, y + 40 + 44 + k * 44, Paint.Align.LEFT);
                }
            }
        }
        line(c, left, right, rowsTop + rowsH, line, 2);

        float qx = right - qs;
        RectF codeBox = new RectF(qx, qTop, right, qTop + qs);
        fill(c, codeBox, 26, 0xFFFFFFFF);
        stroke(c, codeBox, 26, line, 2);
        code(c, number, name, new RectF(codeBox.left + 24, qTop + 24, codeBox.right - 24, codeBox.bottom - 24));

        text(c, "Scan to save", 44, ink, bold, qx - 56, qTop + 150, Paint.Align.RIGHT);
        text(c, "it opens my card", 32, sub, regular, qx - 56, qTop + 212, Paint.Align.RIGHT);

        text(c, "Powered by Mohamed Gamil", 26, sub, light, W / 2f, powY, Paint.Align.CENTER);
        save(c, "card-style-editorial" + suffix);
    }

    private Paint solid(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        return p;
    }

    /** The photo as a tall rounded panel instead of a disc. */
    private void portraitPanel(Canvas c, RectF box, boolean dark, int line, float radius) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(dark ? DARK_SAGE_PALE : SAGE_PALE);
        c.drawRoundRect(box, radius, radius, p);
        c.save();
        Path clip = new Path();
        clip.addRoundRect(box, radius, radius, Path.Direction.CW);
        c.clipPath(clip);
        float r = box.width() * 0.62f;
        float cx = box.centerX(), cy = box.centerY() - box.height() * 0.04f;
        p.setColor(dark ? 0xFF6E8E85 : 0xFFA9C3BA);
        c.drawCircle(cx, cy - r * 0.24f, r * 0.34f, p);
        c.drawRoundRect(new RectF(cx - r * 0.60f, cy + r * 0.18f, cx + r * 0.60f, box.bottom + r), r * 0.6f, r * 0.6f, p);
        c.restore();
        Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(3);
        ring.setColor(line);
        c.drawRoundRect(box, radius, radius, ring);
    }

    // ---------------- the card's parts ----------------

    /** His badge, drawn whole: the gold edge, the crown and the stars are never cropped. */
    private void markBadge(Canvas c, RectF box) {
        if (badge == null) return;
        float bw = badge.getWidth(), bh = badge.getHeight();
        float scale = Math.min(box.width() / bw, box.height() / bh);
        float w = bw * scale, h = bh * scale;
        RectF dst = new RectF(box.centerX() - w / 2, box.centerY() - h / 2, box.centerX() + w / 2, box.centerY() + h / 2);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        c.drawBitmap(badge, new android.graphics.Rect(0, 0, (int) bw, (int) bh), dst, p);
    }

    /**
     * Where his photo goes. A stand-in for now: a soft portrait disc in the card's own sage, with a
     * hairline ring, so the place reads as a photo and nothing shouts beside the gold.
     */
    private void portrait(Canvas c, RectF box, boolean dark, int line) {
        float r = box.width() / 2f;
        float cx = box.centerX(), cy = box.centerY();
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(dark ? DARK_SAGE_PALE : SAGE_PALE);
        c.drawCircle(cx, cy, r, p);
        c.save();
        Path clip = new Path();
        clip.addCircle(cx, cy, r - 1, Path.Direction.CW);
        c.clipPath(clip);
        p.setColor(dark ? 0xFF6E8E85 : 0xFFA9C3BA);
        c.drawCircle(cx, cy - r * 0.22f, r * 0.30f, p);
        c.drawRoundRect(new RectF(cx - r * 0.52f, cy + r * 0.20f, cx + r * 0.52f, cy + r * 0.98f), r * 0.52f, r * 0.52f, p);
        c.restore();
        Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        ring.setStyle(Paint.Style.STROKE);
        ring.setStrokeWidth(3);
        ring.setColor(line);
        c.drawCircle(cx, cy, r - 1.5f, ring);
    }

    /** One line of the card's details: the label small above the value, both on the reading edge. */
    private void row(Canvas c, boolean rtl, String label, String value, float y, int ink, int sub, int line) {
        float x = rtl ? W - 130 : 130;
        Paint.Align a = rtl ? Paint.Align.RIGHT : Paint.Align.LEFT;
        text(c, label, 26, labelInk, bold, x, y, a);
        text(c, value, 38, ink, regular, x, y + 44, a);
    }

    private String label(String lang, String what) {
        boolean ar = "arabic".equals(lang);
        if ("whatsapp".equals(what)) return ar ? "واتساب" : "WhatsApp";
        if ("facebook".equals(what)) return ar ? "فيسبوك" : "Facebook";
        if ("telegram".equals(what)) return ar ? "تليجرام" : "Telegram";
        if ("instagram".equals(what)) return ar ? "إنستجرام" : "Instagram";
        if ("linkedin".equals(what)) return ar ? "لينكدإن" : "LinkedIn";
        if ("x".equals(what)) return ar ? "إكس" : "X";
        if ("tiktok".equals(what)) return ar ? "تيك توك" : "TikTok";
        if ("snapchat".equals(what)) return ar ? "سناب شات" : "Snapchat";
        return ar ? "موبايل" : "Mobile";
    }

    // ---------------- drawing ----------------

    private Bitmap cur;

    private Canvas page(int color) {
        cur = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(cur);
        c.drawColor(color);
        return c;
    }

    private void fill(Canvas c, RectF r, float radius, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        c.drawRoundRect(r, radius, radius, p);
    }

    private void stroke(Canvas c, RectF r, float radius, int color, float w) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(color);
        p.setStrokeWidth(w);
        c.drawRoundRect(r, radius, radius, p);
    }

    private void line(Canvas c, float x1, float x2, float y, int color, float w) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStrokeWidth(w);
        c.drawLine(x1, y, x2, y, p);
    }

    private void dash(Canvas c, float x1, float x2, float y, int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        p.setStrokeWidth(3);
        float step = 26;
        for (float x = x1; x < x2; x += step) c.drawLine(x, y, Math.min(x + 14, x2), y, p);
    }

    /** The half-circle a torn ticket leaves behind: the page colour, so the card reads as cut. */
    private void notch(Canvas c, float x, float y, int pageColor) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(pageColor);
        c.drawCircle(x, y, 30, p);
    }

    private void text(Canvas c, String s, float size, int color, Typeface tf, float x, float y, Paint.Align align) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(tf);
        p.setTextSize(size);
        p.setColor(color);
        p.setTextAlign(align);
        c.drawText(s, x, y, p);
    }

    private String spaced(String number) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < number.length(); i++) {
            if (i > 0) b.append(' ');
            b.append(number.charAt(i));
        }
        return b.toString();
    }

    /** A real code, the same one the app makes: the vCard of this name and number. */
    private void code(Canvas c, String number, String name, RectF box) {
        String vcard = "BEGIN:VCARD\nVERSION:3.0\nFN:" + name + "\nTEL;TYPE=CELL:" + number + "\nEND:VCARD";
        boolean[][] m = Qr.encode(vcard);
        if (m == null) return;
        int n = m.length, quiet = 2, total = n + quiet * 2;
        float module = Math.min(box.width(), box.height()) / total;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF111111);
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                if (!m[y][x]) continue;
                float l = box.left + (x + quiet) * module, t = box.top + (y + quiet) * module;
                c.drawRect(l, t, l + module, t + module, p);
            }
        }
    }

    private void save(Canvas c, String name) throws Exception {
        Bitmap b = cur;
        File out = new File("/tmp/study/" + name + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath());
    }
}
