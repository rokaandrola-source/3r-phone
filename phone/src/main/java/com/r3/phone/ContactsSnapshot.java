package com.r3.phone;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.util.ArrayList;
import java.util.List;

/**
 * The address book as it last looked, kept in a small file beside the app's settings.
 *
 * <p>Reading the phone's contacts happens in the background and comes back after the first frame.
 * This copy is read on the opening thread, so the contacts page has its people on it at once and
 * never says «Loading contacts…» to someone who has three hundred.</p>
 */
final class ContactsSnapshot {

    private static final String FILE = "contacts.txt";
    private static final int KEEP = 400;

    private ContactsSnapshot() {}

    static void save(Context c, List<ContactsCache.C> list) {
        if (c == null || list == null) return;
        final Context app = c.getApplicationContext();
        final List<ContactsCache.C> rows = new ArrayList<>(list);
        new Thread(() -> {
            OutputStreamWriter w = null;
            try {
                File f = new File(app.getFilesDir(), FILE);
                File tmp = new File(app.getFilesDir(), FILE + ".tmp");
                w = new OutputStreamWriter(new FileOutputStream(tmp), "UTF-8");
                int n = 0;
                for (ContactsCache.C x : rows) {
                    if (x == null || x.number == null || x.number.isEmpty()) continue;
                    w.write(esc(x.name == null ? "" : x.name) + "\t" + esc(x.number) + "\t"
                            + esc(x.photo == null ? "" : x.photo) + "\t" + x.id + "\t"
                            + (x.starred ? 1 : 0) + "\t" + esc(x.lookup == null ? "" : x.lookup) + "\n");
                    if (++n >= KEEP) break;
                }
                w.close();
                w = null;
                if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f); }
            } catch (Exception ignored) {
            } finally {
                try { if (w != null) w.close(); } catch (Exception ignored) {}
            }
        }).start();
    }

    /** The people from the last read. Empty when there is no copy yet (a fresh install). */
    static List<ContactsCache.C> load(Context c) {
        List<ContactsCache.C> out = new ArrayList<>();
        if (c == null) return out;
        File f = new File(c.getApplicationContext().getFilesDir(), FILE);
        if (!f.exists()) return out;
        BufferedReader r = null;
        try {
            r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"), 8192);
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\t", -1);
                if (p.length < 4) continue;
                ContactsCache.C x = new ContactsCache.C();
                x.name = unesc(p[0]);
                x.number = unesc(p[1]);
                if (x.number.isEmpty()) continue;
                x.photo = p.length > 2 ? unesc(p[2]) : "";
                x.id = num(p[3], -1);
                x.starred = p.length > 4 && "1".equals(p[4]);
                x.lookup = p.length > 5 ? unesc(p[5]) : "";
                x.digits = ContactsCache.digits(x.number);
                x.t9 = ContactsCache.t9(x.name);
                x.words = x.t9.split(" ");
                out.add(x);
            }
        } catch (Exception ignored) {
        } finally {
            try { if (r != null) r.close(); } catch (Exception ignored) {}
        }
        return out;
    }

    private static long num(String s, long fallback) {
        try { return Long.parseLong(s.trim()); } catch (Exception e) { return fallback; }
    }

    private static String esc(String s) {
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", " ").replace("\r", "");
    }

    private static String unesc(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                b.append(n == 't' ? '\t' : n == 'n' ? '\n' : n);
            } else b.append(ch);
        }
        return b.toString();
    }
}
