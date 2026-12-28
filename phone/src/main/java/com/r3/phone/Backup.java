package com.r3.phone;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.widget.Toast;

import com.r3.common.Loc;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * The settings the person actually chose — the look, the call screen, the blocked numbers — written
 * to a file they pick, and read back on another phone. No permission: the file picker does the work.
 */
final class Backup {

    static final int EXPORT = 41, IMPORT = 42;

    /** What a backup carries. Everything here is a choice, never anything private about calls. */
    private static final List<String> KEYS = Arrays.asList(
            "theme", "accent", "wall", "lang",
            "photoIn", "photoOut", "photoBlur", "vibConnect", "proximity", "hideNumbers",
            "boxes", "inStyle", "thumb", "thumbY", "capsule", "mergeLog", "askSim", "simBadge",
            "screenBlocked", "screenSpam", "blocked", "remindOn", "remindMin", "readOtp", "blockedPrefixes", "privateNumbers", "privatePin", "noteAfter", "carAuto", "sosOn", "sosNumber", "sosName");

    private Backup() {}

    static void export(Activity a) {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("application/json")
                .putExtra(Intent.EXTRA_TITLE, "3r-phone-settings.json");
        try {
            a.startActivityForResult(i, EXPORT);
        } catch (Exception e) {
            Toast.makeText(a, Loc.t("No file picker on this phone"), Toast.LENGTH_SHORT).show();
        }
    }

    static void restore(Activity a) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT)
                .addCategory(Intent.CATEGORY_OPENABLE)
                .setType("*/*");
        try {
            a.startActivityForResult(i, IMPORT);
        } catch (Exception e) {
            Toast.makeText(a, Loc.t("No file picker on this phone"), Toast.LENGTH_SHORT).show();
        }
    }

    /** Called from the settings screen when the picker comes back. */
    static void onResult(Activity a, int request, int result, Intent data) {
        if (result != Activity.RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (request == EXPORT) {
            try {
                OutputStream out = a.getContentResolver().openOutputStream(uri, "wt");
                out.write(snapshot(a).toString(2).getBytes("UTF-8"));
                out.close();
                Toast.makeText(a, Loc.t("Settings saved"), Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                Toast.makeText(a, Loc.t("Could not write the file"), Toast.LENGTH_SHORT).show();
            }
        } else if (request == IMPORT) {
            try {
                InputStream in = a.getContentResolver().openInputStream(uri);
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[4096];
                int n;
                while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
                in.close();
                int applied = apply(a, new JSONObject(bo.toString("UTF-8")));
                Toast.makeText(a, applied > 0 ? Loc.t("Settings restored") : Loc.t("This file has no settings in it"),
                        Toast.LENGTH_SHORT).show();
                if (applied > 0) a.recreate();
            } catch (Exception e) {
                Toast.makeText(a, Loc.t("Could not read the file"), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private static JSONObject snapshot(Context c) {
        JSONObject o = new JSONObject();
        SharedPreferences sp = T.sp(c);
        for (Map.Entry<String, ?> e : sp.getAll().entrySet()) {
            if (!KEYS.contains(e.getKey())) continue;
            try { o.put(e.getKey(), e.getValue()); } catch (Exception ignored) {}
        }
        return o;
    }

    private static int apply(Context c, JSONObject o) {
        SharedPreferences.Editor ed = T.sp(c).edit();
        int n = 0;
        for (String k : KEYS) {
            if (!o.has(k)) continue;
            Object v = o.opt(k);
            if (v instanceof Boolean) ed.putBoolean(k, (Boolean) v);
            else if (v instanceof Integer) ed.putInt(k, (Integer) v);
            else if (v instanceof Number) ed.putInt(k, ((Number) v).intValue());
            else if (v != null) ed.putString(k, String.valueOf(v));
            else continue;
            n++;
        }
        ed.apply();
        return n;
    }
}
