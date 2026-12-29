package com.r3.phone;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.ArrayList;
import java.util.List;

/**
 * The card itself, drawn exactly as the render he picked: a sage block on top carrying his badge,
 * his photo, his name and his number, and the white paper below carrying the details in columns,
 * the square and the line under it. Drawn in the render's own 1080-wide units and scaled to the
 * width the screen gives it, so it looks the same on every phone.
 */
class CardView extends View {
    private static final float DW = 1080f;
    private static final float BLOCK_BOTTOM = 570f;
    private static final float GRID_TOP = 650f;
    private static final float QR = 340f;
    private static final float V_SIZE = 34f, L_SIZE = 23f, COL_GAP = 56f, ROW_GAP = 54f;
    private static final float MARGIN = 130f, RADIUS = 56f;

    private CardStore d = new CardStore();
    private Bitmap photo, cover, badge;
    private Typeface bold, regular, light;

    private int cardBg, block, ink, sub, labelInk, line;

    CardView(Context c) {
        super(c);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
        bold = Typeface.createFromAsset(c.getAssets(), "fonts/Tajawal-Bold.ttf");
        regular = Typeface.createFromAsset(c.getAssets(), "fonts/Tajawal-Regular.ttf");
        light = Typeface.createFromAsset(c.getAssets(), "fonts/Tajawal-Light.ttf");
        badge = BitmapFactory.decodeResource(getResources(), R.drawable.badge_3r);
        colours();
    }

    private void colours() {
        Context c = getContext();
        cardBg = T.cardSurface(c);
        boolean dark = !T.lightSurface(cardBg);
        block = dark ? 0xFF2E4A43 : 0xFF4F6F66;
        ink = T.onCard(c, 0xFFF2F4F8);
        sub = T.onCard(c, 0x8CF2F4F8);
        labelInk = dark ? 0xFF9FC0B6 : 0xFF4F6F66;
        line = dark ? 0xFF2C3947 : 0xFFE6EAED;
    }

    /** Words changed and no picture did: no reload, just draw it again. */
    void refresh() { invalidate(); }

    void setData(CardStore d) {
        this.d = d;
        photo = d.photoBitmap();
        cover = d.coverBitmap();
        requestLayout();
        invalidate();
    }

    // ---------- measuring ----------

    private float gridHeight() {
        Paint p = valuePaint();
        float left = MARGIN, right = DW - MARGIN;
        int cols = cols(p, left, right);
        float colW = (right - left - COL_GAP * (cols - 1)) / cols;
        float total = 0;
        for (int i = 0; i < d.rows.size(); i += cols) {
            float h = 0;
            for (int ci = 0; ci < cols && i + ci < d.rows.size(); ci++) {
                List<String> ls = wrap(p, d.rows.get(i + ci)[1], colW);
                h = Math.max(h, L_SIZE + 14 + ls.size() * (V_SIZE * 1.32f));
            }
            total += h + ROW_GAP;
        }
        return total;
    }

    private float designHeight() {
        float qTop = GRID_TOP + gridHeight() + 30;
        float capY = qTop + QR + 56;
        float powY = capY + 54;
        return powY + 96;
    }

