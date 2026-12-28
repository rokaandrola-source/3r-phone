package com.r3.phone;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.widget.Toast;

import com.r3.common.Loc;

import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * The names on the phone and the call log, in one Excel file: two sheets, a header row each.
 *
 * <p>It is written to wherever the person points the phone's own file picker, so the file lands in
 * Downloads or in Drive by their choice and never inside the app. Reading is best effort: a missing
 * permission gives a sheet with the header and no rows, never a crash.</p>
 */
final class Export {

    static final int REQUEST = 44;

    private static final String MIME =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
    private static final int MAX_CALLS = 5000;

    private Export() {}

    static void start(Activity a) {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType(MIME)
                .putExtra(Intent.EXTRA_TITLE, "3r-phone.xlsx");
        try {
            a.startActivityForResult(i, REQUEST);
        } catch (Exception e) {
            Toast.makeText(a, Loc.t("No file picker on this phone"), Toast.LENGTH_SHORT).show();
        }
    }

    static void onResult(Activity a, int request, int result, Intent data) {
        if (request != REQUEST || result != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            OutputStream out = a.getContentResolver().openOutputStream(uri, "wt");
            Xlsx.write(out, build(a));
            out.close();
            Toast.makeText(a, Loc.t("The Excel file is ready"), Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(a, Loc.t("Could not write the file"), Toast.LENGTH_SHORT).show();
        }
    }

    static List<Xlsx.Sheet> build(Context c) {
        List<Xlsx.Sheet> sheets = new ArrayList<>();
        sheets.add(new Xlsx.Sheet(Loc.t("Names"), new String[]{Loc.t("Name"), Loc.t("Number")}, contacts(c)));
        sheets.add(new Xlsx.Sheet(Loc.t("Calls"),
                new String[]{Loc.t("Name"), Loc.t("Number"), Loc.t("Type"), Loc.t("Time"), Loc.t("Duration")},
                calls(c)));
        return sheets;
    }

    private static List<String[]> contacts(Context c) {
        List<String[]> rows = new ArrayList<>();
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                    new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                            ContactsContract.CommonDataKinds.Phone.NUMBER},
                    null, null, ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC");
            while (cur != null && cur.moveToNext()) {
                String name = cur.getString(0) == null ? "" : cur.getString(0).trim();
                String number = cur.getString(1) == null ? "" : cur.getString(1).trim();
                if (number.isEmpty()) continue;
                rows.add(new String[]{name, number});
            }
        } catch (Exception ignored) {
        } finally { if (cur != null) cur.close(); }
        return rows;
    }

    private static List<String[]> calls(Context c) {
        List<String[]> rows = new ArrayList<>();
        SimpleDateFormat when = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(CallLog.Calls.CONTENT_URI,
                    new String[]{CallLog.Calls.CACHED_NAME, CallLog.Calls.NUMBER, CallLog.Calls.TYPE,
                            CallLog.Calls.DATE, CallLog.Calls.DURATION},
                    null, null, CallLog.Calls.DATE + " DESC");
            while (cur != null && cur.moveToNext() && rows.size() < MAX_CALLS) {
                String name = cur.getString(0) == null ? "" : cur.getString(0).trim();
                String number = cur.getString(1) == null ? "" : cur.getString(1).trim();
                int type = cur.getInt(2);
                long date = cur.getLong(3);
                long seconds = cur.getLong(4);
                rows.add(new String[]{name, number, type(type), when.format(new Date(date)), length(seconds)});
            }
        } catch (Exception ignored) {
        } finally { if (cur != null) cur.close(); }
        return rows;
    }

    private static String type(int t) {
        switch (t) {
            case CallLog.Calls.INCOMING_TYPE: return Loc.t("Incoming");
            case CallLog.Calls.OUTGOING_TYPE: return Loc.t("Outgoing");
            case CallLog.Calls.MISSED_TYPE: return Loc.t("Missed");
            case CallLog.Calls.REJECTED_TYPE: return Loc.t("Rejected");
            case CallLog.Calls.BLOCKED_TYPE: return Loc.t("Blocked");
            case CallLog.Calls.VOICEMAIL_TYPE: return Loc.t("Voicemail");
            default: return Loc.t("Other");
        }
    }

    /** Minutes and seconds, the way the log shows them: 1:07, 0:12. */
    private static String length(long seconds) {
        if (seconds < 0) seconds = 0;
        return (seconds / 60) + ":" + (seconds % 60 < 10 ? "0" : "") + (seconds % 60);
    }
}
