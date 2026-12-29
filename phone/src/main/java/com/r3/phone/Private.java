package com.r3.phone;

import android.content.Context;
import android.content.SharedPreferences;

import com.r3.common.G;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Numbers that stay out of every list until the person unlocks them.
 *
 * <p>The lock is a four-digit secret the person sets the first time, kept as a hash. Unlocking is
 * for this run of the app only: closing the app from the recent apps locks them again, which is the
 * behaviour someone hiding a number expects. Nothing is deleted - a private number still rings, its
 * name still shows on the call screen, and only the lists and the search leave it out.</p>
 */
final class Private {

    static final String KEY_LIST = "privateNumbers";
    static final String KEY_PIN = "privatePin";
    static final String KEY_SALT = "privateSalt";

    /** The list closes itself this long after the last touch, as agreed. */
    static final long OPEN_MS = 2 * 60 * 1000L;

    /**
     * When the list stops being open. Kept in the settings file, not in memory, so closing the app
     * is not the only thing that locks it: walking away for two minutes does it too.
     */
    private static final String KEY_UNTIL = "privateOpenUntil";

    private Private() {}

    private static SharedPreferences sp(Context c) { return T.sp(c); }

    /** What the call log does with a number on this list. */
    static final String MODE_PRIVATE = "private";   // the row shows as Private Number
    static final String MODE_HIDDEN = "hidden";     // the row is left out altogether

    /**
     * The list as key -> mode. The settings file holds one comma-separated entry per number,
     * "digits:mode", and an entry written by an older build has no mode and reads as private.
     */
    private static java.util.LinkedHashMap<String, String> map(Context c) {
        java.util.LinkedHashMap<String, String> out = new java.util.LinkedHashMap<>();
        String raw = sp(c).getString(KEY_LIST, "");
        for (String s : raw.split(",")) {
            if (s.trim().isEmpty()) continue;
            int cut = s.lastIndexOf(':');
            String num = cut < 0 ? s : s.substring(0, cut);
            String mode = cut < 0 ? MODE_PRIVATE : s.substring(cut + 1).trim();
            String d = Blocked.digits(num);
            if (d.isEmpty()) continue;
            out.put(d, MODE_HIDDEN.equals(mode) ? MODE_HIDDEN : MODE_PRIVATE);
        }
        return out;
    }

    private static void save(Context c, java.util.Map<String, String> m) {
        StringBuilder b = new StringBuilder();
        for (java.util.Map.Entry<String, String> e : m.entrySet()) {
            if (b.length() > 0) b.append(',');
            b.append(e.getKey()).append(':').append(e.getValue());
        }
        sp(c).edit().putString(KEY_LIST, b.toString()).apply();
    }

    private static Set<String> set(Context c) { return new LinkedHashSet<>(map(c).keySet()); }

    static List<String> all(Context c) { return new ArrayList<>(set(c)); }

    static int count(Context c) { return set(c).size(); }

    static boolean is(Context c, String number) {
        String k = G.key(number);
        if (k.isEmpty()) return false;
        for (String s : set(c)) if (k.equals(G.key(s))) return true;
        return false;
    }

    /** The mode saved for this number, or null when it is not on the list at all. */
    static String mode(Context c, String number) {
        String k = G.key(number);
        if (k.isEmpty()) return null;
        for (java.util.Map.Entry<String, String> e : map(c).entrySet()) {
            if (k.equals(G.key(e.getKey()))) return e.getValue();
        }
        return null;
    }

    static void setMode(Context c, String number, String mode) {
        java.util.LinkedHashMap<String, String> m = map(c);
        String k = G.key(number);
        for (String key : new ArrayList<>(m.keySet())) {
            if (G.key(key).equals(k)) m.put(key, MODE_HIDDEN.equals(mode) ? MODE_HIDDEN : MODE_PRIVATE);
        }
        save(c, m);
    }

    static void add(Context c, String number) { add(c, number, MODE_PRIVATE); }

    static void add(Context c, String number, String mode) {
        String d = Blocked.digits(number);
        if (d.isEmpty()) return;
        java.util.LinkedHashMap<String, String> m = map(c);
        for (String key : new ArrayList<>(m.keySet())) {
            if (G.key(key).equals(G.key(d))) return;
        }
        m.put(d, MODE_HIDDEN.equals(mode) ? MODE_HIDDEN : MODE_PRIVATE);
        save(c, m);
    }

