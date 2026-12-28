package com.r3.phone;

import android.Manifest;
import android.app.Activity;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.RingtoneManager;
import android.net.Uri;
import android.provider.ContactsContract;
import android.widget.Toast;

import com.r3.common.Loc;

/**
 * The ringtone of one person, reachable from the log itself.
 *
 * <p>Android already honours a contact's own ringtone, and the phone app writes the same field the
 * contacts app writes: {@code CUSTOM_RINGTONE}. So the tone set here rings the same way, through the
 * system, on silent or not, without the app playing anything of its own.</p>
 */
final class Tones {

    static final int REQUEST = 45;
    private static final int ASK_WRITE = 46;

    private Tones() {}

    /** Opens the phone's ringtone picker for this person, or says why it cannot. */
    static void pick(Activity a, String number) {
        if (a == null) return;
        ContactsCache.C c = ContactsCache.find(number);
        long id = c == null ? 0 : c.id;
        if (id <= 0) {
            Toast.makeText(a, Loc.t("Save the number in your contacts first"), Toast.LENGTH_SHORT).show();
            return;
        }
        if (a.checkSelfPermission(Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            try { a.requestPermissions(new String[]{Manifest.permission.WRITE_CONTACTS}, ASK_WRITE); } catch (Exception ignored) {}
            Toast.makeText(a, Loc.t("Allow contacts first, then try again"), Toast.LENGTH_SHORT).show();
            return;
        }
        Intent i = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true);
        String current = current(a, id);
        if (current != null && !current.isEmpty()) {
            i.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(current));
        }
        try {
            a.startActivityForResult(i, REQUEST);
        } catch (Exception e) {
            Toast.makeText(a, Loc.t("No ringtone picker on this phone"), Toast.LENGTH_SHORT).show();
        }
    }

    /** The tone saved on the contact, or null when it uses the phone's own. */
    static String current(Context c, long id) {
        Cursor cur = null;
        try {
            cur = c.getContentResolver().query(
                    ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id),
                    new String[]{ContactsContract.Contacts.CUSTOM_RINGTONE}, null, null, null);
            if (cur != null && cur.moveToFirst()) return cur.getString(0);
        } catch (Exception ignored) {
        } finally { if (cur != null) cur.close(); }
        return null;
    }

    /** Saves what the picker came back with; a null uri means back to the phone's default. */
    static void onResult(Activity a, String number, int result, Intent data) {
        if (a == null || result != Activity.RESULT_OK || data == null) return;
        ContactsCache.C c = ContactsCache.find(number);
        long id = c == null ? 0 : c.id;
        if (id <= 0) return;
        Uri u = data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
        try {
            ContentValues v = new ContentValues();
            v.put(ContactsContract.Contacts.CUSTOM_RINGTONE, u == null ? null : u.toString());
            a.getContentResolver().update(
                    ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id), v, null, null);
            Toast.makeText(a, u == null ? Loc.t("The default ringtone is back") : Loc.t("Ringtone saved"),
                    Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(a, Loc.t("Could not save ringtone"), Toast.LENGTH_SHORT).show();
        }
    }
}
