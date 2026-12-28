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

    static boolean is(Context c, String number) {
        String k = G.key(number);
        return !k.isEmpty() && set(c).contains(k);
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
