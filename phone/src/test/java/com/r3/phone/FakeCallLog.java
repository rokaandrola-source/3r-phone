package com.r3.phone;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;

/** A stand-in call log, so the recents list has real rows in a test. */
public class FakeCallLog extends ContentProvider {
    public boolean onCreate() { return true; }

    @Override public Cursor query(Uri uri, String[] projection, String selection, String[] args, String sort) {
        MatrixCursor c = new MatrixCursor(new String[]{
                android.provider.CallLog.Calls.NUMBER, android.provider.CallLog.Calls.CACHED_NAME,
                android.provider.CallLog.Calls.TYPE, android.provider.CallLog.Calls.DATE,
                android.provider.CallLog.Calls.PHONE_ACCOUNT_ID});
        long now = System.currentTimeMillis();
        c.addRow(new Object[]{"01002846010", "أبو ركان", android.provider.CallLog.Calls.INCOMING_TYPE, now - 600000, null});
        c.addRow(new Object[]{"01001112222", "منى", android.provider.CallLog.Calls.OUTGOING_TYPE, now - 3600000, null});
        c.addRow(new Object[]{"01009998888", "", android.provider.CallLog.Calls.MISSED_TYPE, now - 7200000, null});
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