    @Override protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec);
        float s = w / DW;
        setMeasuredDimension(w, (int) Math.ceil(designHeight() * s));
    }

    // ---------- drawing ----------

    @Override protected void onDraw(Canvas c) {
        colours();
        float s = getWidth() / DW;
        c.save();
        c.scale(s, s);
        float H = designHeight();

        RectF card = new RectF(60, 60, DW - 60, H - 60);
        Path cardPath = new Path();
        cardPath.addRoundRect(card, RADIUS, RADIUS, Path.Direction.CW);
        fill(c, card, RADIUS, cardBg);

        // the block across the top: his cover if he set one, otherwise the sage
        c.save();
        c.clipPath(cardPath);
        RectF top = new RectF(60, 60, DW - 60, BLOCK_BOTTOM);
        if (cover != null) {
            c.save();
            c.clipRect(top);
            crop(c, cover, top);
            c.restore();
            Paint scrim = new Paint(Paint.ANTI_ALIAS_FLAG);
            scrim.setColor(0x99000000);
            c.drawRect(top, scrim);
        } else {
            c.drawRect(top, solid(block));
        }
        c.restore();

        mark(c, new RectF(100, 108, 248, 256));
        face(c, new RectF(DW / 2f - 100, 130, DW / 2f + 100, 330));

        text(c, d.name.isEmpty() ? "3R Phone" : d.name, 84, 0xFFF6FAF8, bold, DW / 2f, 440, Paint.Align.CENTER);
        if (!d.number.isEmpty()) {
            text(c, spaced(d.number), 42, 0xFFC9DCD6, regular, DW / 2f, 512, Paint.Align.CENTER);
        }

        grid(c);

        float qTop = GRID_TOP + gridHeight() + 30;
        RectF plate = new RectF(DW / 2f - QR / 2, qTop, DW / 2f + QR / 2, qTop + QR);
        fill(c, plate, 26, 0xFFFFFFFF);
        stroke(c, plate, 26, line, 2);
        square(c, new RectF(plate.left + 24, qTop + 24, plate.right - 24, plate.bottom - 24));

        text(c, Loc.t("scan to save · it opens my card"), 30, sub, regular, DW / 2f, qTop + QR + 56,
                Paint.Align.CENTER);
        text(c, "Powered by Mohamed Gamil", 26, sub, light, DW / 2f, qTop + QR + 56 + 54, Paint.Align.CENTER);
        c.restore();
    }

    /** The details as columns: two per line, three when every value is short enough. */
    private void grid(Canvas c) {
        Paint p = valuePaint();
        float left = MARGIN, right = DW - MARGIN;
        int cols = cols(p, left, right);
        float colW = (right - left - COL_GAP * (cols - 1)) / cols;
        boolean rtl = Loc.isAr();
        float y = GRID_TOP;
        for (int i = 0; i < d.rows.size(); i += cols) {
            List<List<String>> cells = new ArrayList<>();
            float h = 0;
            for (int ci = 0; ci < cols; ci++) {
                int idx = i + ci;
                if (idx >= d.rows.size()) { cells.add(null); continue; }
                List<String> ls = wrap(p, d.rows.get(idx)[1], colW);
                cells.add(ls);
                h = Math.max(h, L_SIZE + 14 + ls.size() * (V_SIZE * 1.32f));
            }
            for (int ci = 0; ci < cols; ci++) {
                List<String> ls = cells.get(ci);
                if (ls == null) continue;
                float x = rtl ? right - ci * (colW + COL_GAP) : left + ci * (colW + COL_GAP);
                Paint.Align a = rtl ? Paint.Align.RIGHT : Paint.Align.LEFT;
                text(c, CardStore.label(d.rows.get(i + ci)[0]), L_SIZE, labelInk, bold, x, y, a);
                for (int k = 0; k < ls.size(); k++) {
                    text(c, ls.get(k), V_SIZE, ink, regular, x,
                            y + L_SIZE + 14 + V_SIZE * 1.02f + k * V_SIZE * 1.32f, a);
                }
            }
            y += h + ROW_GAP;
        }
    }

    private int cols(Paint p, float left, float right) {
        float widest = 0;
        for (String[] r : d.rows) widest = Math.max(widest, p.measureText(r[1]));
        return widest <= (right - left - 2 * COL_GAP) / 3f ? 3 : 2;
    }

    private Paint valuePaint() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(regular);
        p.setTextSize(V_SIZE);
        return p;
    }

    /** Breaks a value inside its cell; a single long token is shortened in the middle. */
    private List<String> wrap(Paint p, String s, float maxW) {
        List<String> out = new ArrayList<>();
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
            List<String> two = new ArrayList<>();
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

    // ---------- parts ----------

    private void mark(Canvas c, RectF box) {
        if (badge == null) return;
        float bw = badge.getWidth(), bh = badge.getHeight();
        float scale = Math.min(box.width() / bw, box.height() / bh);
        float w = bw * scale, h = bh * scale;
        RectF dst = new RectF(box.centerX() - w / 2, box.centerY() - h / 2,
                box.centerX() + w / 2, box.centerY() + h / 2);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        c.drawBitmap(badge, new android.graphics.Rect(0, 0, (int) bw, (int) bh), dst, p);
    }

    /** His photo in a disc; before he picks one, a quiet figure in the card's own sage. */
    private void face(Canvas c, RectF box) {
        float r = box.width() / 2f, cx = box.centerX(), cy = box.centerY();
        if (photo != null) {
            c.save();
            Path clip = new Path();
            clip.addCircle(cx, cy, r, Path.Direction.CW);
            c.clipPath(clip);
            crop(c, photo, box);
            c.restore();
            Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(4);
            ring.setColor(0x33FFFFFF);
            c.drawCircle(cx, cy, r - 2, ring);
            return;
        }
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFFE7EFEB);
        c.drawCircle(cx, cy, r, p);
        c.save();
        Path clip = new Path();
        clip.addCircle(cx, cy, r - 1, Path.Direction.CW);
        c.clipPath(clip);
        p.setColor(0xFFA9C3BA);
        c.drawCircle(cx, cy - r * 0.22f, r * 0.30f, p);
        c.drawRoundRect(new RectF(cx - r * 0.52f, cy + r * 0.20f, cx + r * 0.52f, cy + r * 0.98f),
                r * 0.52f, r * 0.52f, p);
        c.restore();
    }

    /** The square: his card as a contact, as much of it as the code can hold. */
    private void square(Canvas c, RectF box) {
        String text = d.qrText();
        boolean[][] m = Qr.encode(text);
        if (m == null) return;
        int n = m.length, quiet = 2, total = n + quiet * 2;
        float module = Math.min(box.width(), box.height()) / total;
        float ox = box.left + (box.width() - module * total) / 2f;
        float oy = box.top + (box.height() - module * total) / 2f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF111111);
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                if (!m[y][x]) continue;
                float l = ox + (x + quiet) * module, t = oy + (y + quiet) * module;
                c.drawRect(l, t, l + module, t + module, p);
            }
        }
    }

    // ---------- small drawing helpers ----------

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

    private Paint solid(int color) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(color);
        return p;
    }

    /** Draws a picture into a box, cropped to fill it without stretching. */
    private void crop(Canvas c, Bitmap b, RectF box) {
        float bw = b.getWidth(), bh = b.getHeight();
        float scale = Math.max(box.width() / bw, box.height() / bh);
        float w = bw * scale, h = bh * scale;
        RectF dst = new RectF(box.centerX() - w / 2, box.centerY() - h / 2,
                box.centerX() + w / 2, box.centerY() + h / 2);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        c.drawBitmap(b, new android.graphics.Rect(0, 0, (int) bw, (int) bh), dst, p);
    }

    private void text(Canvas c, String s, float size, int color, Typeface tf, float x, float y, Paint.Align a) {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setTypeface(tf);
        p.setTextSize(size);
        p.setColor(color);
        p.setTextAlign(a);
        c.drawText(s, x, y, p);
    }

    private String spaced(String n) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n.length(); i++) {
            if (i > 0) b.append(' ');
            b.append(n.charAt(i));
        }
        return b.toString();
    }

    /** The card as a picture at the size he would share it: 1080 wide. */
    Bitmap export() {
        int w = 1080;
        int h = (int) Math.ceil(designHeight());
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        int pad = G.dp(getContext(), 8);
        c.drawColor(T.opaquePage(getContext()));
        int saveW = getWidth(), saveH = getHeight();
        c.save();
        c.scale((float) w / DW, (float) w / DW);
        draw(c);
        c.restore();
        if (saveW == 0) { /* not laid out yet: nothing to restore */ }
        return b;
    }
}
