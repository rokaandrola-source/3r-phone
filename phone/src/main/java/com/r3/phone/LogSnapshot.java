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
 * The call log as it last looked, kept in a small file beside the app's own settings.
 *
 * <p>The log itself lives in the system's database, and asking it takes a query that finishes after
 * the first frame. Without a copy the list had nothing to draw for that moment and said «No calls»
 * at a person who has a hundred. This file is read on the opening thread - it is a few kilobytes of
 * plain text - so the rows are there in the first frame, and the real query then corrects them.</p>
 */
final class LogSnapshot {

    private static final String FILE = "recents.txt";
    private static final int KEEP = 200;

    private LogSnapshot() {}

    static void save(Context c, List<DialerActivity.Rec> list) {
        if (c == null || list == null) return;
        final Context app = c.getApplicationContext();
        final List<DialerActivity.Rec> rows = new ArrayList<>(list);
        new Thread(() -> {
            OutputStreamWriter w = null;
            try {
                File f = new File(app.getFilesDir(), FILE);
                File tmp = new File(app.getFilesDir(), FILE + ".tmp");
                w = new OutputStreamWriter(new FileOutputStream(tmp), "UTF-8");
                int n = 0;
                for (DialerActivity.Rec r : rows) {
                    if (r == null || r.number == null || r.number.isEmpty()) continue;
                    if (r.type == DialerActivity.TYPE_DAY || r.type == DialerActivity.TYPE_CONTACT) continue;
                    w.write(esc(r.number) + "\t" + esc(r.name == null ? "" : r.name) + "\t" + r.type + "\t"
                            + r.date + "\t" + r.count + "\t" + esc(r.acc == null ? "" : r.acc) + "\t"
                            + esc(r.photo == null ? "" : r.photo) + "\n");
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

    /** The last rows, newest first. Empty when there is no copy yet (a fresh install). */
    static List<DialerActivity.Rec> load(Context c) {
        List<DialerActivity.Rec> out = new ArrayList<>();
        if (c == null) return out;
        File f = new File(c.getApplicationContext().getFilesDir(), FILE);
        if (!f.exists()) return out;
        BufferedReader r = null;
        try {
            r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"), 8192);
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\t", -1);
                if (p.length < 5) continue;
                DialerActivity.Rec x = new DialerActivity.Rec();
                x.number = unesc(p[0]);
                x.name = unesc(p[1]);
                x.type = (int) num(p[2], 0);
                x.date = num(p[3], 0);
                x.count = (int) num(p[4], 1);
                x.acc = p.length > 5 ? unesc(p[5]) : null;
                x.photo = p.length > 6 ? unesc(p[6]) : null;
                x.digits = ContactsCache.digits(x.number);
                x.key = com.r3.common.G.key(x.number);
                if (x.number.isEmpty()) continue;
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
        return s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "");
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
