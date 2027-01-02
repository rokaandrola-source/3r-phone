package com.r3.phone;

import com.r3.common.Loc;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.telecom.Call;
import android.telecom.CallAudioState;
import android.telecom.InCallService;
import android.telecom.TelecomManager;

import com.r3.common.G;

import java.util.ArrayList;
import java.util.List;

/**
 * The bridge to Telecom. It owns the list of live calls, decides which one is in front, keeps the
 * ongoing notification alive for as long as any call is alive, and keeps the screen-off sensor
 * working whether or not the call screen is open.
 */
public class GlassInCallService extends InCallService {

    /** The call the call screen is showing right now. */
    public static Call current;
    /** Every call Telecom has handed us, in the order it arrived. */
    public static final List<Call> calls = new ArrayList<>();
    public static GlassInCallService inst;
    public static Runnable onAudio;
    /** The call screen registers here so it can follow the list: a call arriving, ending, or going on hold. */
    static Runnable uiRefresh;
    public static boolean incoming;
    private static final int NID = MissedCalls.NID, ONGOING = 78;

    private final Handler h = new Handler(Looper.getMainLooper());
    private final List<Call> everActive = new ArrayList<>();
    // Notification actions. These are strings an intent is matched on, not words to translate.
    static final String ACTION_ANSWER = "com.r3.phone.ANSWER";
    static final String ACTION_DECLINE = "com.r3.phone.DECLINE";
    static final String ACTION_END = "com.r3.phone.END";
    static final String ACTION_SPEAKER = "com.r3.phone.SPEAKER";
    static final String ACTION_CALLBACK = "com.r3.phone.CALLBACK";

    /** Calls that came in ringing, and the number each call is on (the details can be gone by the time it ends). */
    private final List<Call> incomingCalls = new ArrayList<>();
    private final java.util.Map<Call, String> numOf = new java.util.HashMap<>();
    private boolean watching = false;

    private final Call.Callback cb = new Call.Callback() {
        @Override public void onStateChanged(Call c, int state) {
            if (state == Call.STATE_ACTIVE) {
                if (!everActive.contains(c)) everActive.add(c);
                onActive();
                current = c;                          // whichever call just became live is the one in front
                // the other side answered: the automatic redial did its job
                if (AutoRedial.running(GlassInCallService.this) && AutoRedial.number(GlassInCallService.this).equals(numberOf(c)))
                    AutoRedial.stop(GlassInCallService.this);
            }
            if (!anyRinging()) {
                cancelNotif();
                CallOverlay.hideIncoming(GlassInCallService.this);
                Silence.restore(GlassInCallService.this);     // a lifted Do Not Disturb goes back the moment the ringing stops
                RingFocus.drop(GlassInCallService.this);      // the ring is over: whatever was playing may carry on
            }
            refreshAll();
        }
    };

    /** Every call that is still alive (not disconnected). */
    public static List<Call> live() {
        List<Call> out = new ArrayList<>();
        synchronized (calls) {
            for (Call c : calls) if (c != null && c.getState() != Call.STATE_DISCONNECTED) out.add(c);
        }
        return out;
    }

    /** The call to show: a connected one first, then a dialling one, then one left on hold. */
    static Call pickPrimary() {
        List<Call> l = live();
        for (Call c : l) if (c.getState() == Call.STATE_ACTIVE) return c;
        // A ringing call is the one that needs a screen with answer and decline, so it comes before a held call.
        for (Call c : l) if (c.getState() == Call.STATE_RINGING) return c;
        for (Call c : l) {
            int s = c.getState();
            if (s == Call.STATE_DIALING || s == Call.STATE_CONNECTING || s == Call.STATE_SELECT_PHONE_ACCOUNT) return c;
        }
        for (Call c : l) if (c.getState() == Call.STATE_HOLDING) return c;
        return l.isEmpty() ? null : l.get(0);
    }

    private static boolean anyRinging() {
        for (Call c : live()) if (c.getState() == Call.STATE_RINGING) return true;
        return false;
    }

