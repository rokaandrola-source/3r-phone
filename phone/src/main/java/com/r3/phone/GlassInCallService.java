package com.r3.phone;

import com.r3.common.Loc;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.telecom.Call;
import android.telecom.CallAudioState;
import android.telecom.InCallService;

import com.r3.common.G;

public class GlassInCallService extends InCallService {

    public static Call current;
    public static final java.util.List<Call> calls = new java.util.ArrayList<>();
    public static GlassInCallService inst;
    public static Runnable onAudio;
    public static boolean incoming;
    private static final int NID = 77, ONGOING = 78;

    public static String numberOf(Call c) {
        Uri h = c.getDetails().getHandle();
        return h == null ? "" : h.getSchemeSpecificPart();
    }

    @Override
    public void onCallAdded(Call call) {
        inst = this;
        if (!calls.contains(call)) calls.add(call);
        current = call;
        incoming = call.getState() == Call.STATE_RINGING;
        call.registerCallback(new Call.Callback() {
            @Override public void onStateChanged(Call c, int state) {
                if (state != Call.STATE_RINGING) { cancelNotif(); CallOverlay.hideIncoming(GlassInCallService.this); }
                if (state == Call.STATE_ACTIVE) onActive();
                CallOverlay.sync(GlassInCallService.this);
                updateOngoing();
            }
        });
        if (incoming) handleIncoming(call);
        else openCallScreen();
        CallOverlay.sync(this);
        updateOngoing();
    }

    /** Brings the call screen back from anywhere: tries the service first, then the notification's own intent. */
    static void returnToCall(Context ctx) {
        final Context c = ctx.getApplicationContext();
        if (inst != null) inst.openCallScreen();
        else {
            try { c.startActivity(new Intent(c, InCallActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)); }
            catch (Exception ignored) {}
        }
        new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> {
            if (!InCallActivity.visible) {
                try {
                    PendingIntent.getActivity(c, 5, new Intent(c, InCallActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                            PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT).send();
                } catch (Exception ignored) {}
            }
        }, 350);
    }

    /** The ongoing-call notification in the shade: End / Speaker / Open, with a running timer. */
    void updateOngoing() {
        Call c = current;
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (c == null || c.getState() == Call.STATE_RINGING || c.getState() == Call.STATE_DISCONNECTED) {
            try { nm.cancel(ONGOING); } catch (Exception ignored) {}
            return;
        }
        try {
            NotificationChannel ch = new NotificationChannel("ongoing", com.r3.common.Loc.t("Ongoing call"), NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
            String num = numberOf(c);
            ContactsCache.C ct = ContactsCache.find(num);
            String name = ct != null ? ct.name : G.name(this, num);
            CallAudioState as = getCallAudioState();
            boolean spk = as != null && as.getRoute() == CallAudioState.ROUTE_SPEAKER;
            PendingIntent open = PendingIntent.getActivity(this, 3,
                    new Intent(this, InCallActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification.Builder b = new Notification.Builder(this, "ongoing")
                    .setSmallIcon(android.R.drawable.sym_action_call)
                    .setColor(0xFF30D158)
                    .setContentTitle(name.isEmpty() ? (num.isEmpty() ? com.r3.common.Loc.t("Unknown") : num) : name)
                    .setCategory(Notification.CATEGORY_CALL)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setContentIntent(open)
                    .addAction(action(com.r3.common.Loc.t("End call"), com.r3.common.Loc.t("com.r3.phone.END"), 11, android.R.drawable.ic_menu_close_clear_cancel))
                    .addAction(action(spk ? com.r3.common.Loc.t("Earpiece") : com.r3.common.Loc.t("Speaker"), com.r3.common.Loc.t("com.r3.phone.SPEAKER"), 12, android.R.drawable.ic_lock_silent_mode_off))
                    .addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.ic_menu_view), com.r3.common.Loc.t("Open"), open).build());
            if (c.getState() == Call.STATE_ACTIVE && c.getDetails().getConnectTimeMillis() > 0) {
                b.setContentText(com.r3.common.Loc.t("Ongoing call  \u2022  tap to return"))
                        .setShowWhen(true).setUsesChronometer(true).setWhen(c.getDetails().getConnectTimeMillis());
            } else b.setContentText(c.getState() == Call.STATE_HOLDING ? com.r3.common.Loc.t("On hold  \u2022  tap to return") : com.r3.common.Loc.t("Calling\u2026  \u2022  tap to return"));
            nm.notify(ONGOING, b.build());
        } catch (Exception ignored) {}
    }

