package com.r3.phone;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * The end of the tour: the things that only happen inside a real call, so they cannot be pointed at
 * on a screen without one. One picture and one line each, merge, two calls, hold, a new call, notes
 * and a message, and auto redial. The pictures are drawn from the app's own shapes and icons.
 */
public class TourPicturesActivity extends Activity {

    /** The six call-only features, in order. */
    private static final String[][] CARDS = {
            {"merge", "Merging two calls",
                    "With a call running, tap Add call and dial the second person, then Merge. The two become one call and everyone hears everyone."},
            {"swap", "Moving between two calls",
                    "When two calls are up, the strip at the bottom shows one card per call. Tap a card to move to that call; the other one waits on hold."},
            {"hold", "Hold",
                    "Hold pauses the call: the other side hears nothing until you tap it again. The card shows a hold badge, so you never wonder whether they can hear you."},
            {"addcall", "A new call during a call",
                    "Add call starts a second call without dropping the first. The first stays on hold until you merge the two or switch back to it."},
            {"notes", "Notes and a message during a call",
                    "Notes opens a pad you can write on while the call runs. Message sends an SMS to the person you are talking to, without leaving the call."},
            {"redial", "Auto redial",
                    "After a call that did not connect, Auto redial keeps trying on the same SIM, with a notice you can stop from the shade. It clears itself when the call is answered or the tries end."},
    };

    private int index = 0;
    private LinearLayout host;

