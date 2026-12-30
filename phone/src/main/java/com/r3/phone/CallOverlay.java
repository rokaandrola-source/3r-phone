package com.r3.phone;

import com.r3.common.Loc;

import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.telecom.Call;
import android.telecom.CallAudioState;
import android.telecom.VideoProfile;
import android.view.DisplayCutout;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.WindowManager;
import android.view.animation.LinearInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.r3.common.G;

import java.util.List;
import java.util.Locale;

/** Floating call UI over other apps: incoming pop-up, draggable thumb buttons, and the Dynamic-Island-style call capsule. */
final class CallOverlay {
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static View popup, thumb, capsule;
    private static android.hardware.SensorManager sensors;
    private static android.hardware.SensorEventListener tiltListener;
    private static ValueAnimator slide;
    /** The side the buttons were last on: 1 right, 2 left, 0 not known yet. */
    private static int thumbSide;
    private static TextView capsuleTime;
    private static ImageView capsuleMic;
    private static final Runnable TICK = new Runnable() {
        @Override public void run() {
            Call c = GlassInCallService.current != null ? GlassInCallService.current : GlassInCallService.pickPrimary();
            if (capsule != null && capsuleTime != null && c != null) {
                String t;
                int color;
                if (c.getState() == Call.STATE_ACTIVE) {
                    long s = Math.max(0, (System.currentTimeMillis() - c.getDetails().getConnectTimeMillis()) / 1000);
                    t = String.format(Locale.US, com.r3.common.Loc.t("%d:%02d"), s / 60, s % 60);
                    color = 0xFF30D158;
                } else if (c.getState() == Call.STATE_HOLDING) { t = com.r3.common.Loc.t("Hold"); color = 0xFFFFB300; }
                else if (c.getState() == Call.STATE_RINGING) { t = com.r3.common.Loc.t("Incoming call"); color = 0xFF30D158; }
                else { t = com.r3.common.Loc.t("Calling"); color = 0xFF30D158; }
                int n = GlassInCallService.live().size();
                if (n > 1) t = n + "x " + t;                 // more than one call alive behind the bubble
                capsuleTime.setText(t);
                capsuleTime.setTextColor(color);
                GlassInCallService svc = GlassInCallService.inst;
                CallAudioState as = svc == null ? null : svc.getCallAudioState();
                if (as != null && as.isMuted()) capsuleTime.setText(capsuleTime.getText() + " \ud83d\udd07");
                H.postDelayed(this, 1000);
            }
        }
    };

    /**
     * Which side the floating buttons belong on, from how the phone is held.
     *
     * Gravity along the screen's x axis is positive when the right side of the phone points down,
     * which is how a phone sits in a right hand. A reading has to stay past {@link #ON} for
     * {@link #HOLD_MS} before the buttons move, and the phone has to come back near flat
     * ({@link #RELEASE}) before they may move again: that band is what keeps a steady hand from
     * flipping them back and forth. A phone lying flat gives no side, and the last one is kept.
     */
    static final class Tilt {
        static final float ON = 1.4f;        // about 8 degrees of lean
        static final float RELEASE = 0.7f;   // about 4 degrees: the hand is calm again
        static final long HOLD_MS = 320;

        private int side;
        private long since = -1;      // when this lean started; -1 means no lean is being timed
        private boolean locked;

        Tilt(int start) { side = start == 2 ? 2 : 1; }

        int side() { return side; }

        /** One gravity reading in; the new side when the buttons should move, otherwise 0. */
        int feed(float x, long now) {
            float ax = Math.abs(x);
            if (ax < RELEASE) locked = false;
            if (ax < ON) { since = -1; return 0; }
            int target = x > 0 ? 1 : 2;
            if (target == side) { since = -1; return 0; }
            if (locked) return 0;
            if (since < 0) { since = now; return 0; }
            if (now - since < HOLD_MS) return 0;
            since = -1;
            locked = true;
            side = target;
            return target;
        }
    }

    private CallOverlay() {}

    static boolean canDraw(Context c) { return Settings.canDrawOverlays(c); }

