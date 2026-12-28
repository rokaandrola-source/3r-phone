package com.r3.phone;

import android.content.Context;

import com.r3.common.G;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The numbers the person blocked by hand, and the rule that never treats a saved contact as spam. */
final class Blocked {

    private Blocked() {}

    private static Set<String> set(Context c) {
        String raw = T.sp(c).getString("blocked", "");
        Set<String> out = new LinkedHashSet<>();
        for (String s : raw.split(",")) {
            String k = G.key(s);
            if (!k.isEmpty()) out.add(k);
        }
        return out;
    }

    private static void save(Context c, Set<String> s) {
        StringBuilder b = new StringBuilder();
        for (String x : s) {
            if (b.length() > 0) b.append(',');
            b.append(x);
        }
        T.sp(c).edit().putString("blocked", b.toString()).apply();
    }

    static List<String> all(Context c) { return new ArrayList<>(set(c)); }

    static int count(Context c) { return set(c).size(); }

    /** True for a blocked number, and for any number that starts with a blocked prefix. */
    static boolean is(Context c, String number) {
        String k = G.key(number);
        if (k.isEmpty()) return false;
        if (set(c).contains(k)) return true;
        String raw = digits(number);
        for (String p : prefixes(c)) {
            if (!p.isEmpty() && (raw.startsWith(p) || k.startsWith(p))) return true;
        }
        return false;
    }

    /** Every digit as dialled, with the country code taken off: +20 101 234 5678 -> 01012345678. */
    static String digits(String n) {
        if (n == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n.length(); i++) {
            char ch = n.charAt(i);
            if (ch >= '0' && ch <= '9') b.append(ch);
        }
        String d = b.toString();
        if (d.startsWith("0020")) d = d.substring(4);
        else if (d.startsWith("20") && d.length() > 10) d = "0" + d.substring(2);
        return d;
    }

    /** The first seven digits: in Egypt a spam run comes from one exchange, not one number. */
    static String prefixOf(String number) {
        String d = digits(number);
        return d.length() >= 7 ? d.substring(0, 7) : d;
    }

    static List<String> prefixes(Context c) {
        List<String> out = new ArrayList<>();
        for (String s : T.sp(c).getString("blockedPrefixes", "").split(",")) {
            String k = digits(s);
            if (!k.isEmpty()) out.add(k);
        }
        return out;
    }

    static void addPrefix(Context c, String prefix) {
        String k = digits(prefix);
        if (k.isEmpty()) return;
        List<String> now = prefixes(c);
        if (now.contains(k)) return;
        now.add(k);
        StringBuilder b = new StringBuilder();
        for (String x : now) { if (b.length() > 0) b.append(','); b.append(x); }
        T.sp(c).edit().putString("blockedPrefixes", b.toString()).apply();
    }

    static void removePrefix(Context c, String prefix) {
        List<String> now = prefixes(c);
        if (!now.remove(digits(prefix))) return;
        StringBuilder b = new StringBuilder();
        for (String x : now) { if (b.length() > 0) b.append(','); b.append(x); }
        T.sp(c).edit().putString("blockedPrefixes", b.toString()).apply();
    }

    /** How many calls in the log came from numbers starting with this prefix. */
    static int callsFromPrefix(Context c, String prefix) {
        android.database.Cursor cur = null;
        int n = 0;
        try {
            cur = c.getContentResolver().query(android.provider.CallLog.Calls.CONTENT_URI,
                    new String[]{android.provider.CallLog.Calls._ID},
                    android.provider.CallLog.Calls.NUMBER + " LIKE ?", new String[]{prefix + "%"}, null);
            if (cur != null) n = cur.getCount();
        } catch (Throwable ignored) {
        } finally { if (cur != null) try { cur.close(); } catch (Exception ignored) {} }
        return n;
    }

    /** Offers to block the whole exchange once one of its numbers is blocked. */
    static void offerPrefix(android.app.Activity a, String number) {
        if (a == null || a.isFinishing()) return;
        final String prefix = prefixOf(number);
        if (prefix.length() < 7) return;
        final int calls = callsFromPrefix(a, prefix);
        new android.app.AlertDialog.Builder(a)
                .setTitle(com.r3.common.Loc.t("Block the whole prefix?"))
                .setMessage(com.r3.common.Loc.t("Every number that starts with") + " " + prefix
                        + (calls > 0 ? "\n" + calls + " " + com.r3.common.Loc.t("calls in the log") : ""))
                .setPositiveButton(com.r3.common.Loc.t("Block them all"), (d, w) -> {
                    addPrefix(a, prefix);
                    android.widget.Toast.makeText(a, com.r3.common.Loc.t("The whole prefix is blocked"),
                            android.widget.Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(com.r3.common.Loc.t("This number only"), null)
                .show();
    }

    static void block(Context c, String number) {
        String k = G.key(number);
        if (k.isEmpty()) return;
        Set<String> s = set(c);
        if (s.add(k)) save(c, s);
    }

    static void unblock(Context c, String number) {
        Set<String> s = set(c);
        if (s.remove(G.key(number))) save(c, s);
    }

    /** A saved person is never spam; an unknown number that already rang three times unanswered is. */
    static boolean spam(Context c, String number, int rejectedInADay) {
        if (number == null || number.trim().isEmpty()) return false;
        if (ContactsCache.find(number) != null) return false;
        return rejectedInADay >= 3;
    }

    /** How many times this number was missed or refused in the last day, from the call log. */
    static int recentRefused(Context c, String number) {
        android.database.Cursor cur = null;
        int n = 0;
        try {
            long dayAgo = System.currentTimeMillis() - 24L * 3600L * 1000L;
            cur = c.getContentResolver().query(android.provider.CallLog.Calls.CONTENT_URI,
                    new String[]{android.provider.CallLog.Calls.TYPE, android.provider.CallLog.Calls.DATE},
                    android.provider.CallLog.Calls.NUMBER + "=?", new String[]{number}, null);
            while (cur != null && cur.moveToNext()) {
                if (cur.getLong(1) < dayAgo) continue;
                int type = cur.getInt(0);
                if (type == android.provider.CallLog.Calls.MISSED_TYPE
                        || type == android.provider.CallLog.Calls.REJECTED_TYPE
                        || type == android.provider.CallLog.Calls.BLOCKED_TYPE) n++;
            }
        } catch (Throwable ignored) {
        } finally {
            if (cur != null) try { cur.close(); } catch (Exception ignored) {}
        }
        return n;
    }
}
