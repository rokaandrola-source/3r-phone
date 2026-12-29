package com.r3.phone;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A call log with two lines in it, so every row has a line to name. It answers with exactly the
 * columns that were asked for: the app reads the duration at column 0 of its own one-column query,
 * and a fake that always answers with the same five columns hands it a phone number instead.
 */
public class FakeCallLogSims extends ContentProvider {
    public boolean onCreate() { return true; }

    private List<Map<String, Object>> rows() {
        long now = System.currentTimeMillis();
        List<Map<String, Object>> out = new ArrayList<>();
        out.add(row("01002846010", "Gom3a", android.provider.CallLog.Calls.INCOMING_TYPE, now - 300000, "5", 185));
        out.add(row("01001112222", "Mona", android.provider.CallLog.Calls.OUTGOING_TYPE, now - 1500000, "7", 92));
        out.add(row("01009998888", "", android.provider.CallLog.Calls.MISSED_TYPE, now - 4200000, "5", 0));
        out.add(row("01555667788", "Karim", android.provider.CallLog.Calls.OUTGOING_TYPE, now - 9000000, "7", 301));
        out.add(row("01002846010", "Gom3a", android.provider.CallLog.Calls.OUTGOING_TYPE, now - 95000000, "5", 240));
        return out;
    }

    private static Map<String, Object> row(String number, String name, int type, long date, String acc, long duration) {
        Map<String, Object> m = new HashMap<>();
        m.put(android.provider.CallLog.Calls.NUMBER, number);
        m.put(android.provider.CallLog.Calls.CACHED_NAME, name);
        m.put(android.provider.CallLog.Calls.TYPE, type);
        m.put(android.provider.CallLog.Calls.DATE, date);
        m.put(android.provider.CallLog.Calls.PHONE_ACCOUNT_ID, acc);
        m.put(android.provider.CallLog.Calls.DURATION, duration);
        return m;
    }

    private static final String[] ALL = {
            android.provider.CallLog.Calls.NUMBER, android.provider.CallLog.Calls.CACHED_NAME,
            android.provider.CallLog.Calls.TYPE, android.provider.CallLog.Calls.DATE,
            android.provider.CallLog.Calls.PHONE_ACCOUNT_ID, android.provider.CallLog.Calls.DURATION};

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        String[] cols = projection == null ? ALL : projection;
        MatrixCursor c = new MatrixCursor(cols);
        // The one selection the app makes is "date > today", and a fake that ignored it would say
        // the minutes of the whole log when the badge is meant to say the minutes of today.
        long since = Long.MIN_VALUE;
        if (selection != null && selection.contains(android.provider.CallLog.Calls.DATE) && args != null && args.length > 0) {
            try { since = Long.parseLong(args[0]); } catch (Exception ignored) {}
        }
        for (Map<String, Object> r : rows()) {
            if (since != Long.MIN_VALUE && ((Long) r.get(android.provider.CallLog.Calls.DATE)) < since) continue;
            Object[] vals = new Object[cols.length];
            for (int i = 0; i < cols.length; i++) vals[i] = r.get(cols[i]);
            c.addRow(vals);
        }
        return c;
    }

    @Override public Cursor query(Uri uri, String[] projection, android.os.Bundle q, android.os.CancellationSignal s) {
        return query(uri, projection, (String) null, null, (String) null);
    }

    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues v) { return uri; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