    /** One place that every call surface follows: the list, the notification, the bubble, the sensor. */
    private void refreshAll() {
        if (current == null || current.getState() == Call.STATE_DISCONNECTED) current = pickPrimary();
        updateOngoing();
        CallOverlay.sync(this);
        Proximity.update(this, InCallActivity.keypadShowing());
        if (uiRefresh != null) {
            try { uiRefresh.run(); } catch (Exception ignored) {}
        }
    }

    /** The system's own missed-call broadcast, listened to while this service is alive. */
    private MissedCalls missedRx;

    @Override public void onCreate() {
        super.onCreate();
        inst = this;
        Silence.restore(this);            // a lifted Do Not Disturb must never outlive the process that lifted it
        AutoRedial.sweep(this);           // a redial notification from a loop that already ended must not come back
        missedRx = new MissedCalls();
        try { registerReceiver(missedRx, new android.content.IntentFilter(TelecomManager.ACTION_SHOW_MISSED_CALLS_NOTIFICATION)); }
        catch (Exception ignored) {}
    }

    @Override
    public void onCallAdded(Call call) {
        inst = this;
        synchronized (calls) { if (!calls.contains(call)) calls.add(call); }
        numOf.put(call, numberOf(call));
        Dial.remember(this, call);        // the line this call runs on, for the auto redial to keep to
        current = call;
        incoming = call.getState() == Call.STATE_RINGING;
        // A new call to a different number ends any auto-redial that was running.
        if (AutoRedial.running(this) && !AutoRedial.number(this).equals(numberOf(call))) AutoRedial.stop(this);
        try { call.registerCallback(cb); } catch (Exception ignored) {}
        if (incoming) {
            if (!incomingCalls.contains(call)) incomingCalls.add(call);
            onRinging(call);          // before the notification: a repeat call may need the silence lifted first
            RingFocus.take(this);     // a car playing music would otherwise drown the ring
            handleIncoming(call);
        } else openCallScreen();
        startWatch();
        refreshAll();
    }

    @Override
    public void onCallRemoved(Call call) {
        String num = numOf.containsKey(call) ? numOf.remove(call) : numberOf(call);
        boolean wasIncoming = incomingCalls.remove(call);
        boolean wasReal = everActive.remove(call);          // true only if the call had actually connected
        long startedAt = 0;
        int cause = -1;
        try {
            startedAt = call.getDetails().getCreationTimeMillis();
            android.telecom.DisconnectCause dc = call.getDetails().getDisconnectCause();
            cause = dc == null ? -1 : dc.getCode();
        } catch (Exception ignored) {}
        boolean missed = MissedCalls.countsAsMissed(wasIncoming, wasReal, cause);
        if (missed) CallRules.noteMissed(this, num);        // it rang and nobody picked up
        // A number that is not in the address book: offer to save it, nothing written until tapped.
        if (SaveNumber.worth(this, num, wasReal, missed)) SaveNumber.post(this, num);
        synchronized (calls) { calls.remove(call); }
        if (!anyRinging()) {
            // The ringing notification must not vanish: it becomes the missed-call one, which stays
            // in the shade with the number and a call-back button until the user clears it.
            if (missed) MissedCalls.post(this, num, startedAt);
            else cancelNotif();
            CallOverlay.hideIncoming(this);
            Silence.restore(this);
            RingFocus.drop(this);
            // The other side was busy or did not pick up on one of our own tries: go again straight away.
            // Unless the person ended it himself: then the loop is over, and nothing dials after his press.
            if (AutoRedial.running(this) && AutoRedial.number(this).equals(num)) {
                if (AutoRedial.retryAfter(cause)) AutoRedial.next(this);
                else AutoRedial.stop(this);        // his own hang-up: the loop is over, for good
            }
        }
        List<Call> rest = live();
        if (rest.isEmpty()) {
            current = null;
            try { getSystemService(NotificationManager.class).cancel(ONGOING); } catch (Exception ignored) {}
            CallOverlay.hideAll(this);
            Proximity.release();                 // last call gone: let the sensor go now, not later
            AudioRoute.forget();                 // and the next call works out its own headset state
            stopWatch();
            if (uiRefresh != null) {
                try { uiRefresh.run(); } catch (Exception ignored) {}
            }
            return;
        }
        // Something is still alive: it takes the screen over, and a call left on hold comes back by itself.
        current = pickPrimary();
        refreshAll();
        resumeHeld();
        if (wasReal) returnToCall(this);
    }

