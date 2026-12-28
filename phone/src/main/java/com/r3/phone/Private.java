package com.r3.phone;

import android.content.Context;
import android.content.SharedPreferences;

import com.r3.common.G;

import java.security.MessageDigest;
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

    /** Unlocked for this run of the app, never written to disk. */
    private static boolean open = false;

    private Private() {}

    private static SharedPreferences sp(Context c) { return T.sp(c); }

    private static Set<String> set(Context c) {
        String raw = sp(c).getString(KEY_LIST, "");
        Set<String> out = new LinkedHashSet<>();
        for (String s : raw.split(",")) {
            String d = Blocked.digits(s);
            if (!d.isEmpty()) out.add(d);
        }
        return out;
    }

    private static void save(Context c, Set<String> s) {
        StringBuilder b = new StringBuilder();
        for (String x : s) {
            if (b.length() > 0) b.append(',');
            b.append(x);
        }
        sp(c).edit().putString(KEY_LIST, b.toString()).apply();
    }

    static List<String> all(Context c) { return new ArrayList<>(set(c)); }

    static int count(Context c) { return set(c).size(); }

    static boolean is(Context c, String number) {
        String k = G.key(number);
        if (k.isEmpty()) return false;
        for (String s : set(c)) if (k.equals(G.key(s))) return true;
        return false;
    }

    static void add(Context c, String number) {
        String d = Blocked.digits(number);
        if (d.isEmpty()) return;
        Set<String> s = set(c);
        for (String x : s) if (G.key(x).equals(G.key(d))) return;
        s.add(d);
        save(c, s);
    }

    static void remove(Context c, String number) {
        Set<String> s = set(c);
        String k = G.key(number);
        boolean changed = false;
        for (String x : new ArrayList<>(s)) {
            if (G.key(x).equals(k)) { s.remove(x); changed = true; }
        }
        if (changed) save(c, s);
    }

    static boolean hasPin(Context c) { return !sp(c).getString(KEY_PIN, "").isEmpty(); }

    static void setPin(Context c, String pin) { sp(c).edit().putString(KEY_PIN, hash(pin)).apply(); }

    static void clearPin(Context c) { sp(c).edit().remove(KEY_PIN).apply(); open = false; }

    static boolean check(Context c, String pin) {
        String saved = sp(c).getString(KEY_PIN, "");
        return !saved.isEmpty() && pin != null && saved.equals(hash(pin.trim()));
    }

    static void unlock() { open = true; }

    static void lock() { open = false; }

    static boolean unlocked() { return open; }

    /**
     * Whether this number must be left out of a list or a search right now: it is marked private,
     * a secret is set, and nobody has unlocked the app in this run.
     */
    static boolean hidden(Context c, String number) {
        if (!hasPin(c) || open) return false;
        return is(c, number);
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
