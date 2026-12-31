package com.r3.phone;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * A number that just called and is not in the address book: one tap in the shade saves it, with
 * the number already filled in. Nothing is written until the person taps.
 */
final class SaveNumber {

    private static final int NID = 2201;

    private SaveNumber() {}

    /** True when the call is worth offering to save: a real call or a missed one, from someone unknown. */
    static boolean worth(Context c, String number, boolean real, boolean missed) {
        if (number == null || number.trim().isEmpty()) return false;
        if (!real && !missed) return false;
        if (!G.name(c, number).isEmpty()) return false;     // already a contact
        if (Blocked.is(c, number) || Private.is(c, number)) return false;
        return true;
    }

    static void post(Context ctx, String number) {
        final Context c = ctx.getApplicationContext();
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel("calls", Loc.t("Calls"),
                    NotificationManager.IMPORTANCE_DEFAULT);
            ch.setShowBadge(true);
            nm.createNotificationChannel(ch);

            PendingIntent save = PendingIntent.getActivity(c, 6,
                    new Intent(c, SaveContactActivity.class)
                            .putExtra("number", number)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

            Notification n = new Notification.Builder(c, "calls")
                    .setSmallIcon(android.R.drawable.ic_menu_add)
                    .setColor(0xFF4E9E6A)
                    .setContentTitle(Loc.t("Unknown number"))
                    .setContentText(number + "  \u2022  " + Loc.t("Save it so you know who it is next time"))
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true)
                    .setShowWhen(false)
                    .setContentIntent(save)
                    .addAction(new Notification.Action.Builder(
                            android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.ic_menu_add),
                            Loc.t("Save"), save).build())
                    .build();
            nm.notify(NID, n);
        } catch (Exception ignored) {}
    }
}