    /**
     * The red button, from anywhere: the screen, the strip, or the shade. The redial loop ends first,
     * before the call goes, so nothing can dial again after the person said stop.
     */
    public static void hangUp(Call c) {
        try { if (inst != null) AutoRedial.stop(inst); } catch (Throwable ignored) {}
        try { if (c != null) c.disconnect(); } catch (Throwable ignored) {}
    }

    /**
     * After a call ends, a call left on hold comes back on its own instead of staying stranded with no audio.
     * With two calls on hold the most recent one is the one resumed. If anything else is still live or ringing,
     * the user is already looking at it and the held call waits its turn.
     */
    private void resumeHeld() {
        h.postDelayed(() -> {
            List<Call> rest = live();
            Call held = null;
            for (Call c : rest) {
                int s = c.getState();
                if (s == Call.STATE_RINGING || s == Call.STATE_ACTIVE || s == Call.STATE_DIALING
                        || s == Call.STATE_CONNECTING || s == Call.STATE_SELECT_PHONE_ACCOUNT) return;
                if (s == Call.STATE_HOLDING) held = c;      // arrival order: the last one is the most recently held
            }
            if (held == null) return;
            try { held.unhold(); } catch (Exception ignored) {}
        }, 450);
    }

    /** Keeps a live call visible for as long as it exists: the shade entry never goes away mid-call. */
    private void startWatch() {
        if (watching) return;
        watching = true;
        h.postDelayed(watch, 3000);
    }

    private void stopWatch() {
        watching = false;
        h.removeCallbacks(watch);
    }

    private final Runnable watch = new Runnable() {
        @Override public void run() {
            if (live().isEmpty()) { watching = false; return; }
            ensureOngoing();                 // the shade entry has to exist; re-posting it on a timer is noise
            CallOverlay.sync(GlassInCallService.this);
            h.postDelayed(this, 5000);
        }
    };