    private int dp(float v) { return G.dp(this, v); }

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    @Override protected void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        G.style(this);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setBackgroundColor(T.opaquePage(this));
        G.insets(root, sv);
        sv.setFillViewport(true);
        host = new LinearLayout(this);
        host.setOrientation(LinearLayout.VERTICAL);
        host.setGravity(Gravity.CENTER_VERTICAL);
        host.setPadding(dp(16), dp(8), dp(16), dp(30));
        sv.addView(host);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        show();
    }

    private void show() {
        host.removeAllViews();
        String[] card = CARDS[index];

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, dp(6), 0, dp(6));
        TextView skip = G.tv(this, Loc.t("Skip"), 14, T.accent(this));
        skip.setTypeface(Loc.bold());
        skip.setPadding(dp(10), dp(10), dp(10), dp(10));
        skip.setOnClickListener(v -> finish());
        head.addView(skip);
        TextView n = G.tv(this, Loc.t("Step") + " " + (Tour.STEPS.size() + index + 1) + " " + Loc.t("of") + " "
                + (Tour.STEPS.size() + CARDS.length), 12, 0x99000000);
        n.setGravity(Gravity.CENTER);
        head.addView(n, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(new View(this), new LinearLayout.LayoutParams(dp(40), dp(1)));
        host.addView(head);

        FrameLayout art = new FrameLayout(this);
        art.setBackground(G.round(this, 26, 0xFFFFFFFF));
        art.addView(new Pic(this, card[0]), new FrameLayout.LayoutParams(-1, dp(190)));
        host.addView(art, new LinearLayout.LayoutParams(-1, dp(190)));

        TextView t = G.tv(this, Loc.t(card[1]), 20, 0xFF11150F);
        t.setTypeface(Loc.bold());
        t.setPadding(0, dp(16), 0, 0);
        host.addView(t);

        TextView body = G.tv(this, Loc.t(card[2]), 14, 0x99000000);
        body.setTypeface(Loc.regular());
        body.setLineSpacing(dp(4), 1f);
        body.setPadding(0, dp(8), 0, 0);
        host.addView(body);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(20), 0, 0);
        if (index > 0) {
            TextView back = G.tv(this, Loc.t("Back"), 15, 0x99000000);
            back.setTypeface(Loc.bold());
            back.setGravity(Gravity.CENTER);
            back.setPadding(dp(18), dp(13), dp(18), dp(13));
            back.setBackground(G.round(this, 18, 0x0F000000));
            back.setOnClickListener(v -> { index--; show(); });
            row.addView(back, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        boolean last = index == CARDS.length - 1;
        TextView next = G.tv(this, Loc.t(last ? "Done" : "Next"), 15, 0xFFFFFFFF);
        next.setTypeface(Loc.bold());
        next.setGravity(Gravity.CENTER);
        next.setPadding(dp(18), dp(13), dp(18), dp(13));
        next.setBackground(G.round(this, 18, T.accent(this)));
        next.setOnClickListener(v -> {
            if (last) { Tour.finish(this); finish(); return; }
            index++;
            show();
        });
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, -2, index > 0 ? 1.4f : 1f);
        if (index > 0) nl.setMarginStart(dp(10));
        row.addView(next, nl);
        host.addView(row);
    }

    /** One drawn picture: the app's shapes, colours and icons, no photos and no real people. */
    static class Pic extends View {
        private final String kind;
        private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);

        Pic(Context c, String kind) {
            super(c);
            this.kind = kind;
            line.setStyle(Paint.Style.STROKE);
            line.setStrokeWidth(G.dp(c, 2.5f));
            line.setStrokeCap(Paint.Cap.ROUND);
        }

        private int accent() { return T.accent(getContext()); }
        private int ink() { return 0xFF11150F; }
        private int soft() { return 0xFFEFF3F0; }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), h = getHeight();
            float cx = w / 2f, cy = h / 2f;
            int cardW = (int) (w * 0.52f), cardH = (int) (h * 0.30f);
            switch (kind) {
                case "merge": {
                    callCard(c, cx - cardW / 2f, cy - cardH - G.dp(getContext(), 16), cardW, cardH, true);
                    callCard(c, cx - cardW / 2f, cy + G.dp(getContext(), 16), cardW, cardH, false);
                    badge(c, R.drawable.ic_people, cx + cardW / 2f - G.dp(getContext(), 4), cy);
                    break;
                }
                case "swap": {
                    callCard(c, cx - cardW / 2f, cy - cardH - G.dp(getContext(), 14), cardW, cardH, true);
                    callCard(c, cx - cardW / 2f, cy + G.dp(getContext(), 14), cardW, cardH, false);
                    line.setColor(accent());
                    Path p = new Path();
                    p.moveTo(cx + cardW / 2f + G.dp(getContext(), 14), cy - G.dp(getContext(), 18));
                    p.lineTo(cx + cardW / 2f + G.dp(getContext(), 14), cy + G.dp(getContext(), 18));
                    c.drawPath(p, line);
                    break;
                }
                case "hold": {
                    callCard(c, cx - cardW / 2f, cy - cardH / 2f, cardW, cardH, true);
                    badge(c, R.drawable.ic_pause, cx + cardW / 2f - G.dp(getContext(), 4), cy);
                    break;
                }
                case "addcall": {
                    callCard(c, cx - cardW / 2f - G.dp(getContext(), 10), cy - cardH / 2f, cardW, cardH, true);
                    badge(c, R.drawable.ic_person_add, cx + cardW / 2f - G.dp(getContext(), 4), cy);
                    break;
                }
                case "notes": {
                    bubble(c, cx - cardW / 2f, cy - cardH / 2f, cardW, cardH);
                    badge(c, R.drawable.ic_edit, cx + cardW / 2f - G.dp(getContext(), 4), cy);
                    break;
                }
                default: {
                    callCard(c, cx - cardW / 2f, cy - cardH / 2f - G.dp(getContext(), 10), cardW, cardH, true);
                    badge(c, R.drawable.ic_alarm, cx + cardW / 2f - G.dp(getContext(), 4), cy - G.dp(getContext(), 4));
                    // the notice that clears itself, drawn as a small bar under the call
                    fill.setColor(0xFFEFF3F0);
                    c.drawRoundRect(new RectF(cx - cardW / 2f, cy + cardH / 2f + G.dp(getContext(), 12),
                            cx + cardW / 2f, cy + cardH / 2f + G.dp(getContext(), 34)), G.dp(getContext(), 11), G.dp(getContext(), 11), fill);
                    break;
                }
            }
        }

        /** A small mock of a call card: photo disc, name line, status line. */
        private void callCard(Canvas c, float x, float y, int w, int h, boolean lit) {
            fill.setColor(lit ? 0xFFFFFFFF : 0xFFF7F9F7);
            c.drawRoundRect(new RectF(x, y, x + w, y + h), G.dp(getContext(), 16), G.dp(getContext(), 16), fill);
            line.setColor(0x22000000);
            line.setStyle(Paint.Style.STROKE);
            c.drawRoundRect(new RectF(x, y, x + w, y + h), G.dp(getContext(), 16), G.dp(getContext(), 16), line);
            fill.setColor(accent());
            float r = h * 0.30f;
            c.drawCircle(x + G.dp(getContext(), 26), y + h / 2f, r, fill);
            fill.setColor(0x33000000);
            c.drawRoundRect(new RectF(x + G.dp(getContext(), 26) + r + G.dp(getContext(), 12), y + h / 2f - G.dp(getContext(), 9),
                    x + w - G.dp(getContext(), 18), y + h / 2f - G.dp(getContext(), 2)), G.dp(getContext(), 4), G.dp(getContext(), 4), fill);
            fill.setColor(0x1A000000);
            c.drawRoundRect(new RectF(x + G.dp(getContext(), 26) + r + G.dp(getContext(), 12), y + h / 2f + G.dp(getContext(), 4),
                    x + w - G.dp(getContext(), 48), y + h / 2f + G.dp(getContext(), 10)), G.dp(getContext(), 3), G.dp(getContext(), 3), fill);
        }

        private void bubble(Canvas c, float x, float y, int w, int h) {
            fill.setColor(0xFFFFFFFF);
            RectF r = new RectF(x, y, x + w, y + h);
            c.drawRoundRect(r, G.dp(getContext(), 16), G.dp(getContext(), 16), fill);
            line.setColor(0x22000000);
            line.setStyle(Paint.Style.STROKE);
            c.drawRoundRect(r, G.dp(getContext(), 16), G.dp(getContext(), 16), line);
            fill.setColor(0x1A000000);
            for (int i = 0; i < 3; i++) {
                float yy = y + h * 0.30f + i * G.dp(getContext(), 14);
                c.drawRoundRect(new RectF(x + G.dp(getContext(), 18), yy, x + w - G.dp(getContext(), 60) + i * G.dp(getContext(), 12), yy + G.dp(getContext(), 6)),
                        G.dp(getContext(), 3), G.dp(getContext(), 3), fill);
            }
        }

        /** The icon on a white disc, so it reads as a badge on the picture and not as part of a card. */
        private void badge(Canvas c, int res, float cx, float cy) {
            Context ctx = getContext();
            fill.setColor(0xFFFFFFFF);
            c.drawCircle(cx, cy, G.dp(ctx, 24), fill);
            line.setStyle(Paint.Style.STROKE);
            line.setColor(0x14000000);
            c.drawCircle(cx, cy, G.dp(ctx, 24), line);
            int size = G.dp(ctx, 26);
            icon(c, res, cx - size / 2f, cy - size / 2f, size, accent());
        }

        private void icon(Canvas c, int res, float x, float y, int size, int color) {
            Drawable d = getContext().getDrawable(res);
            if (d == null) return;
            d.setTint(color);
            d.setBounds((int) x, (int) y, (int) x + size, (int) y + size);
            d.draw(c);
        }
    }
}
