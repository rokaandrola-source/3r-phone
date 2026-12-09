package com.r3.phone;

import com.r3.common.Loc;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.telecom.PhoneAccount;
import android.telecom.PhoneAccountHandle;
import android.telecom.TelecomManager;
import android.widget.Toast;

import java.util.List;

final class Dial {
    private Dial() {}

    static void call(Activity a, String number) {
        if (number == null || number.trim().isEmpty()) return;
        if (a.checkSelfPermission(android.Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(new String[]{android.Manifest.permission.CALL_PHONE}, 2);
            return;
        }
        try {
            TelecomManager tm = a.getSystemService(TelecomManager.class);
            List<PhoneAccountHandle> acc = null;
            try { acc = tm.getCallCapablePhoneAccounts(); } catch (Exception ignored) {}
            if (acc != null && acc.size() > 1 && T.sp(a).getBoolean("askSim", false)) {
                final List<PhoneAccountHandle> list = acc;
                String[] labels = new String[list.size()];
                for (int i = 0; i < labels.length; i++) {
                    PhoneAccount pa = tm.getPhoneAccount(list.get(i));
                    labels[i] = pa != null && pa.getLabel() != null ? pa.getLabel().toString() : com.r3.common.Loc.t("SIM ") + (i + 1);
                }
                new AlertDialog.Builder(a).setTitle(com.r3.common.Loc.t("Call with")).setItems(labels, (d, w) -> place(a, tm, number, list.get(w))).show();
                return;
            }
            place(a, tm, number, null);
        } catch (Exception e) {
            Toast.makeText(a, com.r3.common.Loc.t("Cannot place call"), Toast.LENGTH_SHORT).show();
        }
    }

    /** Places a call from a context that is not a screen (the auto-redial timer). */
    static boolean call(Context c, String number) {
        if (number == null || number.trim().isEmpty()) return false;
        if (c.checkSelfPermission(android.Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) return false;
        try {
            TelecomManager tm = (TelecomManager) c.getSystemService(Context.TELECOM_SERVICE);
            if (tm == null) return false;
            tm.placeCall(Uri.fromParts("tel", number, null), new Bundle());
            return true;
        } catch (Exception e) { return false; }
    }

    private static void place(Activity a, TelecomManager tm, String number, PhoneAccountHandle h) {
        try {
            Bundle b = new Bundle();
            if (h != null) b.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, h);
            tm.placeCall(Uri.fromParts("tel", number, null), b);
        } catch (Exception e) {
            Toast.makeText(a, com.r3.common.Loc.t("Cannot place call"), Toast.LENGTH_SHORT).show();
        }
    }

    static void sms(Activity a, String number) {
        try { a.startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse(com.r3.common.Loc.t("smsto:") + number))); }
        catch (Exception e) { Toast.makeText(a, com.r3.common.Loc.t("No messages app"), Toast.LENGTH_SHORT).show(); }
    }
}