    private Notification.Action action(String title, String act, int req, int icon) {
        PendingIntent pi = PendingIntent.getBroadcast(this, req, new Intent(this, CallActionReceiver.class).setAction(act),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, icon), title, pi).build();
    }

    void openCallScreen() {
        try {
            startActivity(new Intent(this, InCallActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT));
        } catch (Exception ignored) {}
    }

    /** Pop-up when you are using the phone, full screen when it is locked / off. */
    private void handleIncoming(Call call) {
        android.os.PowerManager pm = getSystemService(android.os.PowerManager.class);
        android.app.KeyguardManager km = getSystemService(android.app.KeyguardManager.class);
        boolean inUse = pm.isInteractive() && !km.isKeyguardLocked();
        boolean draw = CallOverlay.canDraw(this);
        int style = T.sp(this).getInt("inStyle", 0);        // 0 auto, 1 pop-up, 2 full screen
        boolean popup = draw && inUse && (style == 0 || style == 1);
        if (popup) {
            CallOverlay.showIncoming(this, call);
        } else {
            notifyIncoming(call);                                  // heads-up when in use, full-screen when locked
            if (style == 2 || !inUse) openCallScreen();
        }
        if (draw && inUse) CallOverlay.showThumb(this, call);
    }

    @Override
    public void onCallRemoved(Call call) {
        calls.remove(call);
        if (current == call) current = null;
        cancelNotif();
        CallOverlay.hideIncoming(this);
        CallOverlay.sync(this);
        updateOngoing();
    }

    @Override
    public void onCallAudioStateChanged(CallAudioState s) {
        if (onAudio != null) onAudio.run();
        updateOngoing();
    }

    @Override public void onDestroy() { inst = null; CallOverlay.hideAll(this); super.onDestroy(); }

    private void onActive() {
        if (T.sp(this).getBoolean("vibConnect", true)) {
            try {
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                v.vibrate(VibrationEffect.createOneShot(70, VibrationEffect.DEFAULT_AMPLITUDE));
            } catch (Exception ignored) {}
        }
    }

    private void notifyIncoming(Call call) {
        try {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("calls", com.r3.common.Loc.t("Calls"), NotificationManager.IMPORTANCE_HIGH));
            PendingIntent pi = PendingIntent.getActivity(this, 0,
                    new Intent(this, InCallActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            String num = numberOf(call);
            String name = G.name(this, num);
            PendingIntent ans = PendingIntent.getBroadcast(this, 1,
                    new Intent(this, CallActionReceiver.class).setAction(com.r3.common.Loc.t("com.r3.phone.ANSWER")),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            PendingIntent dec = PendingIntent.getBroadcast(this, 2,
                    new Intent(this, CallActionReceiver.class).setAction(com.r3.common.Loc.t("com.r3.phone.DECLINE")),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n = new Notification.Builder(this, "calls")
                    .setSmallIcon(android.R.drawable.sym_action_call)
                    .setContentTitle(name.isEmpty() ? num : name)
                    .setContentText(com.r3.common.Loc.t("Incoming call"))
                    .setCategory(Notification.CATEGORY_CALL)
                    .setOngoing(true)
                    .setFullScreenIntent(pi, true)
                    .setContentIntent(pi)
                    .addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel), com.r3.common.Loc.t("Decline"), dec).build())
                    .addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.sym_action_call), com.r3.common.Loc.t("Answer"), ans).build())
                    .build();
            nm.notify(NID, n);
        } catch (Exception ignored) {}
    }

    private void cancelNotif() {
        try { getSystemService(NotificationManager.class).cancel(NID); } catch (Exception ignored) {}
    }
}
