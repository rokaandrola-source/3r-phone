package com.r3.phone;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.telephony.SmsManager;

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * Five presses of the volume key, and one message goes out to the person chosen in Settings.
 *
 * <p>The message says what it is and carries a map link when the phone knows where it is. No
 * location, no link: a message without a position is still worth sending. The switch is off until
 * the person turns it on, and the service that listens only runs while it is on.</p>
 */
final class Emergency {

    static final String KEY_ON = "sosOn";
    static final String KEY_NUMBER = "sosNumber";
    static final String KEY_NAME = "sosName";
    static final int PRESSES = 5;
    static final long WINDOW_MS = 4000;

    private Emergency() {}

    static boolean on(Context c) { return T.sp(c).getBoolean(KEY_ON, false); }

    static String number(Context c) { return T.sp(c).getString(KEY_NUMBER, ""); }

    static String name(Context c) { return T.sp(c).getString(KEY_NAME, ""); }

    static void setTarget(Context c, String number, String name) {
        T.sp(c).edit().putString(KEY_NUMBER, number == null ? "" : number)
                .putString(KEY_NAME, name == null ? "" : name).apply();
    }

    /** The message itself, built the same way whether it is a test or the real thing. */
    static String text(Context c) {
        StringBuilder b = new StringBuilder();
        b.append(Loc.t("3R Phone: I need help"));
        String link = mapLink(c);
        if (!link.isEmpty()) b.append('\n').append(link);
        return b.toString();
    }

    /** A maps link from the last position the phone knows, or an empty string. */
    static String mapLink(Context c) {
        Location l = lastKnown(c);
        if (l == null) return "";
        return "https://maps.google.com/?q=" + l.getLatitude() + "," + l.getLongitude();
    }

    static Location lastKnown(Context c) {
        try {
            if (c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED
                    && c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                return null;
            }
            LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);
            if (lm == null) return null;
            Location best = null;
            for (String provider : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
                try {
                    Location l = lm.getLastKnownLocation(provider);
                    if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
                } catch (Exception ignored) {}
            }
            return best;
        } catch (Exception e) {
            return null;
        }
    }

    /** Sends the message. Returns true when it went out. */
    static boolean send(Context c) {
        String to = number(c);
        if (to == null || to.trim().isEmpty()) return false;
        try {
            if (c.checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) return false;
            SmsManager sm = SmsManager.getDefault();
            if (sm == null) return false;
            sm.sendTextMessage(to, null, text(c), null, null);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Five presses inside the window: a burst is the whole signal, so the count starts over after it. */
    static final class Counter {
        private int presses;
        private long firstAt;

        boolean press(long now) {
            if (presses == 0 || now - firstAt > WINDOW_MS) {
                presses = 1;
                firstAt = now;
                return false;
            }
            presses++;
            if (presses >= PRESSES) {
                presses = 0;
                firstAt = 0;
                return true;
            }
            return false;
        }

        int count() { return presses; }
    }
}
