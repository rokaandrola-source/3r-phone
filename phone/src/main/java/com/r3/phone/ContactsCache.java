package com.r3.phone;

import android.content.Context;
import android.database.ContentObserver;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.util.LruCache;
import android.widget.ImageView;

import com.r3.common.G;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Loads the whole address book once in the background, then everything (search, smart dial, names) is in memory. */
public final class ContactsCache {
    public static class C {
        public String name, number, digits, t9, photo, lookup;
        public boolean starred;
        public long id;
        public String[] words;
    }

    public interface L { void done(); }

    /**
     * The people from the last read, on the opening thread, so the contacts page is never empty
     * while the real read is still running. Does nothing once a real read has happened.
     */
    static void prefill(Context c) {
        if (loaded || !all.isEmpty()) return;
        List<C> kept = ContactsSnapshot.load(c);
        if (kept.isEmpty()) return;
        for (C x : kept) {
            all.add(x);
            String k = com.r3.common.G.key(x.number);
            if (!byKey.containsKey(k)) byKey.put(k, x);
        }
    }

    public static final List<C> all = new ArrayList<>();
    private static final Map<String, C> byKey = new HashMap<>();
    public static volatile boolean loaded = false;
    private static boolean loading = false, watching = false;
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static final ExecutorService EX = Executors.newFixedThreadPool(2);
    private static final LruCache<String, Bitmap> PHOTOS = new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 16 / 1024)) { @Override protected int sizeOf(String k, Bitmap b) { return b.getByteCount() / 1024; } };

    private ContactsCache() {}

    public static void clearPhotos() { PHOTOS.evictAll(); }

    public static C find(String number) { return byKey.get(G.key(number)); }

    public static void load(Context ctx, L cb) {
        final Context app = ctx.getApplicationContext();
        if (loading) return;
        loading = true;
        EX.execute(() -> {
            List<C> list = new ArrayList<>();
            Map<String, C> map = new HashMap<>();
            Set<String> seen = new HashSet<>();
            Cursor c = null;
            try {
                c = app.getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                        new String[]{ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                                ContactsContract.CommonDataKinds.Phone.NUMBER,
                                ContactsContract.CommonDataKinds.Phone.PHOTO_URI,
                                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                                ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY, ContactsContract.Contacts.STARRED}, null, null, null);
                while (c != null && c.moveToNext()) {
                    String name = c.getString(0) == null ? "" : c.getString(0);
                    String num = c.getString(1) == null ? "" : c.getString(1);
                    String key = G.key(num);
                    if (key.isEmpty() || !seen.add(name + "|" + key)) continue;
                    C x = new C();
                    x.name = name;
                    x.number = num;
                    x.digits = digits(num);
                    x.t9 = t9(name);
                    x.words = x.t9.split(" ");
                    x.photo = c.getString(2);
                    x.id = c.getLong(3);
                    x.lookup = c.getString(4);
                    x.starred = c.getInt(5) == 1;
                    list.add(x);
                    if (!map.containsKey(key)) map.put(key, x);
                }
            } catch (Exception ignored) {
            } finally { if (c != null) c.close(); }
            Collections.sort(list, (a, b) -> a.name.compareToIgnoreCase(b.name));
            H.post(() -> {
                all.clear();
                all.addAll(list);
                byKey.clear();
                byKey.putAll(map);
                loaded = true;
                loading = false;
                ContactsSnapshot.save(app, list);   // the copy the next open draws from
                if (cb != null) cb.done();
            });
        });
        if (!watching) {
            watching = true;
            app.getContentResolver().registerContentObserver(ContactsContract.Contacts.CONTENT_URI, true,
                    new ContentObserver(H) {
                        @Override public void onChange(boolean s) { loading = false; load(app, cb); }
                    });
        }
    }

    public static String digits(String s) {
        StringBuilder d = new StringBuilder();
        for (int i = 0; i < s.length(); i++) { char ch = s.charAt(i); if (ch >= '0' && ch <= '9') d.append(ch); }
        return d.toString();
    }

    static String t9(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n.length(); i++) {
            char ch = n.charAt(i);
            if (ch >= 'a' && ch <= 'c') b.append('2');
            else if (ch <= 'f' && ch >= 'd') b.append('3');
            else if (ch >= 'g' && ch <= 'i') b.append('4');
            else if (ch >= 'j' && ch <= 'l') b.append('5');
            else if (ch >= 'm' && ch <= 'o') b.append('6');
            else if (ch >= 'p' && ch <= 's') b.append('7');
            else if (ch >= 't' && ch <= 'v') b.append('8');
            else if (ch >= 'w' && ch <= 'z') b.append('9');
            else if (ch == ' ') b.append(' ');
        }
        return b.toString().trim();
    }

    /** Name search: contains (any part of the name, in any word) OR digits in the number. */
    public static boolean matchName(C c, String qLower) {
        if (qLower.isEmpty()) return true;
        if (c.name.toLowerCase(Locale.ROOT).contains(qLower)) return true;
        return false;
    }

    /** Smart dial: digits matched against numbers and against the start of every name word. */
    public static List<C> smart(String q, int limit) {
        List<C> res = new ArrayList<>();
        if (q.isEmpty()) return res;
        for (C c : all) {
            boolean ok = c.digits.contains(q);
            if (!ok) for (String w : c.words) if (!w.isEmpty() && w.startsWith(q)) { ok = true; break; }
            if (!ok && c.t9.startsWith(q)) ok = true;
            if (ok) { res.add(c); if (res.size() >= limit) break; }
        }
        return res;
    }

    // ---------- lazy photo thumbnails ----------
    public static void photo(Context ctx, ImageView iv, String uri) {
        iv.setTag(uri);
        if (uri == null) { iv.setImageDrawable(null); return; }
        Bitmap b = PHOTOS.get(uri);
        if (b != null) { iv.setImageBitmap(b); return; }
        iv.setImageDrawable(null);
        final Context app = ctx.getApplicationContext();
        EX.execute(() -> {
            try {
                InputStream in = app.getContentResolver().openInputStream(Uri.parse(uri));
                Bitmap bm = BitmapFactory.decodeStream(in);
                if (in != null) in.close();
                if (bm != null) {
                    PHOTOS.put(uri, bm);
                    H.post(() -> { if (uri.equals(iv.getTag())) iv.setImageBitmap(bm); });
                }
            } catch (Exception ignored) {}
        });
    }
}
