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
    /** What the person wrote for the message, placeholders and all. Empty means the shipped words. */
    static final String KEY_TEXT = "sosText";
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

    /** The words the person wrote in Settings, or the ones the app ships with. */
    static String template(Context c) {
        String t = "";
        try { t = T.sp(c).getString(KEY_TEXT, ""); } catch (Exception ignored) {}
        if (t == null || t.trim().isEmpty()) return defaultTemplate();
        return t;
    }

    /**
     * The message the app sends when the person has not written his own: what it is, who it is
     * from, the place, the time, and the app's name.
     */
    static String defaultTemplate() {
        return Loc.t("\uD83D\uDEA8 SOS from ") + "{name}" + Loc.t(" - I need help now")
                + "\n" + Loc.t("Location: ") + "{location}"
                + "\n" + Loc.t("Time: ") + "{time}"
                + "\n3R Phone";
    }

    /**
     * The message itself, built the same way whether it is a test or the real thing. {name},
     * {location} and {time} are filled in; a placeholder the person deleted puts its fact at the
     * end, so the place and the hour are never lost.
     */
    static String text(Context c) {
        String who = "";
        try { who = CardStore.load(c).name; } catch (Exception ignored) {}
        if (who == null || who.trim().isEmpty()) who = Loc.t("My owner");
        String link = mapLink(c);
        String tpl = template(c);
        // No place known: the line that would have carried it goes, rather than standing there empty.
        if (link.isEmpty()) {
            StringBuilder keep = new StringBuilder();
            String[] lines = tpl.split("\n", -1);
            for (String line : lines) {
                if (line.contains("{location}")) continue;
                if (keep.length() > 0) keep.append('\n');
                keep.append(line);
            }
            tpl = keep.toString();
        }
        StringBuilder b = new StringBuilder(tpl
                .replace("{location}", link)
                .replace("{time}", clock(c))
                .replace("{name}", who.trim()));
        if (!template(c).contains("{location}") && !link.isEmpty())
            b.append('\n').append(Loc.t("Location: ")).append(link);
        if (!template(c).contains("{time}"))
            b.append('\n').append(Loc.t("Time: ")).append(clock(c));
        return b.toString();
    }

    /** The hour and the day, as the phone writes them. */
    static String clock(Context c) {
        try {
            String t = android.text.format.DateFormat.getTimeFormat(c).format(new java.util.Date());
            String d = android.text.format.DateFormat.getDateFormat(c).format(new java.util.Date());
            return t + " \u2014 " + d;
        } catch (Exception e) { return ""; }
    }

    /**
     * The same message as a WhatsApp link. WhatsApp does not let an app send for it, so this opens
     * the chat with the words already in the box: one press and it is on its way.
     */
    static String whatsappUrl(Context c) {
        String to = number(c) == null ? "" : number(c).replaceAll("[^0-9]", "");
        if (to.isEmpty()) return "";
        if (to.startsWith("00")) to = to.substring(2);
        else if (to.startsWith("0")) to = "20" + to.substring(1);
        try {
            return "https://wa.me/" + to + "?text=" + java.net.URLEncoder.encode(text(c), "UTF-8");
        } catch (Exception e) {
            return "";
        }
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

    /**
     * Sends the message. When it cannot go out - no permission, no signal, no SIM - the message is
     * kept and goes by itself the moment the phone has a network again.
     */
    static boolean send(Context c) {
        String to = number(c);
        if (to == null || to.trim().isEmpty()) return false;
        String body = text(c);
        if (sendNow(c, to, body)) return true;
        EmergencyQueue.hold(c, to, body);
        return false;
    }

    /** One attempt, no keeping. True when the message was handed to the phone. */
    static boolean sendNow(Context c, String to, String body) {
        try {
            if (c.checkSelfPermission(Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) return false;
            SmsManager sm = SmsManager.getDefault();
            if (sm == null) return false;
            sm.sendTextMessage(to, null, body, null, null);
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
