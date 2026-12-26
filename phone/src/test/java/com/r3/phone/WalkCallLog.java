package com.r3.phone;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.provider.CallLog;

/** A made-up call log for the walkthrough renders: the same fake number, three calls. Test-only. */
public class WalkCallLog extends ContentProvider {

    @Override public boolean onCreate() { return true; }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        MatrixCursor c = new MatrixCursor(new String[]{
                CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE,
                CallLog.Calls.DATE, CallLog.Calls.PHONE_ACCOUNT_ID});
        long now = System.currentTimeMillis();
        c.addRow(new Object[]{"01000000000", "محمد جميل", CallLog.Calls.INCOMING_TYPE, now - 5 * 60 * 1000L, "sim1"});
        c.addRow(new Object[]{"01111111111", "محمد جميل", CallLog.Calls.OUTGOING_TYPE, now - 40 * 60 * 1000L, "sim2"});
        c.addRow(new Object[]{"01222222222", "محمد جميل", CallLog.Calls.MISSED_TYPE, now - 3 * 3600 * 1000L, "sim1"});
        return c;
    }

    @Override public String getType(Uri uri) { return null; }
    @Override public Uri insert(Uri uri, ContentValues v) { return null; }
    @Override public int delete(Uri uri, String s, String[] a) { return 0; }
    @Override public int update(Uri uri, ContentValues v, String s, String[] a) { return 0; }
}
