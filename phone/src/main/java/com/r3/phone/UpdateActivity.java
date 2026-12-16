package com.r3.phone;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Updater;

/**
 * The update, on its own screen: calm, light, and honest about what is happening. A fine ring of
 * ticks carries the percentage, and one card carries the three numbers that matter. The download
 * runs on its own thread straight to disk, so this screen only draws and closing it costs nothing:
 * the part that arrived stays on disk and the next attempt continues from there.
 */
public class UpdateActivity extends Activity {

    static final String EXTRA_CODE = "code", EXTRA_NAME = "name", EXTRA_URL = "url",
            EXTRA_SHA = "sha256", EXTRA_SIZE = "size", EXTRA_NOTES = "notes";

    private static final int SAGE = 0xFF6E8F7B, INK = 0xFF1B211D, MUTED = 0xFF8A938C,
            HAIR = 0xFFEDEFEE, PAPER = 0xFFF6F7F6, CARD = 0xFFFFFFFF;
    private static final String CREDIT = "\u00a9 2026 3R Company \u00b7 Mohamed Gamil \u00b7 All rights reserved";

    private TickRing ring;
    private TextView percentT, downloadedT, speedT, remainingT, stateT, actionT;
    private Updater.Info info;
    private Updater.Task task;
    private boolean finished;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        info = new Updater.Info();
        Intent i = getIntent();
        info.code = i.getIntExtra(EXTRA_CODE, 0);
        info.name = i.getStringExtra(EXTRA_NAME);
        info.url = i.getStringExtra(EXTRA_URL);
        info.sha256 = i.getStringExtra(EXTRA_SHA);
        info.size = i.getLongExtra(EXTRA_SIZE, 0);
        info.notes = i.getStringExtra(EXTRA_NOTES);
        build();
        start();
    }

    /** Opens the update screen for a version the updater just found. */
    static void open(Activity a, Updater.Info i) {
        a.startActivity(new Intent(a, UpdateActivity.class)
                .putExtra(EXTRA_CODE, i.code).putExtra(EXTRA_NAME, i.name).putExtra(EXTRA_URL, i.url)
                .putExtra(EXTRA_SHA, i.sha256).putExtra(EXTRA_SIZE, i.size).putExtra(EXTRA_NOTES, i.notes));
    }

    // ------------------------------------------------------------------ screen
    private void build() {
        FrameLayout root = new FrameLayout(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        root.setBackgroundColor(PAPER);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(dp(26), dp(54), dp(26), dp(24));

        TextView title = tv("Updating 3R Phone", 19, INK, true, Gravity.CENTER);
        col.addView(title);
        String from = Updater.versionName(this);
        TextView ver = tv((from.isEmpty() ? "" : from) + "  \u2192  " + (info.name == null ? "" : info.name), 12, MUTED, false, Gravity.CENTER);
        ver.setTextDirection(View.TEXT_DIRECTION_LTR);
        ver.setPadding(0, dp(6), 0, dp(26));
        col.addView(ver);

        LinearLayout cardBox = new LinearLayout(this);
        cardBox.setGravity(Gravity.CENTER);
        cardBox.setBackground(G.grad(this, 26, new int[]{CARD, CARD}, CARD));
        cardBox.setPadding(dp(14), dp(18), dp(14), dp(18));
        ring = new TickRing(this);
        cardBox.addView(ring, new LinearLayout.LayoutParams(dp(268), dp(268)));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
        bl.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(cardBox, bl);

        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        rows.setBackground(G.grad(this, 20, new int[]{CARD, CARD}, CARD));
        rows.setPadding(dp(18), dp(4), dp(18), dp(4));
        downloadedT = row(rows, "Downloaded", "0 MB", false);
        speedT = row(rows, "Speed", "\u2014", true);
        remainingT = row(rows, "Remaining", "\u2014", false);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, -2);
        rl.topMargin = dp(18);
        col.addView(rows, rl);

        stateT = tv("Starting the download\u2026", 12, MUTED, false, Gravity.CENTER);
        stateT.setPadding(0, dp(12), 0, 0);
        col.addView(stateT);

        LinearLayout act = new LinearLayout(this);
        act.setGravity(Gravity.CENTER);
        act.setBackground(G.grad(this, 26, new int[]{SAGE, SAGE}, SAGE));
        actionT = tv("Cancel", 14, 0xFFFFFFFF, true, Gravity.CENTER);
        actionT.setPadding(dp(38), dp(13), dp(38), dp(13));
        act.addView(actionT);
        act.setOnClickListener(v -> onAction());
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-2, -2);
        al.topMargin = dp(22);
        al.gravity = Gravity.CENTER_HORIZONTAL;
        col.addView(act, al);

        FrameLayout.LayoutParams cl = new FrameLayout.LayoutParams(-1, -2);
        cl.gravity = Gravity.CENTER_VERTICAL;
        root.addView(col, cl);

        TextView credit = tv(CREDIT, 10, 0xFFA6ADA8, false, Gravity.CENTER);
        credit.setTextDirection(View.TEXT_DIRECTION_LTR);
        FrameLayout.LayoutParams crl = new FrameLayout.LayoutParams(-1, -2);
        crl.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        crl.bottomMargin = dp(22);
        root.addView(credit, crl);

        col.setAlpha(0f);
        col.animate().alpha(1f).setDuration(280).start();
        setContentView(root);
    }

    /** One divided row: the name on the left, the value on the right, never wrapping. */
    private TextView row(LinearLayout parent, String label, String value, boolean divider) {
        LinearLayout holder = new LinearLayout(this);
        holder.setOrientation(LinearLayout.VERTICAL);
        if (divider) {
            View line = new View(this);
            line.setBackgroundColor(HAIR);
            holder.addView(line, new LinearLayout.LayoutParams(-1, dp(1)));
        }
        LinearLayout inner = new LinearLayout(this);
        inner.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        inner.setGravity(Gravity.CENTER_VERTICAL);
        inner.setPadding(0, dp(13), 0, dp(13));
        inner.addView(tv(label, 12, MUTED, false, Gravity.START | Gravity.CENTER_VERTICAL),
                new LinearLayout.LayoutParams(0, -2, 1f));
        TextView v = tv(value, 15, INK, true, Gravity.END | Gravity.CENTER_VERTICAL);
        v.setTextDirection(View.TEXT_DIRECTION_LTR);
        inner.addView(v);
        holder.addView(inner, new LinearLayout.LayoutParams(-1, -2));
        parent.addView(holder, new LinearLayout.LayoutParams(-1, -2));
        return v;
    }

    private void onAction() {
        if (finished) {
            try { Updater.install(this, new java.io.File(getCacheDir(), "update.apk")); }
            catch (Exception e) { stateT.setText("Could not start the install"); }
            return;
        }
        if (task != null) { task.cancel(); task = null; }
        finish();
    }

    // ------------------------------------------------------------------ download
    private void start() {
        task = Updater.download(this, info, (got, total, speed, eta, resumed) -> {
            if (isFinishing()) return;
            int pct = total > 0 ? (int) Math.min(100, got * 100 / total) : -1;
            ring.to(pct);
            percentT.setText(pct >= 0 ? pct + "%" : bytes(got));
            stateT.setText(resumed ? "Continuing the download\u2026" : "Downloading\u2026");
            downloadedT.setText(total > 0 ? bytes(got) + " / " + bytes(total) : bytes(got));
            speedT.setText(speed > 0 ? bytes(speed) + "/s" : "\u2014");
            remainingT.setText(eta > 0 ? secs(eta) : (eta == 0 ? "Finishing\u2026" : "\u2014"));
        }, (file, err, cancelled) -> {
            if (isFinishing()) return;
            if (cancelled) { finish(); return; }
            if (err != null) {
                stateT.setText(err);
                ring.fail();
                actionT.setText("Retry");
                task = null;
                finished = false;
                return;
            }
            finished = true;
            ring.done();
            percentT.setText("100%");
            stateT.setText("Ready to install");
            speedT.setText("\u2014");
            remainingT.setText("0s");
            actionT.setText("Install");
        });
    }

    private static String bytes(long b) {
        if (b < 1024) return b + " B";
        if (b < 1024 * 1024) return String.format(java.util.Locale.US, "%.0f KB", b / 1024.0);
        return String.format(java.util.Locale.US, "%.1f MB", b / (1024.0 * 1024.0));
    }

    private static String secs(long ms) {
        long s = Math.max(1, Math.round(ms / 1000.0));
        return s < 60 ? s + "s" : (s / 60) + "m " + (s % 60) + "s";
    }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView tv(String s, float size, int color, boolean bold, int gravity) {
        TextView t = G.tv(this, s, size, color);
        if (bold) t.setTypeface(com.r3.common.Loc.bold());
        t.setGravity(gravity);
        t.setSingleLine(true);
        return t;
    }

    /** The fine tick ring: 72 marks, the completed ones in the accent, the rest a light grey. */
    final class TickRing extends FrameLayout {
        private final Paint done = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint idle = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint hair = new Paint(Paint.ANTI_ALIAS_FLAG);
        private float shown = 0f, target = 0f;
        private ValueAnimator anim;
        private boolean failed, complete;

        TickRing(Activity a) {
            super(a);
            setWillNotDraw(false);
            for (Paint p : new Paint[]{done, idle}) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(2f));
                p.setStrokeCap(Paint.Cap.ROUND);
            }
            done.setColor(SAGE);
            idle.setColor(0xFFDDE1DE);
            hair.setStyle(Paint.Style.STROKE);
            hair.setStrokeWidth(dp(1f));
            hair.setColor(0xFFE4E7E5);
            percentT = tv("0%", 44, INK, true, Gravity.CENTER);
            percentT.setLetterSpacing(-0.02f);
            addView(percentT, new FrameLayout.LayoutParams(-1, -1));
        }

        void to(int percent) {
            if (percent < 0) return;
            target = Math.max(0, Math.min(100, percent)) / 100f;
            if (anim != null) anim.cancel();
            anim = ValueAnimator.ofFloat(shown, target);
            anim.setDuration(300);
            anim.setInterpolator(new DecelerateInterpolator());
            anim.addUpdateListener(x -> { shown = (float) x.getAnimatedValue(); invalidate(); });
            anim.start();
        }

        void done() { complete = true; failed = false; done.setColor(0xFF30A46C); to(100); }

        void fail() { failed = true; done.setColor(0xFFE5484D); invalidate(); }

        @Override protected void onDraw(Canvas c) {
            float cx = getWidth() / 2f, cy = getHeight() / 2f;
            float r = Math.min(getWidth(), getHeight()) / 2f - dp(18);
            c.drawCircle(cx, cy, r, hair);
            int n = 72;
            for (int i = 0; i < n; i++) {
                double a = Math.toRadians(-90 + i * 360.0 / n);
                float in = r - dp(11), out = r - dp(3);
                boolean on = (float) i / (n - 1) <= shown;
                c.drawLine(cx + (float) Math.cos(a) * in, cy + (float) Math.sin(a) * in,
                        cx + (float) Math.cos(a) * out, cy + (float) Math.sin(a) * out, on ? done : idle);
            }
        }
    }
}
