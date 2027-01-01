package com.r3.phone;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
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
                if (i == null || !ACTION_VOLUME.equals(i.getAction())) return;
                if (counter.press(System.currentTimeMillis())) Emergency.send(EmergencyService.this);
            }
        };
        try {
            registerReceiver(keys, new IntentFilter(ACTION_VOLUME));
        } catch (Exception ignored) {}
    }

    private Notification quiet() {
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) {
            NotificationChannel ch = new NotificationChannel("sos", Loc.t("Emergency"),
                    NotificationManager.IMPORTANCE_MIN);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);
        }
        return new Notification.Builder(this, "sos")
                .setSmallIcon(R.drawable.ic_stat_missed)
                .setColor(0xFFFF453A)
                .setContentTitle(Loc.t("Emergency is ready"))
                .setContentText(Loc.t("Five presses of a volume key send your place to the person you chose"))
                .setOngoing(true)
                .build();
    }

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (!Emergency.on(this)) { stopSelf(); return START_NOT_STICKY; }
        return START_STICKY;
    }

    @Override public void onDestroy() {
        try { if (keys != null) unregisterReceiver(keys); } catch (Exception ignored) {}
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
