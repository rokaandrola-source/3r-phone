package com.r3.phone;

import android.content.Context;
import android.database.Cursor;
import android.provider.CallLog;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.Calendar;

/** How long the two of them talked this month: real talk time, missed calls and ringing left out. */
final class TalkTime {

    private TalkTime() {}

    static long monthStart() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.DAY_OF_MONTH, 1);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    static long secondsThisMonth(Context c, String number) {
        if (number == null || number.isEmpty()) return 0;
        String key = G.key(number);
        long total = 0;
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls.NUMBER, CallLog.Calls.DURATION, CallLog.Calls.TYPE},
                    CallLog.Calls.DATE + ">?", new String[]{String.valueOf(monthStart())}, null);
            while (cur != null && cur.moveToNext()) {
                String n = cur.getString(0);
                if (n == null || !G.key(n).equals(key)) continue;
                if (cur.getInt(2) == CallLog.Calls.MISSED_TYPE) continue;
                total += Math.max(0, cur.getLong(1));
            }
        } catch (Exception ignored) {
        } finally {
            if (cur != null) cur.close();
        }
        return total;
    }

    /** «50 دقيقة», «ساعتين و15 دقيقة», or a plain sentence when there were no calls. */
    static String text(long seconds) {
        if (seconds <= 0) return Loc.t("No calls this month");
        long m = seconds / 60;
        if (m < 1) return Loc.t("Less than a minute");
        if (m < 60) return m + " " + Loc.t("min");
        long h = m / 60, r = m % 60;
        String hs = h == 1 ? Loc.t("an hour") : (h == 2 ? Loc.t("two hours") : h + " " + Loc.t("hours"));
        return r == 0 ? hs : hs + " " + Loc.t("and") + " " + r + " " + Loc.t("min");
    }
}
