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
    private static final int PICK_PHOTO = 41;

    private SharedPreferences sp;
    private String key = "";
    private LinearLayout content;
    private LinearLayout bar;
    private TextView headTitle;
    private int tab = 0;

    private android.widget.ImageView headAvatar;
    private String statsJson = null;
    private String supportersJson = null;
    private String feedbackJson = null;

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

        headAvatar = new android.widget.ImageView(this);
        headAvatar.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        headAvatar.setClipToOutline(true);
        headAvatar.setBackground(A.round(this, A.theme.pillBg, 22, A.theme.border, A.theme.borderWidth));
        LinearLayout.LayoutParams hap = new LinearLayout.LayoutParams(A.dp(this, 44), A.dp(this, 44));
        hap.rightMargin = A.dp(this, 8);
        titleRow.addView(headAvatar, hap);
        loadPhoto(headAvatar);
        headAvatar.setOnClickListener(v -> showProfile());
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
        bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        bar.setBackground(A.round(this, A.theme.surface, 26, A.theme.border, A.theme.borderWidth));
        bar.setElevation(A.dp(this, 10));
        bar.setPadding(A.dp(this, 6), A.dp(this, 7), A.dp(this, 6), A.dp(this, 7));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-1, -2);
        blp.leftMargin = A.dp(this, 12);
        blp.rightMargin = A.dp(this, 12);
        blp.bottomMargin = A.dp(this, 10);
        root.addView(bar, blp);

        // Android 15+ draws edge to edge, so the app pads itself around the system bars.
        root.setOnApplyWindowInsetsListener((v, ins) -> {
            android.graphics.Insets b = ins.getInsets(android.view.WindowInsets.Type.systemBars()
                    | android.view.WindowInsets.Type.displayCutout());
            v.setPadding(0, b.top, 0, b.bottom);
            return ins;
        });
        return root;
    }

    private static final String[] TAB_NAMES = {"تحكم", "نشر", "داعمين", "رسائل"};
    private static final String[] TAB_TITLES = {"لوحة تحكم 3R", "النشر", "الداعمين", "الشكاوى والاقتراحات"};
    private static final int[] TAB_ICONS = {R.drawable.ic_tab_home, R.drawable.ic_tab_publish,
            R.drawable.ic_tab_people, R.drawable.ic_tab_msgs};
    private static final int[] TAB_ICONS_ON = {R.drawable.ic_tab_home_on, R.drawable.ic_tab_publish_on,
            R.drawable.ic_tab_people_on, R.drawable.ic_tab_msgs_on};
    private static final int INK_OFF = 0xFF9A9A94;

    private void drawBar() {
        bar.removeAllViews();
        for (int i = 0; i < TAB_NAMES.length; i++) {
            final int idx = i;
            boolean on = i == tab;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(android.view.Gravity.CENTER);
            item.setPadding(0, A.dp(this, 7), 0, A.dp(this, 6));
            if (on) item.setBackground(A.round(this, A.theme.pillBg, 18, 0x00000000, 0));

            android.widget.ImageView icon = new android.widget.ImageView(this);
            icon.setImageResource(on ? TAB_ICONS_ON[i] : TAB_ICONS[i]);
            icon.setColorFilter(on ? A.theme.accent : INK_OFF);
            LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(A.dp(this, 23), A.dp(this, 23));
            item.addView(icon, ip);

            TextView label = A.tv(this, TAB_NAMES[i], 10.5f, on ? A.theme.accent : INK_OFF, on);
            label.setGravity(android.view.Gravity.CENTER);
            label.setSingleLine(true);
            label.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.topMargin = A.dp(this, 3);
            item.addView(label, lp);

            item.setOnClickListener(v -> select(idx));
            bar.addView(item, new LinearLayout.LayoutParams(0, -2, 1f));
            if (on) lift(item);
        }
    }

    /** A short lift on the tab that just took over, so the eye follows the change. */
    private void lift(View v) {
        v.setAlpha(0.55f);
        v.setScaleX(0.94f);
        v.setScaleY(0.94f);
        v.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(160).start();
    }

    /** Test hook: puts a tab in front without loading anything from the network. */
    void publishForTest() { showPublish(); }

    void barForTest(int i) {
        tab = Math.max(0, Math.min(TAB_TITLES.length - 1, i));
        if (headTitle != null) headTitle.setText(TAB_TITLES[tab]);
        drawBar();
    }

    private void select(int i) {
        tab = i;
        if (headTitle != null)
            headTitle.setText(TAB_TITLES[Math.max(0, Math.min(TAB_TITLES.length - 1, i))]);
        drawBar();
        if (i == 0) loadStats();
        else if (i == 1) showPublish();
        else if (i == 2) loadSupporters();
        else loadFeedback();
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
    /** Test hook: the supporters screen drawn from a fixed server reply. */
    void showSupportersForTest(String json) { supportersJson = json; renderSupporters(); }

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
        hr.addView(A.label(this, "إجمالي المسطّبين " + num(o.optInt("installs", 0))));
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
        // Devices on anything older than the newest version the backend has seen.
        int behind = o.optInt("behind", 0);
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

    // ---------- feedback ----------

    void showFeedbackForTest(String json) { feedbackJson = json; renderFeedback(); }

    private static String enc(String v) {
        try { return java.net.URLEncoder.encode(v, "UTF-8"); } catch (Exception e) { return ""; }
    }

    private void loadFeedback() {
        clear();
        content.addView(A.label(this, "بيتم التحديث…"));
        new Thread(() -> {
            final String r = Api.get("?feedback=1&key=" + enc(key));
            runOnUiThread(() -> { feedbackJson = r; renderFeedback(); });
        }).start();
    }

    private void renderFeedback() {
        clear();
        JSONObject o;
        try { o = new JSONObject(feedbackJson == null ? "{}" : feedbackJson); } catch (Exception e) { o = new JSONObject(); }
        if (o.has("error") || !o.has("items")) {
            content.addView(A.label(this, "مش قادر أجيب الرسائل. اتأكد من النت والمفتاح."));
            return;
        }
        JSONArray items = o.optJSONArray("items");
        int n = items == null ? 0 : items.length();
        if (n == 0) {
            LinearLayout c = A.card(this);
            c.addView(A.label(this, "مفيش رسائل لسه"));
            content.addView(c);
            return;
        }
        for (int i = 0; i < n; i++) {
            JSONObject it = items.optJSONObject(i);
            if (it != null) content.addView(feedbackCard(it));
        }
    }

    /** One picture from the server, decoded; null when it is missing or the call fails. */
    private static android.graphics.Bitmap fetchPic(String id, String key) {
        try {
            String r = Api.get("?fbpic=" + enc(id) + "&key=" + enc(key));
            JSONObject o = new JSONObject(r);
            String data = o.optString("data", "");
            if (data.isEmpty()) return null;
            byte[] by = android.util.Base64.decode(data, android.util.Base64.DEFAULT);
            return android.graphics.BitmapFactory.decodeByteArray(by, 0, by.length);
        } catch (Exception e) { return null; }
    }

    private static String kindName(String t) {
        if ("c".equals(t)) return "شكوى";
        if ("q".equals(t)) return "استفسار";
        return "اقتراح";
    }

    private static String when(long ms) {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("d/M · h:mm a", java.util.Locale.forLanguageTag("ar-EG"));
        return f.format(new java.util.Date(ms));
    }

    private View feedbackCard(final JSONObject it) {
        final String id = it.optString("id", "");
        boolean seen = it.optBoolean("seen", false);
        LinearLayout c = A.card(this);

        LinearLayout head = A.row(this);
        TextView chip = A.pill(this, kindName(it.optString("type", "s")));
        head.addView(chip);
        head.addView(A.label(this, when(it.optLong("ts", 0))), new LinearLayout.LayoutParams(0, -2, 1f));
        if (seen) head.addView(A.pill(this, "اتشاف"));
        c.addView(head);

        TextView text = A.tv(this, it.optString("text", ""), 15, A.theme.text, false);
        A.gap(text, 8);
        c.addView(text);

        final String phone = it.optString("phone", "");
        if (!phone.isEmpty()) {
            LinearLayout r = A.row(this);
            r.addView(A.tv(this, phone, 15, A.theme.text, true), new LinearLayout.LayoutParams(0, -2, 1f));
            TextView call = A.button(this, "اتصال", false);
            call.setOnClickListener(v -> {
                try { startActivity(new android.content.Intent(android.content.Intent.ACTION_DIAL,
                        android.net.Uri.parse("tel:" + phone))); } catch (Exception ignored) {}
            });
            r.addView(call);
            TextView wa = A.button(this, "واتساب", false);
            wa.setOnClickListener(v -> {
                try {
                    String p = phone.startsWith("0") ? "2" + phone : phone;
                    startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://wa.me/" + p)));
                } catch (Exception ignored) {}
            });
            r.addView(wa);
            A.gap(r, 8);
            c.addView(r);
        }

        final java.util.List<String> pics = new java.util.ArrayList<>();
        org.json.JSONArray pa = it.optJSONArray("pics");
        if (pa != null) for (int pi = 0; pi < pa.length(); pi++) { String s0 = pa.optString(pi, ""); if (!s0.isEmpty()) pics.add(s0); }
        if (pics.isEmpty()) { String one = it.optString("pic", ""); if (!one.isEmpty()) pics.add(one); }
        if (!pics.isEmpty()) {
            final String[] picIds = pics.toArray(new String[0]);
            final android.widget.ImageView img = new android.widget.ImageView(this);
            img.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
            img.setClipToOutline(true);
            img.setBackground(A.round(this, A.theme.pillBg, 14, A.theme.border, A.theme.borderWidth));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, A.dp(this, 180));
            lp.topMargin = A.dp(this, 10);
            c.addView(img, lp);
            // a picture that will not load says so, instead of sitting there as an empty box
            final TextView missed = A.label(this, "بيحمّل الصورة…");
            c.addView(missed);
            img.setOnClickListener(v -> PhotoViewerActivity.show(this, picIds, 0, key));
            new Thread(() -> {
                final android.graphics.Bitmap bmp = fetchPic(picIds[0], key);
                runOnUiThread(() -> {
                    if (bmp != null) img.setImageBitmap(bmp);
                    else { img.setVisibility(android.view.View.GONE); missed.setText("الصورة مش متاحة"); }
                });
            }).start();
            c.addView(A.label(this, picIds.length > 1
                    ? picIds.length + " صور · دوس عليها تكبّرها"
                    : "دوس على الصورة تكبّرها"));
        }

        if (!seen) {
            TextView mark = A.button(this, "اتشاف", true);
            mark.setOnClickListener(v -> new Thread(() -> {
                Api.post("{\"kind\":\"fbseen\",\"id0\":\"" + id + "\",\"key\":\"" + key + "\"}");
                runOnUiThread(this::loadFeedback);
            }).start());
            A.gap(mark, 10);
            c.addView(mark);
        }
        A.gap(c, 12);
        return c;
    }

    // ---------- supporters ----------

    private void loadSupporters() {
        clear();
        content.addView(A.label(this, "بيتم التحديث…"));
        new Thread(() -> {
            final String r = Api.supporterList(key);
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
                // A supporter who was removed is not on the phone app's page, so the admin does not
                // list them either: the two screens always show the same people.
                if (!s.optBoolean("active", true)) continue;
                names.add(s.optString("name"));
                LinearLayout row = A.row(this);
                LinearLayout col = new LinearLayout(this);
                col.setOrientation(LinearLayout.VERTICAL);
                col.addView(A.tv(this, s.optString("name"), 15, A.theme.text, false));
                final String ph = s.optString("phone", "");
                if (!ph.isEmpty()) {
                    TextView num = A.tv(this, ph, 12, A.theme.textMuted, false);
                    num.setTextDirection(View.TEXT_DIRECTION_LTR);
                    col.addView(num);
                }
                row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
                TextView amt = A.tv(this, s.optInt("amount", 0) > 0 ? s.optInt("amount", 0) + " ج" : "", 15, A.theme.text, true);
                amt.setPadding(A.dp(this, 10), 0, A.dp(this, 4), 0);
                row.addView(amt);
                TextView del = A.tv(this, "حذف", 13, 0xFFB3261E, true);
                del.setPadding(A.dp(this, 12), 0, 0, 0);
                final String nm = s.optString("name");
                del.setOnClickListener(v -> new Thread(() -> {
                    if (ph.isEmpty()) Api.removeSupporter(nm, key); else Api.removeSupporterByPhone(ph, key);
                    runOnUiThread(this::loadSupporters);
                }).start());
                row.addView(del);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-1, -2);
                rp.topMargin = A.dp(this, 10);
                c.addView(row, rp);
            }
        } catch (Exception ignored) {}
        if (names.isEmpty()) c.addView(A.label(this, "مفيش أسماء لسه"));

        content.addView(phoneCard());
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

    /**
     * Support by phone number: the number is the key, so a second transfer from the same person adds
     * to their total instead of making a second row. The number never leaves the admin.
     */
    private View phoneCard() {
        LinearLayout c = A.card(this);
        c.addView(A.label(this, "داعم برقم الموبايل"));

        final EditText phone = A.input(this, "رقم الموبايل");
        phone.setTextDirection(View.TEXT_DIRECTION_LTR);
        LinearLayout.LayoutParams p1 = new LinearLayout.LayoutParams(-1, -2);
        p1.topMargin = A.dp(this, 10);
        c.addView(phone, p1);

        final TextView status = A.label(this, "اكتب الرقم واضغط بحث");
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2);
        sp.topMargin = A.dp(this, 8);
        c.addView(status, sp);

        final EditText name = A.input(this, "الاسم");
        LinearLayout.LayoutParams p2 = new LinearLayout.LayoutParams(-1, -2);
        p2.topMargin = A.dp(this, 10);
        c.addView(name, p2);

        final EditText amount = A.input(this, "المبلغ");
        LinearLayout.LayoutParams p3 = new LinearLayout.LayoutParams(-1, -2);
        p3.topMargin = A.dp(this, 8);
        c.addView(amount, p3);

        TextView find = A.button(this, "ابحث بالرقم", false);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.topMargin = A.dp(this, 10);
        c.addView(find, fp);
        find.setOnClickListener(v -> {
            final String num = phone.getText().toString().trim();
            if (num.isEmpty()) { status.setText("اكتب الرقم الأول"); return; }
            status.setText("بيتم البحث…");
            new Thread(() -> {
                String r = Api.findSupporter(num, key);
                runOnUiThread(() -> {
                    try {
                        JSONObject o = new JSONObject(r);
                        if (o.optBoolean("found")) {
                            status.setText("موجود: " + o.optString("name") + " — الإجمالي " + o.optInt("amount", 0) + " ج");
                            name.setText(o.optString("name"));
                        } else if (o.has("error")) {
                            status.setText("مش قادر أوصل للسيرفر");
                        } else {
                            status.setText("رقم جديد — اكتب الاسم والمبلغ وأنشئه");
                        }
                    } catch (Exception e) { status.setText("مش قادر أقرا الرد"); }
                });
            }).start();
        });

        TextView addAmount = A.button(this, "أضف المبلغ للرقم", true);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, -2);
        ap.topMargin = A.dp(this, 10);
        c.addView(addAmount, ap);
        addAmount.setOnClickListener(v -> {
            final String num = phone.getText().toString().trim();
            final String nm = name.getText().toString().trim();
            final String am = amount.getText().toString().trim();
            if (num.isEmpty()) { status.setText("اكتب الرقم الأول"); return; }
            status.setText("بيتم الحفظ…");
            new Thread(() -> {
                String r = Api.addSupporterAmount(num, nm, am, key);
                runOnUiThread(() -> {
                    try {
                        JSONObject o = new JSONObject(r);
                        if (o.has("error")) {
                            String e = o.optString("error");
                            status.setText("name".equals(e) ? "الرقم جديد، لازم تكتب الاسم" : "مش قادر أحفظ");
                        } else {
                            status.setText((o.optBoolean("created") ? "اتعمل داعم جديد: " : "اتضاف للرقم: ")
                                    + o.optString("name") + " — الإجمالي " + o.optInt("amount", 0) + " ج");
                            amount.setText("");
                            loadSupporters();
                        }
                    } catch (Exception e) { status.setText("مش قادر أقرا الرد"); }
                });
            }).start();
        });

        TextView link = A.button(this, "اربط الرقم باسم موجود", false);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(-1, -2);
        lp2.topMargin = A.dp(this, 8);
        c.addView(link, lp2);
        link.setOnClickListener(v -> {
            final String num = phone.getText().toString().trim();
            final String nm = name.getText().toString().trim();
            if (num.isEmpty() || nm.isEmpty()) { status.setText("اكتب الرقم والاسم"); return; }
            status.setText("بيتم الربط…");
            new Thread(() -> {
                String r = Api.linkSupporterPhone(num, nm, key);
                runOnUiThread(() -> {
                    try {
                        JSONObject o = new JSONObject(r);
                        if (o.has("error")) {
                            String e = o.optString("error");
                            status.setText("taken".equals(e) ? "الرقم ده مربوط بداعم تاني"
                                    : "nofind".equals(e) ? "مفيش داعم بالاسم ده من غير رقم" : "مش قادر أربط");
                        } else {
                            status.setText("اتربط: " + o.optString("name") + " — الإجمالي " + o.optInt("amount", 0) + " ج");
                            loadSupporters();
                        }
                    } catch (Exception e) { status.setText("مش قادر أقرا الرد"); }
                });
            }).start();
        });

        A.gap(addAmount, 0);
        return c;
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

    // ---------- profile ----------

    private void showProfile() {
        clear();
        LinearLayout c = A.card(this);
        c.addView(A.label(this, "الحساب"));
        LinearLayout row = A.row(this);
        android.widget.ImageView pic = new android.widget.ImageView(this);
        pic.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        pic.setClipToOutline(true);
        int s = A.dp(this, 72);
        pic.setBackground(A.round(this, A.theme.pillBg, 36, A.theme.border, A.theme.borderWidth));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(s, s);
        row.addView(pic, ap);
        loadPhoto(pic);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(A.dp(this, 14), 0, 0, 0);
        col.addView(A.tv(this, "محمد جميل", 17, A.theme.text, true));
        col.addView(A.tv(this, "صاحب 3R", 13, A.theme.textMuted, false));
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        c.addView(row);
        TextView pick = A.button(this, "غيّر الصورة", false);
        LinearLayout.LayoutParams pk = new LinearLayout.LayoutParams(-1, -2);
        pk.topMargin = A.dp(this, 14);
        c.addView(pick, pk);
        pick.setOnClickListener(v -> pickPhoto());
        TextView local = A.tv(this, "الصورة بتتسجّل على الموبايل ده بس، ومش بتترفع لأي سيرفر.", 12, A.theme.textMuted, false);
        local.setPadding(0, A.dp(this, 10), 0, 0);
        c.addView(local);
        content.addView(c);

        LinearLayout k = A.card(this);
        k.addView(A.label(this, "مفتاح الأدمن"));
        k.addView(A.tv(this, "المفتاح الجديد بيلغي القديم على طول، فاكتبه صح مرتين.", 13, A.theme.textMuted, false));
        EditText n1 = A.input(this, "المفتاح الجديد");
        EditText n2 = A.input(this, "تأكيد المفتاح");
        n1.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        n2.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        LinearLayout.LayoutParams q1 = new LinearLayout.LayoutParams(-1, -2);
        q1.topMargin = A.dp(this, 10);
        k.addView(n1, q1);
        LinearLayout.LayoutParams q2 = new LinearLayout.LayoutParams(-1, -2);
        q2.topMargin = A.dp(this, 8);
        k.addView(n2, q2);
        TextView save = A.button(this, "غيّر المفتاح", true);
        LinearLayout.LayoutParams sk = new LinearLayout.LayoutParams(-1, -2);
        sk.topMargin = A.dp(this, 12);
        k.addView(save, sk);
        TextView msg = A.tv(this, "", 13, A.theme.textMuted, false);
        msg.setPadding(0, A.dp(this, 10), 0, 0);
        k.addView(msg);
        A.gap(k, A.dp(this, 12));
        content.addView(k);
        save.setOnClickListener(v -> {
            final String a1 = n1.getText().toString().trim();
            final String a2 = n2.getText().toString().trim();
            if (a1.length() < 8) {
                msg.setTextColor(0xFFB3261E);
                msg.setText("المفتاح قصير — 8 حروف على الأقل");
                return;
            }
            if (!a1.equals(a2)) {
                msg.setTextColor(0xFFB3261E);
                msg.setText("المفتاحين مش زي بعض");
                return;
            }
            save.setEnabled(false);
            new Thread(() -> {
                final String r = Api.setKey(key, a1);
                // Trust the new key only after the server answers to it, so a failed change never locks him out.
                final String check = Api.stats(a1);
                final boolean took = !check.contains("\"error\"") && check.contains("installs");
                runOnUiThread(() -> {
                    save.setEnabled(true);
                    if (!took) {
                        msg.setTextColor(0xFFB3261E);
                        msg.setText(r.contains("\"error\"") ? "مش قادر أغيّر المفتاح. جرّب تاني."
                                : "السيرفر مردّش على المفتاح الجديد، فالمفتاح القديم لسه شغّال.");
                        return;
                    }
                    key = a1;
                    sp.edit().putString("key", a1).apply();
                    n1.setText("");
                    n2.setText("");
                    msg.setTextColor(A.theme.accent);
                    msg.setText("اتغيّر. المفتاح القديم مش شغّال خلاص.");
                });
            }).start();
        });

        TextView back = A.tv(this, "رجوع", 14, A.theme.accent, true);
        back.setGravity(Gravity.CENTER);
        back.setPadding(0, A.dp(this, 16), 0, 0);
        back.setOnClickListener(v -> select(tab));
        content.addView(back);
    }

    /** Draws the saved profile photo into a view; clears it when none was picked yet. */
    private void loadPhoto(android.widget.ImageView v) {
        if (v == null) return;
        String p = sp.getString("photoPath", "");
        if (p.isEmpty()) { v.setImageDrawable(null); return; }
        try {
            android.graphics.Bitmap bm = android.graphics.BitmapFactory.decodeFile(p);
            if (bm != null) v.setImageBitmap(bm);
        } catch (Exception ignored) {}
    }

    private void pickPhoto() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        try { startActivityForResult(i, PICK_PHOTO); }
        catch (Exception e) { Toast.makeText(this, "مفيش تطبيق صور", Toast.LENGTH_SHORT).show(); }
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PICK_PHOTO || res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            java.io.File f = new java.io.File(getFilesDir(), "profile.jpg");
            InputStream in = getContentResolver().openInputStream(data.getData());
            java.io.FileOutputStream out = new java.io.FileOutputStream(f);
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            out.close();
            sp.edit().putString("photoPath", f.getAbsolutePath()).apply();
            if (headAvatar != null) loadPhoto(headAvatar);
            showProfile();
        } catch (Exception e) {
            Toast.makeText(this, "مش قادر أحفظ الصورة", Toast.LENGTH_SHORT).show();
        }
    }

    /** 1284 -> 1,284 */
    static String num(int n) { return String.format(java.util.Locale.US, "%,d", n); }

    private Theme loadTheme() {
        String s = sp.getString("themeJson", null);
        if (s == null) return new Theme();
        Theme t = Theme.parse(s);
        return t.ok() ? t : new Theme();
    }
}
