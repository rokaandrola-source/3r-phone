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

    static void call(Activity a, String number) { call(a, number, null); }

    /**
     * Places a call, and runs {@code done} once the press has actually been dealt with: right after
     * the call is placed, or after the person closes the line chooser. The redial button used to
     * finish its screen immediately, which closed the chooser with it, so the press looked dead.
     */
    static void call(Activity a, String number, Runnable done) {
        if (number == null || number.trim().isEmpty()) { if (done != null) done.run(); return; }
        MissedCalls.clearFor(a, number);          // calling back is answering the notice
        if (a.checkSelfPermission(android.Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            a.requestPermissions(new String[]{android.Manifest.permission.CALL_PHONE}, 2);
            return;
        }
        try {
            TelecomManager tm = a.getSystemService(TelecomManager.class);
            List<PhoneAccountHandle> acc = null;
            try { acc = tm.getCallCapablePhoneAccounts(); } catch (Exception ignored) {}
            if (needsChoice(T.sp(a).getBoolean("askSim", false), acc == null ? 0 : acc.size())) {
                final List<PhoneAccountHandle> list = acc;
                String[] labels = new String[list.size()];
                for (int i = 0; i < labels.length; i++) {
                    PhoneAccount pa = tm.getPhoneAccount(list.get(i));
                    labels[i] = pa != null && pa.getLabel() != null ? pa.getLabel().toString() : com.r3.common.Loc.t("SIM ") + (i + 1);
                }
                dismissChooser();                       // one chooser at a time, never a stack of them
                final Runnable after = once(done);
                final AlertDialog d = new AlertDialog.Builder(a)
                        .setTitle(com.r3.common.Loc.t("Call with"))
                        .setItems(labels, (dlg, w) -> { chooser = null; place(a, tm, number, list.get(w)); if (after != null) after.run(); })
                        .setOnCancelListener(dlg -> { chooser = null; if (after != null) after.run(); })
                        .setOnDismissListener(dlg -> { chooser = null; if (after != null) after.run(); })
                        .create();
                chooser = d;
                d.show();
                return;
            }
            place(a, tm, number, null);
            if (done != null) done.run();
        } catch (Exception e) {
            Toast.makeText(a, com.r3.common.Loc.t("Cannot place call"), Toast.LENGTH_SHORT).show();
            if (done != null) done.run();
        }
    }

    /**
     * Asks which line to use and hands the answer back. {@code onPick} gets the chosen account, or
     * null when there is nothing to choose. It always runs exactly once.
     */
    static void chooseLine(Activity a, java.util.function.Consumer<PhoneAccountHandle> onPick) {
        final Runnable[] never = {null};
        try {
            TelecomManager tm = a.getSystemService(TelecomManager.class);
            List<PhoneAccountHandle> acc = null;
            try { acc = tm.getCallCapablePhoneAccounts(); } catch (Exception ignored) {}
            if (!needsChoice(T.sp(a).getBoolean("askSim", false), acc == null ? 0 : acc.size())) {
                onPick.accept(acc != null && acc.size() == 1 ? acc.get(0) : null);
                return;
            }
            final List<PhoneAccountHandle> list = acc;
            String[] labels = new String[list.size()];
            for (int i = 0; i < labels.length; i++) {
                PhoneAccount pa = tm.getPhoneAccount(list.get(i));
                labels[i] = pa != null && pa.getLabel() != null ? pa.getLabel().toString() : com.r3.common.Loc.t("SIM ") + (i + 1);
            }
            dismissChooser();
            final java.util.concurrent.atomic.AtomicBoolean used = new java.util.concurrent.atomic.AtomicBoolean(false);
            final java.util.function.Consumer<PhoneAccountHandle> once = h -> {
                if (!used.compareAndSet(false, true)) return;
                chooser = null;
                onPick.accept(h);
            };
            AlertDialog d = new AlertDialog.Builder(a)
                    .setTitle(com.r3.common.Loc.t("Call with"))
                    .setItems(labels, (dlg, w) -> once.accept(list.get(w)))
                    .setOnCancelListener(dlg -> once.accept(null))
                    .setOnDismissListener(dlg -> once.accept(null))
                    .create();
            chooser = d;
            d.show();
        } catch (Exception e) {
            onPick.accept(null);
        }
    }

    /**
     * Remembers the line a call is running on. The auto redial keeps to the line the call started
     * from, so it never has to ask again in the middle of a set of tries.
     */
    static void remember(Context c, android.telecom.Call call) {
        try {
            PhoneAccountHandle h = call.getDetails().getAccountHandle();
            if (h == null) return;
            T.sp(c).edit().putString("last_acc_id", h.getId())
                    .putString("last_acc_comp", h.getComponentName() == null ? "" : h.getComponentName().flattenToString())
                    .apply();
        } catch (Exception ignored) {}
    }

    /** The line the last call used, or null when this phone has never placed one. */
    static PhoneAccountHandle lastLine(Context c) {
        String id = T.sp(c).getString("last_acc_id", "");
        String comp = T.sp(c).getString("last_acc_comp", "");
        if (id == null || id.isEmpty()) return null;
        try {
            android.content.ComponentName cn = comp == null || comp.isEmpty() ? null : android.content.ComponentName.unflattenFromString(comp);
            TelecomManager tm = (TelecomManager) c.getSystemService(Context.TELECOM_SERVICE);
            for (PhoneAccountHandle h : tm.getCallCapablePhoneAccounts())
                if (id.equals(h.getId()) && (cn == null || cn.equals(h.getComponentName()))) return h;
        } catch (Exception ignored) {}
        return null;
    }

    /** Places a call on a specific line, from a context that is not a screen (the retry timer). */
    static boolean placeOn(Context c, String number, PhoneAccountHandle h) {
        if (number == null || number.trim().isEmpty()) return false;
        if (c.checkSelfPermission(android.Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) return false;
        try {
            TelecomManager tm = (TelecomManager) c.getSystemService(Context.TELECOM_SERVICE);
            if (tm == null) return false;
            Bundle b = new Bundle();
            if (h != null) b.putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, h);
            tm.placeCall(Uri.fromParts("tel", number, null), b);
            return true;
        } catch (Exception e) { return false; }
    }

    /** Two lines and the person asked to choose: the call cannot be placed until they pick one. */
    static boolean needsChoice(boolean askSim, int accounts) { return askSim && accounts > 1; }

    /** Runs the follow-up exactly once, whichever way the chooser is closed. */
    static Runnable once(Runnable r) {
        if (r == null) return null;
        final boolean[] used = {false};
        return () -> { if (used[0]) return; used[0] = true; r.run(); };
    }

    private static AlertDialog chooser;

    static boolean chooserShowing() { return chooser != null && chooser.isShowing(); }

    static void dismissChooser() {
        try { if (chooser != null && chooser.isShowing()) chooser.dismiss(); } catch (Exception ignored) {}
        chooser = null;
    }

    /** Places a call from a context that is not a screen (the auto-redial timer). */
    static boolean call(Context c, String number) {
        if (number == null || number.trim().isEmpty()) return false;
        if (c.checkSelfPermission(android.Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) return false;
        try {
            TelecomManager tm = (TelecomManager) c.getSystemService(Context.TELECOM_SERVICE);
            if (tm == null) return false;
            // A retry must never place an ambiguous call: with two lines and "ask which SIM" on,
            // only the person can pick, so the retry stops instead of nagging with a chooser.
            List<PhoneAccountHandle> acc = null;
            try { acc = tm.getCallCapablePhoneAccounts(); } catch (Exception ignored) {}
            if (acc != null && acc.size() > 1 && T.sp(c).getBoolean("askSim", false)) return false;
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

    /**
     * Opens the chat with a number in WhatsApp itself, then WhatsApp Business, then the wa.me link.
     * One path for the call screen's WhatsApp button and the one on a missed row in the log.
     */
    static void whatsapp(android.content.Context c, String number) {
        String to = DialerActivity.intl(number);
        if (to.isEmpty()) return;
        for (String pkg : new String[]{"com.whatsapp", "com.whatsapp.w4b"}) {
            try {
                c.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("whatsapp://send?phone=" + to)).setPackage(pkg)
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
                return;
            } catch (Exception ignored) { }
        }
        try {
            c.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                    android.net.Uri.parse("https://wa.me/" + to))
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (Exception ignored) { }
    }

    static void sms(Activity a, String number) {
        try { a.startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse(com.r3.common.Loc.t("smsto:") + number))); }
        catch (Exception e) { Toast.makeText(a, com.r3.common.Loc.t("No messages app"), Toast.LENGTH_SHORT).show(); }
    }
}
