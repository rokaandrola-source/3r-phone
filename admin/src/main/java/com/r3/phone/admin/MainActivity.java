package com.r3.phone.admin;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.Theme;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 3R Admin: the control panel. Nothing here places or handles calls — it only reads the numbers,
 * edits the supporters list and publishes the config every phone pulls on launch.
 */
public class MainActivity extends Activity {
    private static final int PICK_THEME = 41;

    private SharedPreferences sp;
    private String key = "";
    private LinearLayout content;
    private LinearLayout bar;
    private TextView headTitle;
    private int tab = 0;

    private String statsJson = null;
    private String supportersJson = null;
    private Theme uploaded = null;
    private String uploadedName = "";

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        sp = getSharedPreferences("admin", 0);
        key = sp.getString("key", "");
        A.theme = loadTheme();
        A.resetFonts();
        setContentView(frame());
        drawBar();
        if (key.isEmpty()) showPin(); else loadStats();
    }

    // ---------- shell ----------

    private View frame() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(A.theme.background);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.VERTICAL);
        int ph = A.dp(this, 20);
        head.setPadding(ph, A.dp(this, 18), ph, A.dp(this, 6));
        LinearLayout titleRow = A.row(this);
        headTitle = A.tv(this, "لوحة تحكم 3R", 24, A.theme.text, true);
        titleRow.addView(headTitle, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView gear = A.tv(this, "\u2699", 22, A.theme.accent, false);
        int gp = A.dp(this, 12);
        gear.setPadding(gp, gp, gp, gp);
        gear.setBackground(A.round(this, A.theme.surface, 22, A.theme.border, A.theme.borderWidth));
        gear.setOnClickListener(v -> showSettings());
        titleRow.addView(gear);
        head.addView(titleRow);
        TextView s = A.tv(this, "كل حاجة في التطبيق من هنا", 13, A.theme.textMuted, false);
        head.addView(s);
        root.addView(head);

        ScrollView sc = new ScrollView(this);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(ph, A.dp(this, 8), ph, A.dp(this, 16));
        sc.addView(content);
        root.addView(sc, new LinearLayout.LayoutParams(-1, 0, 1f));

        bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setBackgroundColor(A.theme.surface);
        bar.setElevation(A.dp(this, 6));
        bar.setPadding(0, A.dp(this, 10), 0, A.dp(this, 12));
        root.addView(bar);

        // Android 15+ draws edge to edge, so the app pads itself around the system bars.
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            android.graphics.Insets b = ins.getInsets(android.view.WindowInsets.Type.systemBars()
                    | android.view.WindowInsets.Type.displayCutout());
            v.setPadding(0, b.top, 0, b.bottom);
            return ins;
        });
        return root;
    }

    private void drawBar() {
        bar.removeAllViews();
        String[] names = {"تحكم", "مظهر", "نشر", "داعمين"};
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            TextView t = A.tv(this, names[i], 13, i == tab ? A.theme.accent : A.theme.textMuted, i == tab);
            t.setGravity(Gravity.CENTER);
            t.setOnClickListener(v -> select(idx));
            bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        }
    }

    private void select(int i) {
        tab = i;
        if (headTitle != null) {
            String[] titles = {"لوحة تحكم 3R", "المظهر", "النشر", "الداعمين"};
            headTitle.setText(titles[Math.max(0, Math.min(titles.length - 1, i))]);
        }
        drawBar();
        if (i == 0) loadStats();
        else if (i == 1) showTheme();
        else if (i == 2) showPublish();
        else loadSupporters();
    }

    private void clear() { content.removeAllViews(); }

    // ---------- PIN ----------

    private void showPin() {
        clear();
        LinearLayout c = A.card(this);
        c.addView(A.label(this, "مفتاح الأدمن"));
        EditText e = A.input(this, "ADMIN_KEY");
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = A.dp(this, 10);
        c.addView(e, lp);
        TextView go = A.button(this, "دخول", true);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, -2);
        gp.topMargin = A.dp(this, 14);
        c.addView(go, gp);
        TextView err = A.tv(this, "", 13, 0xFFB3261E, false);
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, -2);
        ep.topMargin = A.dp(this, 10);
        c.addView(err, ep);
        go.setOnClickListener(v -> {
            final String k = e.getText().toString().trim();
            if (k.isEmpty()) { err.setText("اكتب المفتاح"); return; }
            go.setEnabled(false);
            new Thread(() -> {
                final String r = Api.stats(k);
                runOnUiThread(() -> {
                    go.setEnabled(true);
                    if (r.contains("\"error\"")) { err.setText("المفتاح غلط، جرّب تاني"); return; }
                    key = k;
                    sp.edit().putString("key", k).apply();
                    loadStats();
                });
            }).start();
        });
        content.addView(c);
    }

    // ---------- stats ----------

    private void loadStats() {
        clear();
        content.addView(A.label(this, "بيتم التحديث…"));
        new Thread(() -> {
            final String r = Api.stats(key);
            runOnUiThread(() -> { statsJson = r; renderStats(); });
        }).start();
    }

    /** Test hook: draw the settings screen. */
    void showSettingsForTest() { showSettings(); }

    /** Test hook: draw the dashboard from a fixed stats document. */
    void showStatsForTest(String json) { statsJson = json; renderStats(); }

    private void renderStats() {
        clear();
        JSONObject o;
        try { o = new JSONObject(statsJson == null ? "{}" : statsJson); } catch (Exception e) { o = new JSONObject(); }
        if (o.has("error")) { content.addView(A.label(this, "مش قادر أجيب الأرقام. اتأكد من النت.")); return; }

        LinearLayout c1 = A.card(this);
        c1.addView(A.label(this, "مسطّبين البرنامج"));
        c1.addView(A.big(this, num(o.optInt("installs", 0))));
        content.addView(c1);
        A.gap(c1, A.dp(this, 12));

        LinearLayout c2 = A.card(this);
        LinearLayout r = A.row(this);
        LinearLayout a = new LinearLayout(this); a.setOrientation(LinearLayout.VERTICAL);
        a.addView(A.label(this, "فاتحين النهاردة"));
        a.addView(A.tv(this, num(o.optInt("activeToday", 0)), 30, A.theme.text, true));
        LinearLayout b = new LinearLayout(this); b.setOrientation(LinearLayout.VERTICAL);
        b.addView(A.label(this, "آخر 7 أيام"));
        b.addView(A.tv(this, num(o.optInt("active7", 0)), 30, A.theme.text, true));
        r.addView(a, new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(b, new LinearLayout.LayoutParams(0, -2, 1f));
        c2.addView(r);
        content.addView(c2);
        A.gap(c2, A.dp(this, 12));

        LinearLayout c3 = A.card(this);
        LinearLayout hr = A.row(this);
        hr.addView(A.label(this, "النسخ المسطّبة"), new LinearLayout.LayoutParams(0, -2, 1f));
        hr.addView(A.label(this, "إجمالي الفتحات " + num(o.optInt("opensAll", 0))));
        c3.addView(hr);
        JSONObject v = o.optJSONObject("versions");
        if (v != null) {
            Iterator<String> it = v.keys();
            while (it.hasNext()) {
                String k = it.next();
                LinearLayout row = A.row(this);
                row.addView(A.tv(this, k, 15, A.theme.text, true), new LinearLayout.LayoutParams(0, -2, 1f));
                row.addView(A.tv(this, num(v.optInt(k, 0)), 15, A.theme.text, false));
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
                rp.topMargin = A.dp(this, 8);
                c3.addView(row, rp);
            }
        }
        content.addView(c3);
        A.gap(c3, A.dp(this, 12));

        // everyone still on an older version
        int installs = o.optInt("installs", 0), newest = 0;
        if (v != null) { Iterator<String> it = v.keys(); while (it.hasNext()) { newest = Math.max(newest, v.optInt(it.next(), 0)); } }
        int behind = Math.max(0, installs - newest);
        LinearLayout c4 = A.card(this);
        c4.setBackground(A.round(this, A.theme.pillBg, A.theme.cardRadius, A.theme.border, A.theme.borderWidth));
        LinearLayout r4 = A.row(this);
        LinearLayout left = new LinearLayout(this); left.setOrientation(LinearLayout.VERTICAL);
        left.addView(A.label(this, "لسه على نسخة قديمة"));
        left.addView(A.tv(this, num(behind), 30, A.theme.text, true));
        r4.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView notify = A.button(this, "بلّغهم بالتحديث", true);
        r4.addView(notify);
        c4.addView(r4);
        content.addView(c4);

        notify.setOnClickListener(vw -> publishUpdateNotice());

        TextView out = A.tv(this, "خروج من الحساب", 13, A.theme.textMuted, false);
        out.setGravity(Gravity.CENTER);
        out.setPadding(0, A.dp(this, 18), 0, 0);
        out.setOnClickListener(vw -> { sp.edit().remove("key").apply(); key = ""; showPin(); });
        content.addView(out);
    }

    /** Announce the published release; refuses when there is nothing to download. */
    private void publishUpdateNotice() {
        new Thread(() -> {
            String release = null, version = "";
            try {
                JSONObject o = new JSONObject(Api.config());
                JSONObject r = o.optJSONObject("release");
                if (r != null) {
                    version = r.optString("version", "");
                    release = r.optString("url", "");
                }
            } catch (Exception ignored) {}
            final String v = version, url = release;
            if (url == null || url.isEmpty()) {
                runOnUiThread(() -> Toast.makeText(this,
                        "مفيش إصدار منشور — انشر رقم النسخة ولينك الـAPK من تاب النشر الأول",
                        Toast.LENGTH_LONG).show());
                return;
            }
            final String announce = "{\"id\":\"upd" + System.currentTimeMillis() + "\",\"title\":\"تحديث "
                    + Api.esc(v) + " متاح\",\"body\":\"نزّل آخر نسخة من 3R Phone عشان تلاقي كل الجديد.\","
                    + "\"link\":\"" + Api.esc(url) + "\"}";
            final String res = Api.publish(key, announce, null, null);
            runOnUiThread(() -> Toast.makeText(this, res.contains("\"error\"") ? "مش قادر أنشر" : "الإعلان اتنشر", Toast.LENGTH_SHORT).show());
        }).start();
    }

    // ---------- supporters ----------

    private void loadSupporters() {
        clear();
        content.addView(A.label(this, "بيتم التحديث…"));
        new Thread(() -> {
            final String r = Api.supporters();
            runOnUiThread(() -> { supportersJson = r; renderSupporters(); });
        }).start();
    }

    private void renderSupporters() {
        clear();
        LinearLayout c = A.card(this);
        LinearLayout h = A.row(this);
        h.addView(A.label(this, "الداعمين الظاهرين للكل"), new LinearLayout.LayoutParams(0, -2, 1f));
        content.addView(c);
        List<String> names = new ArrayList<>();
        try {
            JSONObject o = new JSONObject(supportersJson == null ? "{}" : supportersJson);
            JSONArray arr = o.optJSONArray("supporters");
            if (arr != null) for (int i = 0; i < arr.length(); i++) {
                JSONObject s = arr.optJSONObject(i);
                if (s == null) continue;
                names.add(s.optString("name"));
                LinearLayout row = A.row(this);
                row.addView(A.tv(this, s.optString("name"), 15, A.theme.text, false), new LinearLayout.LayoutParams(0, -2, 1f));
                row.addView(A.tv(this, s.optInt("amount", 0) > 0 ? s.optInt("amount", 0) + " ج" : "", 15, A.theme.text, true));
                TextView del = A.tv(this, "حذف", 13, 0xFFB3261E, true);
                del.setPadding(A.dp(this, 12), 0, 0, 0);
                final String nm = s.optString("name");
                del.setOnClickListener(v -> new Thread(() -> {
                    Api.removeSupporter(nm, key);
                    runOnUiThread(this::loadSupporters);
                }).start());
                row.addView(del);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
                rp.topMargin = A.dp(this, 10);
                c.addView(row, rp);
            }
        } catch (Exception ignored) {}
        if (names.isEmpty()) c.addView(A.label(this, "مفيش أسماء لسه"));

        LinearLayout add = A.card(this);
        add.addView(A.label(this, "إضافة داعم"));
        EditText n = A.input(this, "الاسم");
        EditText m = A.input(this, "المبلغ (اختياري)");
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, -2);
        ip.topMargin = A.dp(this, 10);
        add.addView(n, ip);
        LinearLayout.LayoutParams ip2 = new LinearLayout.LayoutParams(-1, -2);
        ip2.topMargin = A.dp(this, 8);
        add.addView(m, ip2);
        TextView go = A.button(this, "أضف للقائمة", true);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, -2);
        gp.topMargin = A.dp(this, 12);
        add.addView(go, gp);
        go.setOnClickListener(v -> {
            final String nm = n.getText().toString().trim();
            if (nm.isEmpty()) return;
            final String am = m.getText().toString().trim();
            new Thread(() -> {
                Api.addSupporter(nm, am, key);
                runOnUiThread(this::loadSupporters);
            }).start();
        });
        A.gap(add, A.dp(this, 12));
        content.addView(add);
    }

    // ---------- app settings ----------

    private void showSettings() {
        clear();
        if (headTitle != null) headTitle.setText("إعدادات التطبيق");

        final LinearLayout c = A.card(this);
        c.addView(A.label(this, "أرقام ولينكات جوه إعدادات التطبيق"));
        final EditText insta = A.input(this, "إنستاباي");
        final EditText voda = A.input(this, "فودافون كاش");
        final EditText wa = A.input(this, "واتساب");
        final EditText fb = A.input(this, "فيسبوك");
        EditText[] fields = {insta, voda, wa, fb};
        for (EditText e : fields) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = A.dp(this, 8);
            c.addView(e, lp);
        }
        content.addView(c);

        final LinearLayout f = A.card(this);
        f.addView(A.label(this, "شاشات مفتوحة / مقفولة للكل"));
        // update and supporters start on; recording and live translation stay off for everyone
        // until the admin turns them on.
        final Object[][] flags = {
                {"update", "شاشة التحديث", Boolean.TRUE},
                {"supporters", "الداعمين", Boolean.TRUE},
                {"translate", "الترجمة الفورية", Boolean.FALSE},
                {"record", "تسجيل المكالمات", Boolean.FALSE}};
        final java.util.Map<String, android.widget.Switch> switches = new java.util.LinkedHashMap<>();
        for (Object[] fl : flags) {
            LinearLayout row = A.row(this);
            row.addView(A.tv(this, (String) fl[1], 15, A.theme.text, false), new LinearLayout.LayoutParams(0, -2, 1f));
            android.widget.Switch sw = new android.widget.Switch(this);
            sw.setChecked((Boolean) fl[2]);
            sw.setThumbTintList(android.content.res.ColorStateList.valueOf(A.theme.primary));
            sw.setTrackTintList(android.content.res.ColorStateList.valueOf(0x558FAF9F));
            switches.put((String) fl[0], sw);
            row.addView(sw);
            LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
            rp.topMargin = A.dp(this, 10);
            f.addView(row, rp);
        }
        content.addView(f);
        A.gap(f, A.dp(this, 12));

        final TextView save = A.button(this, "حفظ ونشر للكل", true);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = A.dp(this, 4);
        content.addView(save, sp);
        content.addView(A.tv(this, "بيوصل لكل جهاز أول ما يفتح التطبيق", 12, A.theme.accent, false));

        // fill from the published document
        new Thread(() -> {
            final String r = Api.config();
            runOnUiThread(() -> {
                try {
                    JSONObject o = new JSONObject(r);
                    JSONObject links = o.optJSONObject("links");
                    if (links != null) {
                        insta.setText(links.optString("instapay", ""));
                        voda.setText(links.optString("vodafone", ""));
                        wa.setText(links.optString("whatsapp", ""));
                        fb.setText(links.optString("facebook", ""));
                    }
                    JSONObject feats = o.optJSONObject("features");
                    if (feats != null) for (Object[] fl : flags) {
                        android.widget.Switch sw = switches.get((String) fl[0]);
                        if (sw != null) sw.setChecked(feats.optBoolean((String) fl[0], (Boolean) fl[2]));
                    }
                } catch (Exception ignored) {}
            });
        }).start();

        save.setOnClickListener(v -> {
            StringBuilder links = new StringBuilder("{\"instapay\":\"" + Api.esc(insta.getText().toString().trim())
                    + "\",\"vodafone\":\"" + Api.esc(voda.getText().toString().trim())
                    + "\",\"whatsapp\":\"" + Api.esc(wa.getText().toString().trim())
                    + "\",\"facebook\":\"" + Api.esc(fb.getText().toString().trim()) + "\"}");
            StringBuilder feats = new StringBuilder("{");
            boolean first = true;
            for (Object[] fl : flags) {
                android.widget.Switch sw = switches.get((String) fl[0]);
                if (!first) feats.append(',');
                first = false;
                feats.append('"').append(fl[0]).append("\":").append(sw != null && sw.isChecked());
            }
            feats.append('}');
            final String body = "{\"kind\":\"config\",\"key\":\"" + Api.esc(key) + "\",\"links\":"
                    + links + ",\"features\":" + feats + "}";
            new Thread(() -> {
                final String r = Api.post(body);
                runOnUiThread(() -> Toast.makeText(this, r.contains("\"error\"") ? "مش قادر أنشر" : "اتحفظ واتنشر لكل الأجهزة", Toast.LENGTH_SHORT).show());
            }).start();
        });

        TextView back = A.tv(this, "رجوع", 14, A.theme.accent, true);
        back.setGravity(Gravity.CENTER);
        back.setPadding(0, A.dp(this, 16), 0, 0);
        back.setOnClickListener(v -> select(tab));
        content.addView(back);
    }

    // ---------- publish ----------

    private void showPublish() {
        clear();
        LinearLayout c = A.card(this);
        c.addView(A.label(this, "إعلان لكل المستخدمين"));
        EditText title = A.input(this, "العنوان");
        EditText body = A.input(this, "النص");
        EditText link = A.input(this, "لينك (اختياري)");
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = A.dp(this, 10);
        c.addView(title, p);
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(-1, -2);
        p2.topMargin = A.dp(this, 8);
        c.addView(body, p2);
        LinearLayout.LayoutParams p3 = new LinearLayout.LayoutParams(-1, -2);
        p3.topMargin = A.dp(this, 8);
        c.addView(link, p3);
        TextView go = A.button(this, "انشر الإعلان", true);
        LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, -2);
        gp.topMargin = A.dp(this, 12);
        c.addView(go, gp);
        c.addView(A.tv(this, "بيوصل لكل جهاز أول ما يفتح التطبيق", 12, A.theme.accent, false));
        content.addView(c);
        go.setOnClickListener(v -> {
            final String tj = title.getText().toString().trim();
            if (tj.isEmpty()) { Toast.makeText(this, "اكتب عنوان", Toast.LENGTH_SHORT).show(); return; }
            final String announce = "{\"id\":\"a" + System.currentTimeMillis() + "\",\"title\":\"" + Api.esc(tj)
                    + "\",\"body\":\"" + Api.esc(body.getText().toString().trim()) + "\",\"link\":\""
                    + Api.esc(link.getText().toString().trim()) + "\"}";
            new Thread(() -> {
                final String r = Api.publish(key, announce, null, null);
                runOnUiThread(() -> Toast.makeText(this, r.contains("\"error\"") ? "مش قادر أنشر" : "الإعلان اتنشر", Toast.LENGTH_SHORT).show());
            }).start();
        });

        LinearLayout c2 = A.card(this);
        c2.addView(A.label(this, "إصدار جديد"));
        EditText ver = A.input(this, "رقم النسخة — مثال 1.0.1");
        EditText url = A.input(this, "لينك ملف الـAPK");
        LinearLayout.LayoutParams q = new LinearLayout.LayoutParams(-1, -2);
        q.topMargin = A.dp(this, 10);
        c2.addView(ver, q);
        LinearLayout.LayoutParams q2 = new LinearLayout.LayoutParams(-1, -2);
        q2.topMargin = A.dp(this, 8);
        c2.addView(url, q2);
        TextView go2 = A.button(this, "انشر التحديث لكل الأجهزة", true);
        LinearLayout.LayoutParams g2 = new LinearLayout.LayoutParams(-1, -2);
        g2.topMargin = A.dp(this, 12);
        c2.addView(go2, g2);
        A.gap(c2, A.dp(this, 12));
        content.addView(c2);
        go2.setOnClickListener(v -> {
            final String vv = ver.getText().toString().trim();
            final String uu = url.getText().toString().trim();
            if (vv.isEmpty() || uu.isEmpty()) { Toast.makeText(this, "اكتب رقم النسخة واللينك", Toast.LENGTH_SHORT).show(); return; }
            final String release = "{\"version\":\"" + Api.esc(vv) + "\",\"url\":\"" + Api.esc(uu) + "\"}";
            new Thread(() -> {
                final String r = Api.publish(key, null, release, null);
                runOnUiThread(() -> Toast.makeText(this, r.contains("\"error\"") ? "مش قادر أنشر" : "التحديث اتنشر", Toast.LENGTH_SHORT).show());
            }).start();
        });
    }

    // ---------- theme ----------

    private void showTheme() {
        clear();
        LinearLayout c = A.card(this);
        LinearLayout h = A.row(this);
        LinearLayout left = new LinearLayout(this); left.setOrientation(LinearLayout.VERTICAL);
        left.addView(A.label(this, "الثيم الشغّال"));
        left.addView(A.tv(this, A.theme.name + " · v" + A.theme.version, 16, A.theme.text, true));
        h.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
        View sw = new View(this);
        sw.setBackground(A.round(this, A.theme.primary, 20, 0, 0));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(A.dp(this, 56), A.dp(this, 56));
        h.addView(sw, sp);
        c.addView(h);
        content.addView(c);

        LinearLayout imp = A.card(this);
        imp.addView(A.label(this, "استيراد ملف ثيم"));
        View drop = new View(this);
        drop.setBackground(A.dashed(this, A.theme.border, A.theme.innerRadius));
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-1, A.dp(this, 90));
        dp.topMargin = A.dp(this, 10);
        imp.addView(drop, dp);
        drop.setOnClickListener(v -> pickTheme());
        TextView pick = A.button(this, "اختَر ملف .3rtheme", false);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(-1, -2);
        pp.topMargin = A.dp(this, 10);
        imp.addView(pick, pp);
        pick.setOnClickListener(v -> pickTheme());

        if (uploaded != null) {
            TextView info = A.tv(this, uploaded.ok()
                            ? uploadedName + " · " + uploaded.label() + " · سليم ✓"
                            : "مرفوض: " + uploaded.error,
                    13, uploaded.ok() ? A.theme.accent : 0xFFB3261E, false);
            info.setPadding(0, A.dp(this, 10), 0, 0);
            imp.addView(info);
            if (uploaded.ok()) {
                TextView pub = A.button(this, "انشر الثيم لكل الأجهزة", true);
                LinearLayout.LayoutParams gp = new LinearLayout.LayoutParams(-1, -2);
                gp.topMargin = A.dp(this, 12);
                imp.addView(pub, gp);
                pub.setOnClickListener(v -> publishTheme());
            }
        }
        A.gap(imp, A.dp(this, 12));
        content.addView(imp);

        LinearLayout back = A.card(this);
        back.addView(A.label(this, "الرجوع للثيم الافتراضي"));
        back.addView(A.tv(this, "لو أي ثيم عمل مشكلة، ده بيرجّع الشكل الافتراضي لكل الأجهزة.", 13, A.theme.textMuted, false));
        TextView undo = A.button(this, "رجّع الثيم الافتراضي", false);
        LinearLayout.LayoutParams up = new LinearLayout.LayoutParams(-1, -2);
        up.topMargin = A.dp(this, 12);
        back.addView(undo, up);
        undo.setOnClickListener(v -> {
            final String def = "{\"id\":\"calm-sage\",\"name\":\"Calm Sage\",\"app\":\"phone\",\"version\":1,"
                    + "\"colors\":{\"primary\":\"#8FAF9F\",\"onPrimary\":\"#FFFFFF\",\"background\":\"#FAFAF8\","
                    + "\"surface\":\"#FFFFFF\",\"border\":\"#ECECE7\",\"text\":\"#1B1B1B\",\"textMuted\":\"#8A8A85\","
                    + "\"accent\":\"#5E8574\",\"pillBg\":\"#EFF5F1\"},\"shape\":{\"cardRadius\":28,\"innerRadius\":20,"
                    + "\"borderWidth\":2,\"dashedBorders\":true},\"fonts\":{\"family\":\"Tajawal\","
                    + "\"regular\":\"Tajawal-Regular.ttf\",\"bold\":\"Tajawal-Bold.ttf\"}}";
            new Thread(() -> {
                final String r = Api.publish(key, null, null, def);
                runOnUiThread(() -> Toast.makeText(this, r.contains("\"error\"") ? "مش قادر" : "رجع للثيم الافتراضي", Toast.LENGTH_SHORT).show());
            }).start();
        });
        A.gap(back, A.dp(this, 12));
        content.addView(back);
    }

    private void pickTheme() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("*/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(i, PICK_THEME); }
        catch (Exception e) { Toast.makeText(this, "مفيش تطبيق ملفات", Toast.LENGTH_SHORT).show(); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PICK_THEME || res != RESULT_OK || data == null || data.getData() == null) return;
        Uri u = data.getData();
        try {
            InputStream in = getContentResolver().openInputStream(u);
            StringBuilder sb = new StringBuilder();
            BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String l;
            while ((l = br.readLine()) != null) sb.append(l).append('\n');
            br.close();
            uploaded = Theme.parse(sb.toString());
            uploadedName = u.getLastPathSegment() == null ? "theme" : u.getLastPathSegment();
        } catch (Exception e) {
            uploaded = Theme.parse("");
            uploaded.error = "مش قادر أقرا الملف";
            uploadedName = "theme";
        }
        showTheme();
    }

    private void publishTheme() {
        if (uploaded == null || !uploaded.ok()) return;
        final String themeJson = toJson(uploaded);
        new Thread(() -> {
            final String r = Api.publish(key, null, null, themeJson);
            runOnUiThread(() -> Toast.makeText(this, r.contains("\"error\"") ? "مش قادر أنشر الثيم" : "الثيم اتنشر لكل الأجهزة", Toast.LENGTH_SHORT).show());
        }).start();
    }

    private static String toJson(Theme t) {
        StringBuilder b = new StringBuilder("{\"id\":\"" + Api.esc(t.id) + "\",\"name\":\"" + Api.esc(t.name)
                + "\",\"app\":\"phone\",\"version\":" + t.version);
        b.append(",\"colors\":{");
        b.append("\"primary\":\"").append(hex(t.primary)).append("\",");
        b.append("\"onPrimary\":\"").append(hex(t.onPrimary)).append("\",");
        b.append("\"background\":\"").append(hex(t.background)).append("\",");
        b.append("\"surface\":\"").append(hex(t.surface)).append("\",");
        b.append("\"border\":\"").append(hex(t.border)).append("\",");
        b.append("\"text\":\"").append(hex(t.text)).append("\",");
        b.append("\"textMuted\":\"").append(hex(t.textMuted)).append("\",");
        b.append("\"accent\":\"").append(hex(t.accent)).append("\",");
        b.append("\"pillBg\":\"").append(hex(t.pillBg)).append("\"}");
        b.append(",\"shape\":{\"cardRadius\":").append(t.cardRadius).append(",\"innerRadius\":").append(t.innerRadius)
                .append(",\"borderWidth\":").append(t.borderWidth).append(",\"dashedBorders\":").append(t.dashedBorders).append("}");
        b.append(",\"fonts\":{\"family\":\"Tajawal\",\"regular\":\"Tajawal-Regular.ttf\",\"bold\":\"Tajawal-Bold.ttf\"}}");
        return b.toString();
    }

    private static String hex(int c) { return String.format("#%06X", 0xFFFFFF & c); }

    /** 1284 -> 1,284 */
    static String num(int n) { return String.format(java.util.Locale.US, "%,d", n); }

    private Theme loadTheme() {
        String s = sp.getString("themeJson", null);
        if (s == null) return new Theme();
        Theme t = Theme.parse(s);
        return t.ok() ? t : new Theme();
    }
}