    /** Re-posts only when the entry is actually gone, never on a timer. */
    private void ensureOngoing() {
        try {
            NotificationManager nm = getSystemService(NotificationManager.class);
            for (android.service.notification.StatusBarNotification s : nm.getActiveNotifications())
                if (s.getId() == ONGOING) return;
        } catch (Exception ignored) {}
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

    static String label(Context c, Call call) {
        String num = numberOf(call);
        if (Private.anonymous(c, num)) return com.r3.common.Loc.t("Private Number");
        ContactsCache.C ct = ContactsCache.find(num);
        String name = ct != null ? ct.name : G.name(c, num);
        if (name != null && !name.isEmpty()) return name;
        return num.isEmpty() ? com.r3.common.Loc.t("Unknown") : num;
    }

    static String stateWord(Call call) {
        int s = call.getState();
        if (s == Call.STATE_ACTIVE) return com.r3.common.Loc.t("Active");
        if (s == Call.STATE_HOLDING) return com.r3.common.Loc.t("On hold");
        if (s == Call.STATE_DIALING || s == Call.STATE_CONNECTING) return com.r3.common.Loc.t("Calling");
        if (s == Call.STATE_RINGING) return com.r3.common.Loc.t("Incoming call");
        return "";
    }

    /** The ongoing notification in the shade: every live call, with End / Speaker / Open and a running timer. */
    void updateOngoing() {
        NotificationManager nm = getSystemService(NotificationManager.class);
        List<Call> shown = new ArrayList<>();
        for (Call c : live()) if (c.getState() != Call.STATE_RINGING) shown.add(c);
        if (shown.isEmpty()) {
            try { nm.cancel(ONGOING); } catch (Exception ignored) {}
            return;
        }
        try {
            NotificationChannel ch = new NotificationChannel("ongoing", com.r3.common.Loc.t("Ongoing call"), NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
            Call main = current != null && shown.contains(current) ? current : shown.get(0);
            CallAudioState as = getCallAudioState();
            // The shade button names the route carrying the call; tapping it moves to the next one.
            String audioName = as == null || as.getRoute() == CallAudioState.ROUTE_EARPIECE ? com.r3.common.Loc.t("Earpiece")
                    : as.getRoute() == CallAudioState.ROUTE_SPEAKER ? com.r3.common.Loc.t("Speaker")
                    : as.getRoute() == CallAudioState.ROUTE_BLUETOOTH ? com.r3.common.Loc.t("Bluetooth")
                    : com.r3.common.Loc.t("Earpiece");
            PendingIntent open = PendingIntent.getActivity(this, 3,
                    new Intent(this, InCallActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            String title, text;
            long when = 0;
            boolean chrono = false;
            if (shown.size() == 1) {
                title = label(this, main);
                int st = main.getState();
                if (st == Call.STATE_ACTIVE && main.getDetails().getConnectTimeMillis() > 0) {
                    text = com.r3.common.Loc.t("Ongoing call  \u2022  tap to return");
                    when = main.getDetails().getConnectTimeMillis();
                    chrono = true;
                } else if (st == Call.STATE_HOLDING) text = com.r3.common.Loc.t("On hold  \u2022  tap to return");
                else text = com.r3.common.Loc.t("Calling\u2026  \u2022  tap to return");
            } else {
                title = shown.size() + " " + com.r3.common.Loc.t("calls");
                StringBuilder sb = new StringBuilder();
                for (Call c : shown) {
                    if (sb.length() > 0) sb.append("  \u2022  ");
                    sb.append(label(this, c));
                    String w = stateWord(c);
                    if (!w.isEmpty()) sb.append(" \u2014 ").append(w);
                }
                text = sb.toString();
                if (main.getState() == Call.STATE_ACTIVE && main.getDetails().getConnectTimeMillis() > 0) {
                    when = main.getDetails().getConnectTimeMillis();
                    chrono = true;
                }
            }
            Notification.Builder b = new Notification.Builder(this, "ongoing")
                    .setSmallIcon(R.drawable.ic_stat_missed)
                    .setColor(0xFFFF453A)
                    .setContentTitle(title)
                    .setContentText(text)
                    .setCategory(Notification.CATEGORY_CALL)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setContentIntent(open)
                    .addAction(action(com.r3.common.Loc.t("End call"), ACTION_END, 11, android.R.drawable.ic_menu_close_clear_cancel))
                    .addAction(action(audioName, ACTION_SPEAKER, 12, android.R.drawable.ic_lock_silent_mode_off))
                    .addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.ic_menu_view), com.r3.common.Loc.t("Open"), open).build());
            if (chrono) b.setShowWhen(true).setUsesChronometer(true).setWhen(when);
            else b.setShowWhen(false).setUsesChronometer(false);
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

    /** A call is ringing: if this contact asked for it, their second try gets a ringer that gets through. */
    private void onRinging(Call call) {
        String num = numOf.containsKey(call) ? numOf.get(call) : numberOf(call);
        if (CallRules.ringAgain(this, num) && CallRules.isRepeat(this, num)) {
            CallRules.clearMissed(this, num);                  // counted once: this call is the answer to that miss
            if (Silence.silenced(this)) Silence.lift(this);     // ring and notification have to get past Do Not Disturb
            buzz();
        }
    }

    /** A call that is trying again gets a vibration you cannot miss. */
    private void buzz() {
        try {
            Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            if (v == null || !v.hasVibrator()) return;
            v.vibrate(VibrationEffect.createWaveform(new long[]{0, 700, 250, 700, 250, 700}, -1));
        } catch (Exception ignored) {}
    }

    private void toast(String s) {
        try { android.widget.Toast.makeText(this, s, android.widget.Toast.LENGTH_SHORT).show(); } catch (Exception ignored) {}
    }

    /** Pop-up when you are using the phone, full screen when it is locked / off. */
    private void handleIncoming(Call call) {
        android.os.PowerManager pm = getSystemService(android.os.PowerManager.class);
        android.app.KeyguardManager km = getSystemService(android.app.KeyguardManager.class);
        boolean inUse = pm.isInteractive() && !km.isKeyguardLocked();
        boolean draw = CallOverlay.canDraw(this);
        int style = T.sp(this).getInt("inStyle", 0);        // 0 auto, 1 pop-up, 2 full screen
        boolean popup = draw && inUse && (style == 0 || style == 1);
        // The shade entry is always posted: it is the one place that can answer or refuse the call
        // from wherever the user is, even with no floating permission and no call screen open.
        notifyIncoming(call);
        if (popup) CallOverlay.showIncoming(this, call);
        else if (style == 2 || !inUse) openCallScreen();
        if (draw && inUse) CallOverlay.showThumb(this, call);
    }

    public static String numberOf(Call c) {
        Uri h = c.getDetails().getHandle();
        return h == null ? "" : h.getSchemeSpecificPart();
    }

    @Override
    public void onCallAudioStateChanged(CallAudioState s) {
        if (onAudio != null) onAudio.run();
        updateOngoing();
        Proximity.update(this, InCallActivity.keypadShowing());
    }

    @Override public void onDestroy() {
        try { if (missedRx != null) unregisterReceiver(missedRx); } catch (Exception ignored) {}
        missedRx = null;
        inst = null;
        synchronized (calls) { calls.clear(); }
        everActive.clear();
        incomingCalls.clear();
        numOf.clear();
        Silence.restore(this);
        uiRefresh = null;
        stopWatch();
        CallOverlay.hideAll(this);
        Proximity.release();
        super.onDestroy();
    }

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
            // A private number rings without its name, its picture or its number, like any unknown caller.
            boolean priv = Private.anonymous(this, num);
            String name = priv ? com.r3.common.Loc.t("Private Number") : G.name(this, num);
            PendingIntent ans = PendingIntent.getBroadcast(this, 1,
                    new Intent(this, CallActionReceiver.class).setAction(ACTION_ANSWER),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            PendingIntent dec = PendingIntent.getBroadcast(this, 2,
                    new Intent(this, CallActionReceiver.class).setAction(ACTION_DECLINE),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            Notification n = new Notification.Builder(this, "calls")
                    .setSmallIcon(R.drawable.ic_stat_missed)
                    .setColor(0xFFFF453A)
                    .setContentTitle(name.isEmpty() ? (priv ? com.r3.common.Loc.t("Private Number") : num) : name)
                    .setContentText(com.r3.common.Loc.t("Incoming call"))
                    .setCategory(Notification.CATEGORY_CALL)
                    .setOngoing(true)
                    .setContentIntent(pi)
                    .addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel), com.r3.common.Loc.t("Decline"), dec).build())
                    .addAction(new Notification.Action.Builder(android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_stat_missed), com.r3.common.Loc.t("Answer"), ans).build())
                    .build();
            nm.notify(NID, n);
        } catch (Exception ignored) {}
    }

    /** A ringing call with no pop-up on screen still needs its shade entry, or nothing is left to tap. */
    static void ringingNotification() {
        if (inst == null) return;
        for (Call c : live()) {
            if (c.getState() == Call.STATE_RINGING) { inst.notifyIncoming(c); return; }
        }
    }

    private void cancelNotif() {
        try { getSystemService(NotificationManager.class).cancel(NID); } catch (Exception ignored) {}
    }
}
