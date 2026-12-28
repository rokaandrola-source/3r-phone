package com.r3.phone;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.telephony.SmsMessage;

import com.r3.common.Loc;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A verification code that arrives by text is shown once, with a copy button, instead of being
 * hunted for in the messages app.
 *
 * <p>Only a message that looks like a code is used: four to eight digits, and one of the words a
 * bank, a delivery or an app puts next to it. Nothing else about the message is kept or shown.</p>
 */
final class Otp {

    static final String KEY_ON = "readOtp";
    static final int NID = 79;

    /** A code on its own, or the usual words before it, in the languages a code arrives in. */
    private static final Pattern[] SHAPES = {
            Pattern.compile("(?:code|otp|pin|verification|رمز|كود|الكود|الرمز)[^0-9]{0,24}([0-9]{4,8})",
                    Pattern.CASE_INSENSITIVE),
            Pattern.compile("([0-9]{4,8})[^0-9]{0,12}(?:code|otp|pin|رمز|كود|الكود|الرمز)",
                    Pattern.CASE_INSENSITIVE),
    };

    private Otp() {}

    static boolean on(Context c) { return T.sp(c).getBoolean(KEY_ON, true); }

    /** The code inside a message, or null when the message is not about a code. */
    static String code(String body) {
        if (body == null) return null;
        for (Pattern p : SHAPES) {
            Matcher m = p.matcher(body);
            if (m.find()) {
                String digits = m.group(1);
                if (digits == null) continue;
                // A year, a price or a long reference is not a code.
                if (digits.length() < 4 || digits.length() > 8) continue;
                return digits;
            }
        }
        return null;
    }

    static void handle(Context ctx, String sender, String body) {
        if (ctx == null) return;
        final Context c = ctx.getApplicationContext();
        if (!on(c)) return;
        String digits = code(body);
        if (digits == null) return;
        post(c, sender, digits);
    }

    private static void post(Context c, String sender, String digits) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel("codes", Loc.t("Verification codes"),
                    NotificationManager.IMPORTANCE_HIGH);
            ch.setShowBadge(false);
            nm.createNotificationChannel(ch);

            PendingIntent copy = PendingIntent.getActivity(c, 8,
                    new Intent(c, DialerActivity.class)
                            .putExtra("copyCode", digits)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            PendingIntent dismiss = PendingIntent.getBroadcast(c, 9,
                    new Intent(c, OtpReceiver.class).setAction(OtpReceiver.ACTION_DISMISS),
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);

            Notification n = new Notification.Builder(c, "codes")
                    .setSmallIcon(android.R.drawable.ic_dialog_email)
                    .setColor(0xFF0A84FF)
                    .setContentTitle(Loc.t("Verification code") + ": " + digits)
                    .setContentText(sender == null || sender.isEmpty() ? Loc.t("Tap to copy") : sender)
                    .setCategory(Notification.CATEGORY_MESSAGE)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true)
                    .setContentIntent(copy)
                    .addAction(new Notification.Action.Builder(
                            android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.ic_menu_edit),
                            Loc.t("Copy the code"), copy).build())
                    .addAction(new Notification.Action.Builder(
                            android.graphics.drawable.Icon.createWithResource(c, android.R.drawable.ic_menu_close_clear_cancel),
                            Loc.t("Done"), dismiss).build())
                    .build();
            nm.notify(NID, n);
        } catch (Exception ignored) {}
    }

    /** The text that came in, from the raw SMS broadcast. */
    static String bodyOf(Intent i) {
        if (i == null) return null;
        try {
            Object[] pdus = (Object[]) i.getExtras().get("pdus");
            if (pdus == null) return null;
            StringBuilder b = new StringBuilder();
            for (Object pdu : pdus) {
                SmsMessage m = SmsMessage.createFromPdu((byte[]) pdu);
                if (m != null && m.getMessageBody() != null) b.append(m.getMessageBody());
            }
            return b.toString();
        } catch (Exception e) {
            return null;
        }
    }

    static String senderOf(Intent i) {
        try {
            Object[] pdus = (Object[]) i.getExtras().get("pdus");
            if (pdus == null || pdus.length == 0) return "";
            SmsMessage m = SmsMessage.createFromPdu((byte[]) pdus[0]);
            return m == null || m.getOriginatingAddress() == null ? "" : m.getOriginatingAddress();
        } catch (Exception e) {
            return "";
        }
    }
}