    private static WindowManager wm(Context c) { return (WindowManager) c.getSystemService(Context.WINDOW_SERVICE); }

    private static WindowManager.LayoutParams lp(int w, int h, int gravity, int x, int y, boolean noLimits) {
        int flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL;
        if (noLimits) flags |= WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, h, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, flags, PixelFormat.TRANSLUCENT);
        p.gravity = gravity;
        p.x = x;
        p.y = y;
        if (Build.VERSION.SDK_INT >= 30) p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
        else if (Build.VERSION.SDK_INT >= 28) p.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        return p;
    }

    private static void remove(Context c, View v) {
        if (v == thumb) stopTilt();
        if (v == null) return;
        try { wm(c).removeView(v); } catch (Exception ignored) {}
    }

    private static void openCallScreen(Context c) { GlassInCallService.returnToCall(c); }

    // ---------------- incoming pop-up ----------------
    static void showIncoming(Context ctx, Call call) {
        final Context c = ctx.getApplicationContext();
        hideIncoming(c);
        String num = GlassInCallService.numberOf(call);
        // A number on the private list rings as Private Number: no name, no photo, no relationship,
        // and no number under it. The pop-up is the first thing anyone sees, so it hides the most.
        final boolean priv = Private.anonymous(c, num);
        ContactsCache.C ct = priv ? null : ContactsCache.find(num);
        String name = priv ? com.r3.common.Loc.t("Private Number") : (ct != null ? ct.name : G.name(c, num));
        Relations.R rel = priv ? null : Relations.of(c, ct == null ? -1 : ct.id, num);
        final String avatarNum = priv ? "" : num;

        FrameLayout wrap = new FrameLayout(c);
        wrap.setPadding(G.dp(c, 10), 0, G.dp(c, 10), 0);
        LinearLayout card = incomingCard(c, name, num, ct, rel, avatarNum,
                () -> { try { call.reject(false, null); } catch (Exception ignored) {} },
                () -> {
                    try { call.answer(VideoProfile.STATE_AUDIO_ONLY); } catch (Exception ignored) {}
                    hideIncoming(c);
                },
                SimInfo.describe(c, call));
        wrap.addView(card, new FrameLayout.LayoutParams(-1, -2));

        final float[] sy = new float[1];
        card.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { sy[0] = e.getRawY(); return true; }
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                if (sy[0] - e.getRawY() > G.dp(c, 40)) {                          // swipe up: hide, keep ringing
                    hidePopupOnly(c);
                    GlassInCallService.ringingNotification();                     // the call must stay reachable in the shade
                }
                else { openCallScreen(c); hideIncoming(c); }
                return true;
            }
            return true;
        });
        try {
            wm(c).addView(wrap, lp(-1, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL, 0, G.dp(c, 34), false));
            popup = wrap;
        } catch (Exception ignored) {}
    }

    private static void hidePopupOnly(Context c) { remove(c, popup); popup = null; }

    /** Render-only: the see-through card this pop-up used to be, so the before state can be shown. */
    static boolean SOLID_BANNER = true;

    /**
     * The incoming look as it is now, and as it was before it was put right. Render-only: it lets the
     * before and the after be drawn from one build. On by default, which is what ships.
     */
    static boolean FIXED_LOOK = true;

    /** A word on the incoming card, which is dark in every look: it keeps the colour it was given. */
    private static TextView word(Context c, String s, float sp, int color) {
        TextView t = G.tv(c, s, sp, color);
        if (FIXED_LOOK) t.setTextColor(color);   // the theme's ink flip would write it dark on dark
        return t;
    }

    /** The same, for a button: the icon keeps its colour instead of being flipped for a light page. */
    private static FrameLayout button(Context c, int res, int box, int icon, android.graphics.drawable.Drawable bg) {
        FrameLayout f = T.badge(c, res, box, icon, bg, 0xFFFFFFFF);
        if (FIXED_LOOK) ((android.widget.ImageView) f.getChildAt(0)).setColorFilter(0xFFFFFFFF);
        return f;
    }

    /** The green the answer circle wears: the launcher icon's own green. */
    private static int answerGreen(Context c) {
        return FIXED_LOOK ? com.r3.common.G.LAUNCHER_GREEN : G.callGreen(c);
    }

    /**
     * The incoming-call card itself, built apart from the window so it can be shown and checked on
     * its own. It is filled solid on purpose: the page behind it is someone else's app, and its
     * words must never read through the name and the line under it.
     */
    static LinearLayout incomingCard(Context c, String name, String num, ContactsCache.C ct,
                                     Relations.R rel, String avatarNum,
                                     Runnable onReject, Runnable onAnswer, String simTxt) {
        LinearLayout card = new LinearLayout(c);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(G.dp(c, 12), G.dp(c, 10), G.dp(c, 12), G.dp(c, 10));
        card.setBackground(SOLID_BANNER
                ? G.grad(c, 30, new int[]{0xFF243263, 0xFF161F42},
                        rel == null ? 0xFFFFFFFF : (0xFF000000 | (rel.color & 0x00FFFFFF)))
                : G.grad(c, 30, new int[]{0xF0243263, 0xF0161F42}, rel == null ? 0x55FFFFFF : rel.color));
        card.setElevation(G.dp(c, 8));
        AvatarView av = new AvatarView(c, 52);
        av.bind(name, ct == null ? null : ct.photo, avatarNum);
        av.setRelation(rel);
        card.addView(av);
        LinearLayout mid = new LinearLayout(c);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(G.dp(c, 12), 0, G.dp(c, 8), 0);
        TextView n = word(c, name.isEmpty() ? (num.isEmpty() ? com.r3.common.Loc.t("Unknown") : num) : name, 17, 0xFFFFFFFF);
        n.setTypeface(com.r3.common.Loc.bold());
        n.setSingleLine(true);
        n.setEllipsize(android.text.TextUtils.TruncateAt.END);
        mid.addView(n);
        mid.addView(word(c, (rel == null ? com.r3.common.Loc.t("Incoming call") : com.r3.common.Loc.t("Incoming call  \u2022  ") + rel.en)
                + (simTxt == null || simTxt.isEmpty() ? "" : com.r3.common.Loc.t("  \u2022  ") + simTxt), 13, 0xCCFFFFFF));
        card.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
        View dec = button(c, R.drawable.ic_call_end, 46, 22, G.circle(0xFFFF3B30));
        if (onReject != null) dec.setOnClickListener(v -> onReject.run());
        card.addView(dec);
        View ans = T.onAccent(button(c, R.drawable.ic_call, 46, 22, G.circle(answerGreen(c))));
        ((LinearLayout.LayoutParams) ans.getLayoutParams()).leftMargin = G.dp(c, 12);
        if (onAnswer != null) ans.setOnClickListener(v -> onAnswer.run());
        card.addView(ans);
        return card;
    }

    static void hideIncoming(Context ctx) {
        Context c = ctx.getApplicationContext();
        hidePopupOnly(c);
        remove(c, thumb);
        thumb = null;
    }

    // ---------------- thumb-reach answer / decline (long-press to drag anywhere) ----------------
    static class DragGroup extends LinearLayout {
        interface L { void move(float rawX, float rawY); void drop(float rawX, float rawY); }

        private final L l;
        private final Handler h = new Handler(Looper.getMainLooper());
        private final int slop;
        private boolean pending, dragging;
        private float dx, dy;
        private final Runnable longPress = new Runnable() {
            @Override public void run() {
                if (!pending) return;
                pending = false;
                dragging = true;
                performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                animate().scaleX(1.12f).scaleY(1.12f).setDuration(120).start();
            }
        };

        DragGroup(Context c, L l) {
            super(c);
            this.l = l;
            slop = ViewConfiguration.get(c).getScaledTouchSlop();
        }

        @Override public boolean onInterceptTouchEvent(MotionEvent e) {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dx = e.getRawX();
                    dy = e.getRawY();
                    pending = true;
                    dragging = false;
                    h.postDelayed(longPress, 350);
                    break;
                case MotionEvent.ACTION_MOVE:
                    if (pending && (Math.abs(e.getRawX() - dx) > slop || Math.abs(e.getRawY() - dy) > slop)) {
                        pending = false;
                        h.removeCallbacks(longPress);
                    }
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    pending = false;
                    h.removeCallbacks(longPress);
                    break;
            }
            return dragging;
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (!dragging) return true;
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_MOVE:
                    l.move(e.getRawX(), e.getRawY());
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    dragging = false;
                    animate().scaleX(1f).scaleY(1f).setDuration(140).start();
                    l.drop(e.getRawX(), e.getRawY());
                    break;
            }
            return true;
        }
    }

    static void showThumb(Context ctx, Call call) {
        final Context c = ctx.getApplicationContext();
        int side = T.sp(c).getInt("thumb", 0);              // 0 off, 1 right, 2 left
        if (side == 0) return;
        // The side it was left on wins over the setting: a phone on a table gives no tilt at all.
        int last = T.sp(c).getInt("thumbSide", side);
        side = last == 2 ? 2 : 1;
        remove(c, thumb);
        final int sw = c.getResources().getDisplayMetrics().widthPixels, sh = c.getResources().getDisplayMetrics().heightPixels;

        final WindowManager.LayoutParams[] pp = new WindowManager.LayoutParams[1];
        final DragGroup[] holder = new DragGroup[1];
        DragGroup col = new DragGroup(c, new DragGroup.L() {
            @Override public void move(float rx, float ry) {
                pp[0].x = (int) (rx - holder[0].getWidth() / 2f);
                pp[0].y = (int) (ry - holder[0].getHeight() / 2f);
                try { wm(c).updateViewLayout(holder[0], pp[0]); } catch (Exception ignored) {}
            }

            @Override public void drop(float rx, float ry) {
                boolean left = rx < sw / 2f;
                int margin = G.dp(c, 6);
                pp[0].x = left ? margin : sw - holder[0].getWidth() - margin;
                pp[0].y = Math.max(G.dp(c, 60), Math.min(sh - holder[0].getHeight() - G.dp(c, 60), pp[0].y));
                T.sp(c).edit().putInt("thumb", left ? 2 : 1).putInt("thumbSide", left ? 2 : 1)
                        .putInt("thumbY", pp[0].y).apply();
                thumbSide = left ? 2 : 1;
                try { wm(c).updateViewLayout(holder[0], pp[0]); } catch (Exception ignored) {}
            }
        });
        holder[0] = col;
        fillThumb(c, col,
                () -> {
                    try { call.answer(VideoProfile.STATE_AUDIO_ONLY); } catch (Exception ignored) {}
                    hideIncoming(c);
                },
                () -> { try { call.reject(false, null); } catch (Exception ignored) {} });

        col.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);
        int w = col.getMeasuredWidth();
        int x = side == 2 ? G.dp(c, 6) : sw - w - G.dp(c, 6);
        int y = T.sp(c).getInt("thumbY", (int) (sh * 0.52f));
        WindowManager.LayoutParams p = lp(-2, -2, Gravity.TOP | Gravity.START, x, y, false);
        pp[0] = p;
        try { wm(c).addView(col, p); thumb = col; } catch (Exception ignored) {}
        thumbSide = side;
        watchTilt(c, col, p, side);
    }

    /** The floating answer and decline buttons, built apart from the window so a render can draw them. */
    static LinearLayout thumbColumn(Context c, Runnable onAnswer, Runnable onReject) {
        LinearLayout col = new LinearLayout(c);
        fillThumb(c, col, onAnswer, onReject);
        return col;
    }

    /** Fills a column with the answer and decline buttons, wherever that column is going to sit. */
    static void fillThumb(Context c, LinearLayout col, Runnable onAnswer, Runnable onReject) {
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = G.dp(c, FIXED_LOOK ? 6 : 8);
        col.setPadding(pad, pad, pad, pad);
        col.setBackground(FIXED_LOOK ? T.card(c, 34) : G.grad(c, 40, new int[]{0xCC243263, 0xCC161F42}, 0x55FFFFFF));
        col.setElevation(G.dp(c, FIXED_LOOK ? 4 : 0));
        View ans = T.onAccent(button(c, R.drawable.ic_call, FIXED_LOOK ? 56 : 62, FIXED_LOOK ? 26 : 30,
                G.circle(answerGreen(c))));
        if (onAnswer != null) ans.setOnClickListener(v -> onAnswer.run());
        col.addView(ans);
        View dec = button(c, R.drawable.ic_call_end, FIXED_LOOK ? 44 : 46, FIXED_LOOK ? 21 : 22,
                G.circle(0xFFFF3B30));
        ((LinearLayout.LayoutParams) dec.getLayoutParams()).topMargin = G.dp(c, FIXED_LOOK ? 8 : 12);
        if (onReject != null) dec.setOnClickListener(v -> onReject.run());
        col.addView(dec);
    }

    /** Follows the lean of the phone while the buttons are on screen, and moves them with it. */
    private static void watchTilt(final Context c, final View col, final WindowManager.LayoutParams p, int start) {
        stopTilt();
        sensors = (android.hardware.SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        if (sensors == null) return;
        android.hardware.Sensor g = sensors.getDefaultSensor(android.hardware.Sensor.TYPE_GRAVITY);
        if (g == null) g = sensors.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER);
        if (g == null) return;
        final Tilt machine = new Tilt(start);
        tiltListener = new android.hardware.SensorEventListener() {
            @Override public void onSensorChanged(android.hardware.SensorEvent e) {
                if (e.values.length == 0) return;
                int want = machine.feed(e.values[0], System.currentTimeMillis());
                if (want != 0) slideTo(c, col, p, want);
            }
            @Override public void onAccuracyChanged(android.hardware.Sensor s, int accuracy) {}
        };
        sensors.registerListener(tiltListener, g, android.hardware.SensorManager.SENSOR_DELAY_UI);
    }

    private static void stopTilt() {
        if (sensors != null && tiltListener != null) {
            try { sensors.unregisterListener(tiltListener); } catch (Exception ignored) {}
        }
        tiltListener = null;
    }

    /** Slides the buttons to the other side in one short move; the touch targets go with the window. */
    private static void slideTo(final Context c, final View col, final WindowManager.LayoutParams p, int side) {
        int sw = c.getResources().getDisplayMetrics().widthPixels;
        int margin = G.dp(c, 6);
        int width = col.getWidth() > 0 ? col.getWidth() : col.getMeasuredWidth();
        int to = side == 2 ? margin : sw - width - margin;
        thumbSide = side;
        T.sp(c).edit().putInt("thumbSide", side).apply();
        if (slide != null) slide.cancel();
        slide = ValueAnimator.ofInt(p.x, to);
        slide.setDuration(180);
        slide.setInterpolator(new android.view.animation.DecelerateInterpolator());
        slide.addUpdateListener(a -> {
            p.x = (int) a.getAnimatedValue();
            try { wm(c).updateViewLayout(col, p); } catch (Exception ignored) {}
        });
        slide.start();
    }

    // ---------------- floating call bubble (drag it anywhere, tap to return) ----------------
    /**
     * Whether the floating bubble belongs on screen right now. A call that is still ringing counts:
     * when its screen is gone and its pop-up is not showing, the bubble is the only thing telling the
     * user a call is waiting, and tapping it opens the answer screen.
     */
    static boolean capsuleWanted(boolean alive, boolean ringing, boolean popupShowing,
                                 boolean canDraw, boolean capsuleOn, boolean callScreenVisible) {
        if (!canDraw || !capsuleOn || callScreenVisible) return false;
        return alive || (ringing && !popupShowing);
    }

    static void sync(Context ctx) {
        final Context c = ctx.getApplicationContext();
        boolean alive = false, ringing = false;
        for (Call x : GlassInCallService.live()) {
            if (x.getState() != Call.STATE_RINGING) alive = true; else ringing = true;
        }
        boolean want = capsuleWanted(alive, ringing, popup != null, canDraw(c),
                T.sp(c).getBoolean("capsule", true), InCallActivity.visible);
        if (!want) { hideCapsule(c); return; }
        if (capsule != null) return;

        final int sw = c.getResources().getDisplayMetrics().widthPixels, sh = c.getResources().getDisplayMetrics().heightPixels;
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout dot = T.badge(c, R.drawable.ic_call, 50, 24, G.grad(c, 25, new int[]{0xFF4CE07A, 0xFF1F9E47}, 0x88FFFFFF), 0xFFFFFFFF);
        dot.setElevation(G.dp(c, 6));
        col.addView(dot);
        capsuleMic = T.icon(c, R.drawable.ic_mic_off, 12, 0xFFFF453A);
        capsuleMic.setVisibility(View.GONE);
        capsuleTime = G.tv(c, "0:00", 11, 0xFFFFFFFF);
        capsuleTime.setTypeface(com.r3.common.Loc.bold());
        capsuleTime.setGravity(Gravity.CENTER);
        capsuleTime.setPadding(G.dp(c, 7), G.dp(c, 2), G.dp(c, 7), G.dp(c, 2));
        capsuleTime.setBackground(G.round(c, 9, 0xCC000000));
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, -2);
        tl.topMargin = G.dp(c, 3);
        col.addView(capsuleTime, tl);
        col.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);

        final WindowManager.LayoutParams p = lp(-2, -2, Gravity.TOP | Gravity.START,
                T.sp(c).getInt("bubX", sw - col.getMeasuredWidth() - G.dp(c, 6)),
                T.sp(c).getInt("bubY", (int) (sh * 0.28f)), false);
        final int slop = ViewConfiguration.get(c).getScaledTouchSlop();
        final float[] st = new float[5];
        col.setOnTouchListener((v, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    st[0] = e.getRawX(); st[1] = e.getRawY(); st[2] = p.x; st[3] = p.y; st[4] = 0;
                    v.animate().scaleX(0.9f).scaleY(0.9f).setDuration(80).start();
                    return true;
                case MotionEvent.ACTION_MOVE: {
                    float dx = e.getRawX() - st[0], dy = e.getRawY() - st[1];
                    if (Math.abs(dx) > slop || Math.abs(dy) > slop) st[4] = 1;
                    if (st[4] == 1) {
                        p.x = (int) Math.max(0, Math.min(sw - v.getWidth(), st[2] + dx));
                        p.y = (int) Math.max(0, Math.min(sh - v.getHeight(), st[3] + dy));
                        try { wm(c).updateViewLayout(v, p); } catch (Exception ignored) {}
                    }
                    return true;
                }
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                    if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                        if (st[4] == 0) {
                            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
                            openCallScreen(c);
                        } else {
                            int mid = p.x + v.getWidth() / 2;
                            p.x = mid < sw / 2 ? G.dp(c, 6) : sw - v.getWidth() - G.dp(c, 6);
                            T.sp(c).edit().putInt("bubX", p.x).putInt("bubY", p.y).apply();
                            try { wm(c).updateViewLayout(v, p); } catch (Exception ignored) {}
                        }
                    }
                    return true;
            }
            return true;
        });
        try {
            col.setScaleX(0.3f);
            col.setScaleY(0.3f);
            col.setAlpha(0f);
            wm(c).addView(col, p);
            capsule = col;
            col.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(280).setInterpolator(new OvershootInterpolator(1.2f)).start();
            H.removeCallbacks(TICK);
            H.post(TICK);
        } catch (Exception ignored) {}
    }

    static void hideCapsule(Context ctx) {
        final Context c = ctx.getApplicationContext();
        H.removeCallbacks(TICK);
        final View v = capsule;
        capsule = null;
        if (v == null) return;
        v.animate().scaleX(0.3f).scaleY(0.3f).alpha(0f).setDuration(200).withEndAction(() -> remove(c, v)).start();
    }

    static void hideAll(Context c) { hideIncoming(c); hideCapsule(c); }
}
