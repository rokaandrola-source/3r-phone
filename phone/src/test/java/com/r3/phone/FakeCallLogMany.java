package com.r3.phone;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

/**
 * A call log long enough to scroll: ten days of calls, so the recents list has more rows than the
 * page can show and the glass pad has somewhere to travel to.
 */
public class FakeCallLogMany extends ContentProvider {
    public boolean onCreate() { return true; }

    private static final String[] NAMES = {"أبو ركان", "منى", "رانيا", "كريم", "سارة", "طارق", "هدى", "ياسر"};
    private static final String[] NUMS = {"01002846010", "01001112222", "01005554444", "01009998888",
            "01006665555", "01007773333", "01004442222", "01003331111"};

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        String[] cols = projection == null ? new String[]{
                android.provider.CallLog.Calls.NUMBER, android.provider.CallLog.Calls.CACHED_NAME,
                android.provider.CallLog.Calls.TYPE, android.provider.CallLog.Calls.DATE,
                android.provider.CallLog.Calls.DURATION, android.provider.CallLog.Calls.PHONE_ACCOUNT_ID}
                : projection;
        MatrixCursor c = new MatrixCursor(cols);
        long now = System.currentTimeMillis(), hour = 3600000L, day = 86400000L;
        int[] types = {android.provider.CallLog.Calls.INCOMING_TYPE, android.provider.CallLog.Calls.OUTGOING_TYPE,
                android.provider.CallLog.Calls.MISSED_TYPE};
        for (int i = 0; i < 34; i++) {
            int who = i % NAMES.length;
            long when = now - (i / 4) * day - (i % 4) * 2 * hour - hour;
            add(c, cols, NUMS[who], NAMES[who], types[i % 3], when, 20 + (i * 37) % 400, null);
        }
        return c;
    }

    private void add(MatrixCursor c, String[] cols, String number, String name, int type, long date,
                     long seconds, String account) {
        Object[] row = new Object[cols.length];
        for (int i = 0; i < cols.length; i++) {
            String k = cols[i];
            if (android.provider.CallLog.Calls.NUMBER.equals(k)) row[i] = number;
            else if (android.provider.CallLog.Calls.CACHED_NAME.equals(k)) row[i] = name;
            else if (android.provider.CallLog.Calls.TYPE.equals(k)) row[i] = type;
            else if (android.provider.CallLog.Calls.DATE.equals(k)) row[i] = date;
            else if (android.provider.CallLog.Calls.DURATION.equals(k)) row[i] = seconds;
            else if (android.provider.CallLog.Calls.PHONE_ACCOUNT_ID.equals(k)) row[i] = account;
            else if (android.provider.CallLog.Calls._ID.equals(k)) row[i] = (long) (Math.abs(date) % 100000);
            else row[i] = null;
        }
        c.addRow(row);
    }

    @Override public Cursor query(Uri uri, String[] projection, android.os.Bundle q, android.os.CancellationSignal s) {
        return query(uri, projection, (String) null, null, (String) null);
    }

    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues v) { return uri; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
