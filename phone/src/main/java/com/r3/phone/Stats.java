package com.r3.phone;

import android.content.Context;
import android.database.Cursor;
import android.provider.CallLog;

import com.r3.common.G;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the call log adds up to: who is called most, and how long the phone was busy each day.
 *
 * <p>One read of the log, then plain arithmetic. A call counts as time when it connected, so the
 * minutes are real talk time and not ringing.</p>
 */
final class Stats {

    static final class Person {
        final String number;
        String name;
        int calls;
        long seconds;

        Person(String number) { this.number = number; }
    }

    static final class Day {
        final long start;
        int calls;
        long seconds;

        Day(long start) { this.start = start; }
    }

    private Stats() {}

    static long dayStart(long t) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(t);
        c.set(java.util.Calendar.HOUR_OF_DAY, 0);
        c.set(java.util.Calendar.MINUTE, 0);
        c.set(java.util.Calendar.SECOND, 0);
        c.set(java.util.Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** The people called or called by, most calls first. */
    static List<Person> top(Context c, int limit) {
        Map<String, Person> by = new HashMap<>();
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.DURATION},
                    null, null, CallLog.Calls.DATE + " DESC");
            while (cur != null && cur.moveToNext()) {
                String number = cur.getString(0);
                String k = G.key(number);
                if (k.isEmpty()) continue;
                Person p = by.get(k);
                if (p == null) { p = new Person(number); by.put(k, p); }
                p.calls++;
                p.seconds += Math.max(0, cur.getLong(2));
                String name = cur.getString(1);
                if ((p.name == null || p.name.isEmpty()) && name != null && !name.trim().isEmpty()) p.name = name.trim();
            }
        } catch (Exception ignored) {
        } finally { if (cur != null) cur.close(); }

        for (Person p : by.values()) {
            if (p.name == null || p.name.isEmpty()) {
                ContactsCache.C cc = ContactsCache.find(p.number);
                if (cc != null) p.name = cc.name;
            }
            if (Private.is(c, p.number)) p.name = com.r3.common.Loc.t("Private");
        }
        List<Person> out = new ArrayList<>(by.values());
        Collections.sort(out, new Comparator<Person>() {
            @Override public int compare(Person a, Person b) {
                if (a.calls != b.calls) return b.calls - a.calls;
                return Long.compare(b.seconds, a.seconds);
            }
        });
        return out.size() > limit ? new ArrayList<>(out.subList(0, limit)) : out;
    }

    /** The last seven days, oldest first, each with its calls and its talk time. */
    static List<Day> week(Context c) {
        long today = dayStart(System.currentTimeMillis());
        List<Day> days = new ArrayList<>();
        Map<Long, Day> by = new HashMap<>();
        for (int i = 6; i >= 0; i--) {
            Day d = new Day(today - i * 24L * 3600L * 1000L);
            days.add(d);
            by.put(d.start, d);
        }
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls.DATE, CallLog.Calls.DURATION},
                    CallLog.Calls.DATE + ">?", new String[]{String.valueOf(days.get(0).start)}, null);
            while (cur != null && cur.moveToNext()) {
                Day d = by.get(dayStart(cur.getLong(0)));
                if (d == null) continue;
                d.calls++;
                d.seconds += Math.max(0, cur.getLong(1));
            }
        } catch (Exception ignored) {
        } finally { if (cur != null) cur.close(); }
        return days;
    }

    /** The talk time of today alone, in seconds: what the little badge in the header shows. */
    static long todaySeconds(Context c) {
        long today = dayStart(System.currentTimeMillis());
        Cursor cur = null;
        long s = 0;
        try {
            cur = c.getContentResolver().query(CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls.DURATION},
                    CallLog.Calls.DATE + ">?", new String[]{String.valueOf(today)}, null);
            while (cur != null && cur.moveToNext()) s += Math.max(0, cur.getLong(0));
        } catch (Exception ignored) {
        } finally { if (cur != null) cur.close(); }
        return s;
    }

    static long totalSeconds(List<Day> days) {
        long s = 0;
        for (Day d : days) s += d.seconds;
        return s;
    }

    /** 1:07, the way the log writes a length. */
    static String length(long seconds) {
        if (seconds < 0) seconds = 0;
        long m = seconds / 60;
        long s = seconds % 60;
        return m + ":" + (s < 10 ? "0" : "") + s;
    }
}
