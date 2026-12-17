package com.r3.phone;

import com.r3.common.Loc;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;

/** About page: a designed developer card, a typed greeting, feature cards and one-tap contact actions. */
public class AboutActivity extends Activity {
    private HeroCard heroCard;

    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.r3.common.Loc.wrap(base));
    }


    private static final String LINE_EN = "I build custom apps.";
    private static final String LINE_AR = "\u0623\u0646\u0627 \u0628\u0628\u0646\u064a \u062a\u0637\u0628\u064a\u0642\u0627\u062a \u062e\u0627\u0635\u0629";

    private final Handler h = new Handler(Looper.getMainLooper());
    private TextView typed, ghost;
    private View caret;
    private int pos = 0, taps = 0;
    private boolean typedOnce = false;

    private String line() { return com.r3.common.Loc.isAr() ? LINE_AR : LINE_EN; }

    private boolean motionOff() {
        try {
            return android.provider.Settings.Global.getFloat(getContentResolver(),
                    android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
        } catch (Exception e) { return false; }
    }

    /** Types the tagline once, fast, then holds. The caret stops with the line and fades out. */
    private final Runnable typer = new Runnable() {
        @Override public void run() {
            String s = line();
            if (pos >= s.length()) { doneTyping(); return; }
            pos++;
            typed.setText(s.substring(0, pos));
            placeCaret(pos);
            h.postDelayed(this, Math.max(14, 460 / Math.max(1, s.length())));
        }
    };

    private void doneTyping() {
        if (caret == null) return;
        caret.animate().cancel();
        caret.animate().alpha(0f).setDuration(220).start();
    }

    private void placeCaret(int n) {
        if (caret == null || typed == null || typed.getWidth() == 0) return;
        String s = line();
        float w = typed.getPaint().measureText(s.substring(0, Math.min(n, s.length())));
        boolean rtl = com.r3.common.Loc.isAr();
        caret.setX((typed.getWidth() - w) / 2f + (rtl ? 0f : w) - dp(1));
        caret.setY((typed.getHeight() - caret.getHeight()) / 2f);
        caret.setAlpha(1f);
    }

    private int dp(float v) { return G.dp(this, v); }

    private android.graphics.Bitmap devBmp() {
        return android.graphics.BitmapFactory.decodeResource(getResources(), R.drawable.dev_photo);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(8), dp(14), dp(40));
        sv.addView(box);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, sv);
        setContentView(root);
        build(box);
    }

    @Override protected void onResume() {
        super.onResume();
        if (typedOnce || typed == null) return;
        typedOnce = true;
        if (motionOff()) {                       // reduce-motion: the whole line, no typing, no caret
            typed.setText(line());
            if (caret != null) caret.setVisibility(View.GONE);
            return;
        }
        typed.setText("");
        if (caret != null) caret.setVisibility(View.VISIBLE);
        typed.post(() -> { pos = 0; h.post(typer); });
    }
    @Override protected void onPause() { h.removeCallbacksAndMessages(null); super.onPause(); }

    private void build(LinearLayout box) {
        int acc = T.accent(this);

        // ---- top bar ----
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), 0xFFFFFFFF);
        back.setOnClickListener(v -> finish());
        top.addView(back);
        top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        TextView tt = G.tv(this, com.r3.common.Loc.t("ABOUT"), 12, 0xB3FFFFFF);
        tt.setTypeface(com.r3.common.Loc.bold());
        tt.setLetterSpacing(0.25f);
        top.addView(tt);
        top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        top.addView(new View(this), new LinearLayout.LayoutParams(dp(44), 1));
        box.addView(top, new LinearLayout.LayoutParams(-1, -2));

        // ---- hero ----
        FrameLayout hero = new FrameLayout(this);
        heroCard = new HeroCard(this, 34);
        hero.addView(heroCard, new FrameLayout.LayoutParams(-1, -1));
        G.clipRoundDp(hero, 34);
        EffectView fx = new EffectView(this);
        fx.setEffect(3);
        hero.addView(fx, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout hc = new LinearLayout(this);
        hc.setOrientation(LinearLayout.VERTICAL);
        hc.setGravity(Gravity.CENTER_HORIZONTAL);
        hc.setPadding(dp(20), dp(42), dp(20), dp(24));

        FrameLayout ringWrap = new FrameLayout(this);
        View ring = new View(this);
        GradientDrawable rd = new GradientDrawable();
        rd.setShape(GradientDrawable.OVAL);
        rd.setStroke(dp(3), acc);
        ring.setBackground(rd);
        ringWrap.addView(ring, new FrameLayout.LayoutParams(dp(132), dp(132), Gravity.CENTER));
        AvatarView av = new AvatarView(this, 112);
        av.bind(AppInfo.DEV_NAME, null, AppInfo.DEV_NAME);
        av.setBitmap(devBmp());
        ringWrap.addView(av, new FrameLayout.LayoutParams(dp(112), dp(112), Gravity.CENTER));
        hc.addView(ringWrap, new LinearLayout.LayoutParams(dp(132), dp(132)));

        TextView nm = G.tv(this, AppInfo.DEV_NAME, 30, 0xFFFFFFFF);
        nm.setTextColor(0xFFFFFFFF);   // on the deep sage card, never remapped to ink
        nm.setTypeface(com.r3.common.Loc.bold());
        nm.setGravity(Gravity.CENTER);
        nm.setPadding(0, dp(14), 0, 0);
        hc.addView(nm, new LinearLayout.LayoutParams(-1, -2));

        // the tagline types itself out once on open; an invisible ghost line reserves the final
        // width so nothing on the card moves while the text grows
        FrameLayout lineBox = new FrameLayout(this);
        ghost = G.tv(this, line(), 16, 0xFFE8F1EE);
        ghost.setAlpha(0f);
        ghost.setGravity(Gravity.CENTER);
        ghost.setMinHeight(dp(26));
        lineBox.addView(ghost, new FrameLayout.LayoutParams(-1, -2));
        typed = G.tv(this, "", 16, 0xFFE0E7FF);
        typed.setTextColor(0xFFE8F1EE);
        typed.setGravity(Gravity.CENTER);
        typed.setMinHeight(dp(26));
        lineBox.addView(typed, new FrameLayout.LayoutParams(-1, -2));
        caret = new View(this);
        caret.setBackgroundColor(0xFFFFFFFF);
        caret.setVisibility(View.GONE);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(dp(2), dp(16));
        clp.gravity = Gravity.TOP | Gravity.START;
        lineBox.addView(caret, clp);
        hc.addView(lineBox, new LinearLayout.LayoutParams(-1, -2));

        TextView vp = G.tv(this, com.r3.common.Loc.t("3R Phone  \u2022  v") + Edition.versionName(this) + "", 12, 0xFFFFFFFF);
        vp.setTextColor(0xFFFFFFFF);
        vp.setPadding(dp(14), dp(6), dp(14), dp(6));
        vp.setBackground(G.round(this, 14, 0x33FFFFFF));
        vp.setOnClickListener(v -> { if (++taps >= 7) { taps = 0; editUpdateUrl(); } });
        LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(-2, -2);
        vl.topMargin = dp(10);
        hc.addView(vp, vl);

        hero.addView(hc, new FrameLayout.LayoutParams(-1, -2));
        // the crest stands on the frame: its middle sits on the top border, half above the card,
        // so it is drawn in a wrapper that is allowed to paint outside its bounds
        FrameLayout heroWrap = new FrameLayout(this);
        heroWrap.setClipChildren(false);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(-1, -2);
        int eh = dp(66), ew = dp(112);
        hlp.topMargin = eh / 2;
        heroWrap.addView(hero, hlp);
        GoldEmblem emblem = new GoldEmblem(this);
        heroWrap.addView(emblem, new FrameLayout.LayoutParams(ew, eh, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        box.setClipChildren(false);
        LinearLayout.LayoutParams hl = new LinearLayout.LayoutParams(-1, -2);
        hl.topMargin = dp(10);
        box.addView(heroWrap, hl);

        // ---- stats ----
        TextView stats = G.tv(this, "15 " + com.r3.common.Loc.t("relations") + "   \u00b7   6 "
                + com.r3.common.Loc.t("call effects") + "   \u00b7   5 " + com.r3.common.Loc.t("photo frames"), 12, 0x99FFFFFF);
        stats.setTextColor(0xFF6E6E6E);   // readable at store-thumbnail size, still quiet
        stats.setGravity(Gravity.CENTER);
        stats.setPadding(0, dp(14), 0, dp(6));
        box.addView(stats, new LinearLayout.LayoutParams(-1, -2));

        // ---- features ----
        box.addView(T.section(this, com.r3.common.Loc.t("What makes it special")));
        Object[][] f = {
                {"dialpad", com.r3.common.Loc.t("Smart dial"), com.r3.common.Loc.t("Find people while you type"), 0xFF4D8DFF},
                {"history", com.r3.common.Loc.t("One line per day"), com.r3.common.Loc.t("Repeated calls merge per day"), 0xFF26A69A},
                {"filter", com.r3.common.Loc.t("Smart filters"), com.r3.common.Loc.t("Type, today, yesterday or any date"), 0xFF7E57C2},
                {"swap", com.r3.common.Loc.t("Swipe actions"), com.r3.common.Loc.t("Swipe a name to call or message"), 0xFF66BB6A},
                {"call", com.r3.common.Loc.t("Pop-up calls"), com.r3.common.Loc.t("Floating answer card & movable buttons"), 0xFFFF8A65},
                {"heart", com.r3.common.Loc.t("Relations & effects"), com.r3.common.Loc.t("Hearts, frames & colours for family"), 0xFFFF4D8D},
                {"person", com.r3.common.Loc.t("Contact profiles"), com.r3.common.Loc.t("Job, notes, ringtone, block, favourites"), 0xFF5C6BC0},
                {"edit", com.r3.common.Loc.t("Contact editor"), com.r3.common.Loc.t("Edit contacts without leaving the app"), 0xFF29B6F6},
                {"palette", com.r3.common.Loc.t("Glass & dark themes"), com.r3.common.Loc.t("Six accents and custom backgrounds"), 0xFFBA68C8},
                {"star", com.r3.common.Loc.t("Speed dial"), com.r3.common.Loc.t("Hold 1-9 to call your favourites"), 0xFFFFB300},
                {"sim", com.r3.common.Loc.t("Dual SIM"), com.r3.common.Loc.t("See which line every call came through"), 0xFF90A4AE},
        };
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, dp(2), 0, dp(8));
        for (int i = 0; i < f.length; i++) {
            list.addView(featureRow((String) f[i][0], (String) f[i][1], (String) f[i][2]));
            if (i < f.length - 1) list.addView(divider());
        }
        list.addView(divider());
        list.addView(featureRow("download", com.r3.common.Loc.t("Always up to date"), com.r3.common.Loc.t("Updates from one tap")));
        box.addView(list, new LinearLayout.LayoutParams(-1, -2));

        // ---- developer ----
        box.addView(T.section(this, com.r3.common.Loc.t("The developer")));
        LinearLayout dev = new LinearLayout(this);
        dev.setOrientation(LinearLayout.VERTICAL);
        dev.setPadding(0, dp(4), 0, 0);
        LinearLayout dt = new LinearLayout(this);
        dt.setGravity(Gravity.CENTER_VERTICAL);
        AvatarView dav = new AvatarView(this, 60);
        dav.bind(AppInfo.DEV_NAME, null, AppInfo.DEV_NAME);
        dav.setBitmap(devBmp());
        dt.addView(dav);
        LinearLayout dn = new LinearLayout(this);
        dn.setOrientation(LinearLayout.VERTICAL);
        dn.setPadding(dp(14), 0, 0, 0);
        TextView dname = G.tv(this, AppInfo.DEV_NAME, 19, 0xFFFFFFFF);
        dname.setTypeface(com.r3.common.Loc.bold());
        dn.addView(dname);
        dn.addView(G.tv(this, com.r3.common.Loc.t("Designer & developer"), 13, 0xCCFFFFFF));
        dt.addView(dn, new LinearLayout.LayoutParams(0, -2, 1f));
        dev.addView(dt);
        TextView quote = G.tv(this, com.r3.common.Loc.t("\u201CSimple on the outside, careful on the inside.\u201D"), 14, 0xE6FFFFFF);
        quote.setTypeface(com.r3.common.Loc.italic());
        quote.setPadding(0, dp(14), 0, dp(12));
        dev.addView(quote);
        LinearLayout acts = new LinearLayout(this);
        acts.addView(roundBtn(R.drawable.ic_call, G.callGreen(this), com.r3.common.Loc.t("Call"), true, () ->
                startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse(com.r3.common.Loc.t("tel:") + AppInfo.DEV_PHONE)))));
        acts.addView(roundBtn(R.drawable.ic_sms, 0xFF25D366, com.r3.common.Loc.t("WhatsApp"), () -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(com.r3.common.Loc.t("https://wa.me/") + AppInfo.DEV_PHONE_INTL))); }
            catch (Exception ignored) {}
        }));
        acts.addView(roundBtn(R.drawable.ic_facebook, 0xFF1877F2, "Facebook", () -> {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(AppInfo.FB_URL))); } catch (Exception ignored) {}
        }));
        acts.addView(roundBtn(R.drawable.ic_copy, 0x66FFFFFF, com.r3.common.Loc.t("Copy"), () -> {
            ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("phone", AppInfo.DEV_PHONE));
            Toast.makeText(this, com.r3.common.Loc.t("Number copied"), Toast.LENGTH_SHORT).show();
        }));
        acts.addView(roundBtn(R.drawable.ic_share, 0x66FFFFFF, com.r3.common.Loc.t("Share"), () -> {
            String link = "";
            Intent i = new Intent(Intent.ACTION_SEND).setType(com.r3.common.Loc.t("text/plain"))
                    .putExtra(Intent.EXTRA_TEXT, com.r3.common.Loc.t("3R Phone - a smarter, prettier phone app by ") + AppInfo.DEV_NAME + ". " + link);
            startActivity(Intent.createChooser(i, com.r3.common.Loc.t("Share 3R Phone")));
        }));
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
        al.topMargin = dp(8);
        dev.addView(acts, al);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, -2);
        dl.topMargin = dp(4);
        box.addView(dev, dl);

        // ---- updates ----
        box.addView(T.section(this, com.r3.common.Loc.t("Software")));
        if (!BuildConfig.STORE_BUILD) {   // a store build is updated by the store, never by itself
            LinearLayout up = T.group(this);
            T.add(this, up, T.row(this, R.drawable.ic_download, acc,
                    com.r3.common.Loc.t("Check for updates"),
                    "v" + Edition.versionName(this), () -> Edition.openUpdateScreen(this)));
            box.addView(up, new LinearLayout.LayoutParams(-1, -2));
        }

        TextView foot = G.tv(this, com.r3.common.Loc.t("Made with care in Egypt  \u2022  \u00A9 ") + AppInfo.YEAR + " " + AppInfo.DEV_NAME, 12, 0x99FFFFFF);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0, dp(22), 0, 0);
        box.addView(foot, new LinearLayout.LayoutParams(-1, -2));
    }

    private View statCard(String v, String l) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setPadding(dp(8), dp(12), dp(8), dp(12));
        c.setBackground(T.card(this, 20));
        TextView a = G.tv(this, v, 22, 0xFFFFFFFF);
        a.setTypeface(com.r3.common.Loc.bold());
        c.addView(a);
        c.addView(G.tv(this, l, 11, 0xB3FFFFFF));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.setMargins(dp(4), 0, dp(4), 0);
        c.setLayoutParams(lp);
        return c;
    }

    private View featureCard(String icon, String title, String sub, int color) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(14), dp(14), dp(14), dp(14));
        c.setBackground(G.grad(this, 22, new int[]{(color & 0x00FFFFFF) | 0x44000000, 0x22FFFFFF}, color));
        c.addView(T.badge(this, iconRes(icon), 40, 22, G.circle(color), 0xFFFFFFFF));
        TextView t = G.tv(this, title, 15, 0xFFFFFFFF);
        t.setTypeface(com.r3.common.Loc.bold());
        t.setPadding(0, dp(10), 0, 0);
        c.addView(t, new LinearLayout.LayoutParams(-1, -2));
        TextView s = G.tv(this, sub, 12, 0xCCFFFFFF);
        s.setPadding(0, dp(3), 0, 0);
        c.addView(s, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.setMargins(dp(4), 0, dp(4), dp(10));
        c.setLayoutParams(lp);
        return c;
    }


    /** One feature as a plain row: a quiet accent mark, the name, and its line. No card, no fill. */
    private View featureRow(String icon, String title, String line) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(0, dp(13), 0, dp(13));
        FrameLayout mark = new FrameLayout(this);
        mark.addView(T.icon(this, iconRes(icon), 21, T.accent(this)),
                new FrameLayout.LayoutParams(dp(21), dp(21), Gravity.CENTER));
        r.addView(mark, new LinearLayout.LayoutParams(dp(34), dp(24)));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = G.tv(this, title, 15, 0xFFFFFFFF);
        t.setTypeface(com.r3.common.Loc.bold());
        col.addView(t);
        TextView d = G.tv(this, line, 12, 0x99FFFFFF);
        d.setPadding(0, dp(2), 0, 0);
        col.addView(d);
        r.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        return r;
    }

    private View divider() {
        View v = new View(this);
        v.setBackgroundColor(0x14000000);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setPadding(dp(34), 0, 0, 0);
        wrap.addView(v, new LinearLayout.LayoutParams(-1, Math.max(1, dp(0.6f))));
        return wrap;
    }

    private View roundBtn(int icon, int color, String label, Runnable r) { return roundBtn(icon, color, label, false, r); }

    private View roundBtn(int icon, int color, String label, boolean onAccent, Runnable r) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(onAccent ? T.onAccent(T.badge(this, icon, 50, 22, G.circle(color), 0xFFFFFFFF)) : T.badge(this, icon, 50, 22, G.circle(color), 0xFFFFFFFF));
        TextView l = G.tv(this, label, 12, 0xFFFFFFFF);
        if (onAccent) l.setTextColor(0xFFFFFFFF);
        l.setGravity(Gravity.CENTER);
        l.setPadding(0, dp(5), 0, 0);
        c.addView(l, new LinearLayout.LayoutParams(-1, -2));
        c.setOnClickListener(v -> r.run());
        c.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        return c;
    }

    private static int iconRes(String n) {
        switch (n) {
            case "dialpad": return R.drawable.ic_dialpad;
            case "history": return R.drawable.ic_history;
            case "filter": return R.drawable.ic_filter;
            case "swap": return R.drawable.ic_swap;
            case "call": return R.drawable.ic_call;
            case "person": return R.drawable.ic_person;
            case "edit": return R.drawable.ic_edit;
            case "palette": return R.drawable.ic_palette;
            case "star": return R.drawable.ic_star;
            case "sim": return R.drawable.ic_sim;
            case "heart": return R.drawable.ic_heart;
            case "translate": return R.drawable.ic_translate;
            case "download": return R.drawable.ic_download;
            default: return R.drawable.ic_info;
        }
    }

    private void editUpdateUrl() { Edition.editUpdateUrl(this); }
}
