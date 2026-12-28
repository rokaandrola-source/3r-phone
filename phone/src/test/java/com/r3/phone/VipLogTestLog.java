package com.r3.phone;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.provider.CallLog;

/** A log with the number the VIP test marks. Test-only. */
public class VipLogTestLog extends ContentProvider {
    @Override public boolean onCreate() { return true; }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        MatrixCursor c = new MatrixCursor(new String[]{
                CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE,
                CallLog.Calls.DATE, CallLog.Calls.PHONE_ACCOUNT_ID});
        long now = System.currentTimeMillis();
        c.addRow(new Object[]{"01015599581", "Om Rakan", CallLog.Calls.OUTGOING_TYPE, now - 600000, null});
        c.addRow(new Object[]{"01274030343", "المغربي", CallLog.Calls.INCOMING_TYPE, now - 3600000, null});
        c.addRow(new Object[]{"01000000123", "مستورد", CallLog.Calls.MISSED_TYPE, now - 7200000, null});
        c.addRow(new Object[]{"01111111111", "سارة جمال", CallLog.Calls.MISSED_TYPE, now - 9000000, null});
        return c;
    }

    @Override public Cursor query(Uri uri, String[] p, android.os.Bundle q, android.os.CancellationSignal s) {
        return query(uri, p, (String) null, null, (String) null);
    }
    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues v) { return uri; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
