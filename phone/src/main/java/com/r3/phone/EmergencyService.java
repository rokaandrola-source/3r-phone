package com.r3.phone;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.IBinder;

import com.r3.common.Loc;

/**
 * Listens for the five presses, and only while the person has the switch on.
 *
 * <p>Android does not hand volume keys to an app that is not running, so the listening lives in a
 * small foreground service with a quiet notification that says it is on. Turning the switch off
 * stops the service and the notification goes with it.</p>
 */
public class EmergencyService extends Service {

    private static final String ACTION_VOLUME = "android.media.VOLUME_CHANGED_ACTION";
    /** The SOS action on the quiet notice: reachable from the lock screen with one press. */
    static final String ACTION_SEND_NOW = "com.r3.phone.SOS_NOW";
    private static final int NID = 83;
    static final int CHANNEL = 83;

    private Emergency.Counter counter = new Emergency.Counter();
    private BroadcastReceiver keys;

    static void start(Context c) {
        try { c.startForegroundService(new Intent(c, EmergencyService.class)); } catch (Exception ignored) {}
    }

    static void stop(Context c) {
        try { c.stopService(new Intent(c, EmergencyService.class)); } catch (Exception ignored) {}
    }

    @Override public void onCreate() {
        super.onCreate();
        startForeground(NID, quiet());
        keys = new BroadcastReceiver() {
            @Override public void onReceive(Context ctx, Intent i) {
                if (i == null) return;
                if (!ACTION_VOLUME.equals(i.getAction())) return;
                if (counter.press(System.currentTimeMillis())) Emergency.send(EmergencyService.this);
            }
        };
        IntentFilter f = new IntentFilter(ACTION_VOLUME);
        try {
            registerReceiver(keys, f);
        } catch (Exception ignored) {}
        // A message that could not go out waits for the network, and the network is watched here.
        try {
            IntentFilter net = new IntentFilter(android.net.ConnectivityManager.CONNECTIVITY_ACTION);
            net.addAction("android.intent.action.SERVICE_STATE");
            registerReceiver(new EmergencyQueue(), net);
        } catch (Exception ignored) {}
    }

    private Notification quiet() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) {
            // Low and silent: it waits on the lock screen without calling for attention on its own.
            NotificationChannel ch = new NotificationChannel("sos3", Loc.t("Emergency"),
                    NotificationManager.IMPORTANCE_LOW);
            ch.setShowBadge(false);
            ch.setSound(null, null);          // ready, never noisy
            nm.createNotificationChannel(ch);
        }
        PendingIntent sos = PendingIntent.getForegroundService(this, 7,
                new Intent(this, EmergencyService.class).setAction(ACTION_SEND_NOW),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(this, "sos3")
                .setSmallIcon(R.drawable.ic_stat_missed)
                .setColor(0xFFFF453A)
                .setContentTitle(Loc.t("Emergency is ready"))
                .setContentText(Loc.t("One press sends your place"))
                .setOngoing(true)
                .setShowWhen(false)
                .setOnlyAlertOnce(true)
                .setSound(null)
                .setVisibility(Notification.VISIBILITY_PUBLIC)      // readable on the lock screen
                .addAction(new Notification.Action.Builder(
                        android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_stat_missed),
                        Loc.t("SOS"), sos).build())
                .build();
    }

    /** Says what happened, in the shade, so a press is never silent about its own result. */
    private void say(boolean sent) {
        try {
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm == null) return;
            Notification.Builder b = new Notification.Builder(this, "sos3")
                    .setSmallIcon(R.drawable.ic_stat_missed)
                    .setColor(0xFFFF453A)
                    .setContentTitle(sent ? Loc.t("The SOS is sent") : Loc.t("The SOS is waiting for a network"))
                    .setContentText(sent ? Emergency.number(this) : Loc.t("It goes by itself the moment the phone has a network"))
                    .setAutoCancel(true)
                    .setSound(null);
            // WhatsApp cannot send for the person: the button opens the chat with the words ready.
            String wa = Emergency.whatsappUrl(this);
            if (!wa.isEmpty()) {
                Intent open = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(wa));
                open.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                PendingIntent go = PendingIntent.getActivity(this, 8, open,
                        PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
                b.addAction(new Notification.Action.Builder(
                        android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_stat_missed),
                        Loc.t("Open WhatsApp with the message"), go).build());
            }
            nm.notify(84, b.build());
        } catch (Exception ignored) {}
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        // The button on the notice arrives here: one press, one message, and an answer right after it.
        if (i != null && ACTION_SEND_NOW.equals(i.getAction())) {
            boolean went = Emergency.send(this);
            say(went);
            return START_STICKY;
        }
        if (!Emergency.on(this)) { stopSelf(); return START_NOT_STICKY; }
        return START_STICKY;
    }

    @Override public void onDestroy() {
        try { if (keys != null) unregisterReceiver(keys); } catch (Exception ignored) {}
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
