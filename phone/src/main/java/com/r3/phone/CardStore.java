package com.r3.phone;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.telephony.TelephonyManager;

import com.r3.common.Loc;

import org.json.JSONArray;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Everything he put on his card: the name, the number under it, a photo, a cover, and any number
 * of other numbers or links for other platforms. Nothing leaves the phone.
 */
final class CardStore {
    static final String K_NAME = "cardName", K_NUMBER = "cardNumber",
            K_PHOTO = "cardPhoto", K_COVER = "cardCover", K_ROWS = "cardRows",
            K_PHOTO_URL = "cardPhotoUrl";

    /** The platforms offered, in this order; "number" and "link" cover anything not listed. */
    static final String[] KEYS = {"whatsapp", "facebook", "telegram", "instagram", "linkedin",
            "x", "tiktok", "snapchat", "number", "link"};

    String name = "", number = "", photo = "", cover = "";
    /** Where the small copy of the photo lives on the page; empty until it has been uploaded. */
    String photoUrl = "";
    final List<String[]> rows = new ArrayList<>();   // {platform key, what he wrote}

    static CardStore load(Context c) {
        SharedPreferences sp = T.sp(c);
        CardStore d = new CardStore();
        d.name = sp.getString(K_NAME, "");
        d.number = sp.getString(K_NUMBER, "");
        if (d.number.isEmpty()) d.number = line1(c);
        d.photo = sp.getString(K_PHOTO, "");
        d.cover = sp.getString(K_COVER, "");
        d.photoUrl = sp.getString(K_PHOTO_URL, "");
        try {
            JSONArray a = new JSONArray(sp.getString(K_ROWS, "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONArray r = a.getJSONArray(i);
                d.rows.add(new String[]{r.getString(0), r.getString(1)});
            }
        } catch (Exception ignored) {}
        return d;
    }

    void save(Context c) {
        JSONArray a = new JSONArray();
        for (String[] r : rows) {
            if (r[1] == null || r[1].trim().isEmpty()) continue;
            JSONArray x = new JSONArray();
            x.put(r[0]);
            x.put(r[1].trim());
            a.put(x);
        }
        T.sp(c).edit().putString(K_NAME, name).putString(K_NUMBER, number)
                .putString(K_PHOTO, photo).putString(K_COVER, cover)
                .putString(K_PHOTO_URL, photoUrl)
                .putString(K_ROWS, a.toString()).apply();
    }

    /** The phone's own number when the SIM knows it; often it does not, and the field stays empty. */
    static String line1(Context c) {
        try {
            TelephonyManager tm = (TelephonyManager) c.getSystemService(Context.TELEPHONY_SERVICE);
            String n = tm == null ? null : tm.getLine1Number();
            return n == null ? "" : n.trim();
        } catch (Exception e) {
            return "";
        }
    }

    /** The name of a platform as it is written on the card. */
    static String label(String key) {
        if ("whatsapp".equals(key)) return Loc.t("WhatsApp");
        if ("facebook".equals(key)) return Loc.t("Facebook");
        if ("telegram".equals(key)) return Loc.t("Telegram");
        if ("instagram".equals(key)) return Loc.t("Instagram");
        if ("linkedin".equals(key)) return Loc.t("LinkedIn");
        if ("x".equals(key)) return "X";
        if ("tiktok".equals(key)) return "TikTok";
        if ("snapchat".equals(key)) return "Snapchat";
        if ("number".equals(key)) return Loc.t("Another number");
        return Loc.t("Link");
    }

    /**
     * What he wrote, as an address a scanner can follow. "https://" is left off: every scanner fills
     * it in, and the square has a hard size limit it has to stay inside.
     */
    static String link(String key, String v) {
        String s = v == null ? "" : v.trim();
        if (s.contains("://")) s = s.substring(s.indexOf("://") + 3);
        if ("whatsapp".equals(key)) {
            String digits = s.replaceAll("[^0-9]", "");
            if (!digits.isEmpty()) return "wa.me/" + digits;
        }
        if (s.contains(".")) return s;                       // he typed a whole address
        String h = s.startsWith("@") ? s.substring(1) : s;
        if (h.isEmpty()) return s;
        if ("telegram".equals(key)) return "t.me/" + h;
        if ("instagram".equals(key)) return "instagram.com/" + h;
        if ("facebook".equals(key)) return "facebook.com/" + h;
        if ("linkedin".equals(key)) return "linkedin.com/in/" + h;
        if ("x".equals(key)) return "x.com/" + h;
        if ("tiktok".equals(key)) return "tiktok.com/@" + h;
        if ("snapchat".equals(key)) return "snapchat.com/add/" + h;
        return s;
    }

    /** The card as a contact: what lands in their phone, and what the square carries. */
    String vcard() { return vcard(rows.size()); }

    private String vcard(int keep) {
        StringBuilder b = new StringBuilder();
        b.append("BEGIN:VCARD\nVERSION:3.0\nFN:").append(name.isEmpty() ? "3R Phone" : name).append('\n');
        if (!number.isEmpty()) b.append("TEL;TYPE=CELL:").append(number).append('\n');
        int n = 0;
        for (String[] r : rows) {
            if (n >= keep) break;
            String v = r[1] == null ? "" : r[1].trim();
            if (v.isEmpty()) continue;
            if ("number".equals(r[0])) b.append("TEL;TYPE=CELL:").append(v).append('\n');
            else b.append("URL:").append(link(r[0], v)).append('\n');
            n++;
        }
        b.append("END:VCARD");
        return b.toString();
    }

    /** How many of his rows the square can hold; a vCard has a hard ceiling and the code is small. */
    int rowsInCode() {
        int filled = 0;
        for (String[] r : rows) if (r[1] != null && !r[1].trim().isEmpty()) filled++;
        for (int keep = filled; keep >= 0; keep--) {
            if (Qr.encode(vcard(keep)) != null) return keep;
        }
        return 0;
    }

    /** The text the square carries: the card page when it is live, otherwise the contact itself. */
    String qrText() {
        if (CardPage.live()) {
            String u = CardPage.url(this);
            if (Qr.encode(u) != null) return u;
        }
        return vcard(rowsInCode());
    }

    int filledRows() {
        int n = 0;
        for (String[] r : rows) if (r[1] != null && !r[1].trim().isEmpty()) n++;
        return n;
    }

    /**
     * Writes the photo small enough to live on the page: 320px at most and under 40 KB. Quality
     * comes down first, then the picture itself, and it never writes a file over the cap.
     */
    private static boolean shrink(File f, Bitmap b) {
        int px = PHOTO_PX;
        Bitmap cur = b;
        try {
            for (int round = 0; round < 6; round++) {
                for (int q = 85; q >= 40; q -= 15) {
                    java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
                    cur.compress(Bitmap.CompressFormat.JPEG, q, buf);
                    if (buf.size() <= PHOTO_MAX_BYTES) {
                        java.io.FileOutputStream out = new java.io.FileOutputStream(f);
                        out.write(buf.toByteArray());
                        out.close();
                        return true;
                    }
                }
                px = Math.round(px * 0.8f);
                cur = Bitmap.createScaledBitmap(b, px, Math.max(1, Math.round(b.getHeight() * px / (float) b.getWidth())), true);
            }
        } catch (Exception e) {
            return false;
        }
        return false;
    }

    // ---------- pictures ----------

    /** The photo, at the size the card draws it; null when there is none or it will not open. */
    Bitmap photoBitmap() { return picture(photo, 480); }

    Bitmap coverBitmap() { return picture(cover, 1080); }

    private Bitmap picture(String path, int max) {
        if (path == null || path.isEmpty()) return null;
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, o);
            int s = 1;
            while (o.outWidth / s > max || o.outHeight / s > max) s *= 2;
            BitmapFactory.Options d = new BitmapFactory.Options();
            d.inSampleSize = s;
            return BitmapFactory.decodeFile(path, d);
        } catch (Exception e) {
            return null;
        }
    }

    /** The photo that goes on the page: 320px on its longest side and under 40 KB, always. */
    static final int PHOTO_PX = 320;
    static final int PHOTO_MAX_BYTES = 40 * 1024;

    /** Copies a picked picture into the app's own folder, so the card survives the picker. */
    static String keep(Context c, android.net.Uri uri, String as) {
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            java.io.InputStream in = c.getContentResolver().openInputStream(uri);
            BitmapFactory.decodeStream(in, null, o);
            if (in != null) in.close();
            int max = "cover".equals(as) ? 1440 : PHOTO_PX;
            int s = 1;
            while (o.outWidth / s > max || o.outHeight / s > max) s *= 2;
            BitmapFactory.Options d = new BitmapFactory.Options();
            d.inSampleSize = s;
            java.io.InputStream in2 = c.getContentResolver().openInputStream(uri);
            Bitmap b = BitmapFactory.decodeStream(in2, null, d);
            if (in2 != null) in2.close();
            if (b == null) return "";
            File dir = new File(c.getFilesDir(), "card");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, as + ".jpg");
            if ("cover".equals(as)) {
                java.io.FileOutputStream out = new java.io.FileOutputStream(f);
                b.compress(Bitmap.CompressFormat.JPEG, 88, out);
                out.close();
                return f.getAbsolutePath();
            }
            return shrink(f, b) ? f.getAbsolutePath() : "";
        } catch (Exception e) {
            return "";
        }
    }
}