    static void remove(Context c, String number) {
        java.util.LinkedHashMap<String, String> m = map(c);
        String k = G.key(number);
        boolean changed = false;
        for (String key : new ArrayList<>(m.keySet())) {
            if (G.key(key).equals(k)) { m.remove(key); changed = true; }
        }
        if (changed) save(c, m);
    }

    /** A password the app accepts: four to six digits, nothing else. */
    static boolean usable(String password) {
        if (password == null) return false;
        int n = password.length();
        if (n < 4 || n > 6) return false;
        for (int i = 0; i < n; i++) {
            char ch = password.charAt(i);
            if (ch < '0' || ch > '9') return false;
        }
        return true;
    }

    static boolean hasPin(Context c) { return !sp(c).getString(KEY_PIN, "").isEmpty(); }

    /**
     * Saves the secret as a salted PBKDF2 hash. An old phone keeps a plain SHA-256 hash until the
     * next time the secret is typed, which {@link #check} turns into the stronger one.
     */
    static void setPin(Context c, String pin) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        sp(c).edit()
                .putString(KEY_SALT, b64(salt))
                .putString(KEY_PIN, b64(pbkdf2(pin, salt)))
                .apply();
    }

    static void clearPin(Context c) { sp(c).edit().remove(KEY_PIN).remove(KEY_SALT).remove(KEY_UNTIL).apply(); }

    static boolean check(Context c, String pin) {
        String saved = sp(c).getString(KEY_PIN, "");
        if (saved.isEmpty() || pin == null) return false;
        String typed = pin.trim();
        String salt = sp(c).getString(KEY_SALT, "");
        if (salt.isEmpty()) {
            // A secret saved by an older build: accept it once, then keep it the stronger way.
            if (!saved.equals(hash(typed))) return false;
            setPin(c, typed);
            return true;
        }
        return saved.equals(b64(pbkdf2(typed, unb64(salt))));
    }

    static void unlock(Context c) { keepOpen(c); }

    /** Called on every touch inside the list, so it closes two minutes after the last use. */
    static void keepOpen(Context c) {
        sp(c).edit().putLong(KEY_UNTIL, System.currentTimeMillis() + OPEN_MS).apply();
    }

    static void lock(Context c) { sp(c).edit().remove(KEY_UNTIL).apply(); }

    /** When the open window ends, or 0 when the list is closed. */
    static long openUntil(Context c) { return sp(c).getLong(KEY_UNTIL, 0L); }

    static boolean unlocked(Context c) { return sp(c).getLong(KEY_UNTIL, 0L) > System.currentTimeMillis(); }

    /**
     * Whether this number must be left out of a list or a search right now: it is marked private,
     * a secret is set, and nobody has unlocked the app in this run.
     */
    static boolean hidden(Context c, String number) {
        if (!hasPin(c) || unlocked(c)) return false;
        return MODE_HIDDEN.equals(mode(c, number));
    }

    /**
     * True when this number must not be identified anywhere right now - the call screen, the
     * notification, the pop-up, the note sheet - because it is on the list and the list is locked.
     * Both modes count: the log already calls one of them Private Number and leaves the other out.
     */
    static boolean anonymous(Context c, String number) {
        if (!hasPin(c) || unlocked(c)) return false;
        return is(c, number);
    }

    /** True when the row must be shown as «Private Number» right now. */
    static boolean masked(Context c, String number) {
        if (!hasPin(c) || unlocked(c)) return false;
        return MODE_PRIVATE.equals(mode(c, number));
    }

    private static byte[] pbkdf2(String pin, byte[] salt) {
        try {
            javax.crypto.spec.PBEKeySpec spec =
                    new javax.crypto.spec.PBEKeySpec(pin.toCharArray(), salt, 60000, 256);
            return javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
                    .generateSecret(spec).getEncoded();
        } catch (Exception e) {
            return new byte[0];
        }
    }

    private static String b64(byte[] b) { return android.util.Base64.encodeToString(b, android.util.Base64.NO_WRAP); }

    private static byte[] unb64(String s) {
        try { return android.util.Base64.decode(s, android.util.Base64.NO_WRAP); }
        catch (Exception e) { return new byte[0]; }
    }

    private static String hash(String pin) {
        try {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            byte[] b = d.digest(("3r-phone-private:" + pin).getBytes("UTF-8"));
            StringBuilder s = new StringBuilder();
            for (byte x : b) s.append(String.format("%02x", x));
            return s.toString();
        } catch (Exception e) {
            return "";
        }
    }
}
