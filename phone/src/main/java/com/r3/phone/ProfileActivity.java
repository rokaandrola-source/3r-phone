package com.r3.phone;

import com.r3.common.Loc;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ContentUris;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.BlockedNumberContract;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.text.format.DateUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Full contact profile: actions, numbers, history and per-contact controls. */
public class ProfileActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.r3.common.Loc.wrap(base));
    }


    static class Info {
        String number, name = "", photo, lookup, ringtone = "";
        long id = -1;
        boolean voicemail, blocked;
        String company = "", title = "";
        boolean starred;
        final List<String> emails = new ArrayList<>();
        final List<String[]> numbers = new ArrayList<>();      // number, label
        final List<long[]> history = new ArrayList<>();        // type, date, duration
    }

    private SharedPreferences sp;
    private LinearLayout box;
    private String sig;
    private Info info;
    private int dp(float v) { return G.dp(this, v); }
    private boolean has(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        sp = T.sp(this);
        sig = T.sig(this);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(10), dp(16), dp(34));
        sv.addView(box);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, sv);
        setContentView(root);
    }

    @Override protected void onResume() {
        super.onResume();
        if (!sig.equals(T.sig(this))) { recreate(); return; }
        load();
    }

    // ---------------- data ----------------
    private void load() {
        final String number = getIntent().getStringExtra("number") == null ? "" : getIntent().getStringExtra("number");
        final long id0 = getIntent().getLongExtra("id", -1);
        final String name0 = getIntent().getStringExtra("name");
        final String photo0 = getIntent().getStringExtra("photo");
        new Thread(() -> {
            Info in = new Info();
            in.number = number;
            in.id = id0;
            in.name = name0 == null ? "" : name0;
            in.photo = photo0;
            Cursor c = null;
            try {
                if (in.id <= 0 && has(Manifest.permission.READ_CONTACTS) && !number.isEmpty()) {
                    c = getContentResolver().query(Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number)),
                            new String[]{ContactsContract.PhoneLookup._ID, ContactsContract.PhoneLookup.DISPLAY_NAME,
                                    ContactsContract.PhoneLookup.PHOTO_URI, ContactsContract.PhoneLookup.LOOKUP_KEY}, null, null, null);
                    if (c != null && c.moveToFirst()) {
                        in.id = c.getLong(0); in.name = c.getString(1) == null ? "" : c.getString(1);
                        in.photo = c.getString(2); in.lookup = c.getString(3);
                    }
                    if (c != null) { c.close(); c = null; }
                }
                if (in.id > 0) {
                    c = getContentResolver().query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                            new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER, ContactsContract.CommonDataKinds.Phone.TYPE,
                                    ContactsContract.CommonDataKinds.Phone.LABEL}, ContactsContract.CommonDataKinds.Phone.CONTACT_ID + "=?",
                            new String[]{String.valueOf(in.id)}, null);
                    while (c != null && c.moveToNext()) {
                        String n = c.getString(0);
                        boolean dup = false;
                        for (String[] x : in.numbers) if (G.key(x[0]).equals(G.key(n))) dup = true;
                        if (!dup) in.numbers.add(new String[]{n, String.valueOf(ContactsContract.CommonDataKinds.Phone.getTypeLabel(getResources(), c.getInt(1), c.getString(2)))});
                    }
                    if (c != null) { c.close(); c = null; }
                    c = getContentResolver().query(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, in.id),
                            new String[]{ContactsContract.Contacts.LOOKUP_KEY, ContactsContract.Contacts.CUSTOM_RINGTONE,
                                    ContactsContract.Contacts.SEND_TO_VOICEMAIL, ContactsContract.Contacts.DISPLAY_NAME,
                                    ContactsContract.Contacts.PHOTO_URI}, null, null, null);
                    if (c != null && c.moveToFirst()) {
                        in.lookup = c.getString(0);
                        in.ringtone = c.getString(1) == null ? "" : c.getString(1);
                        in.voicemail = c.getInt(2) == 1;
                        if (in.name.isEmpty() && c.getString(3) != null) in.name = c.getString(3);
                        in.photo = c.getString(4);
                    }
                    if (c != null) { c.close(); c = null; }
                    c = getContentResolver().query(ContactsContract.Data.CONTENT_URI,
                            new String[]{ContactsContract.Data.MIMETYPE, ContactsContract.Data.DATA1, ContactsContract.Data.DATA4},
                            ContactsContract.Data.CONTACT_ID + com.r3.common.Loc.t("=? AND ") + ContactsContract.Data.MIMETYPE + com.r3.common.Loc.t(" IN (?,?)"),
                            new String[]{String.valueOf(in.id), ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE,
                                    ContactsContract.CommonDataKinds.Email.CONTENT_ITEM_TYPE}, null);
                    while (c != null && c.moveToNext()) {
                        if (ContactsContract.CommonDataKinds.Organization.CONTENT_ITEM_TYPE.equals(c.getString(0))) {
                            if (c.getString(1) != null) in.company = c.getString(1);
                            if (c.getString(2) != null) in.title = c.getString(2);
                        } else if (c.getString(1) != null) in.emails.add(c.getString(1));
                    }
                    if (c != null) { c.close(); c = null; }
                }
            } catch (Exception ignored) {
            } finally { if (c != null) c.close(); }
            if (in.id > 0) {
                Cursor sc = null;
                try {
                    sc = getContentResolver().query(ContactsContract.Contacts.CONTENT_URI, new String[]{ContactsContract.Contacts.STARRED},
                            ContactsContract.Contacts._ID + "=?", new String[]{String.valueOf(in.id)}, null);
                    if (sc != null && sc.moveToFirst()) in.starred = sc.getInt(0) == 1;
                } catch (Exception ignored) {
                } finally { if (sc != null) sc.close(); }
            }
            if (in.numbers.isEmpty() && !number.isEmpty()) in.numbers.add(new String[]{number, ""});

            // call history for any of this person's numbers
            try {
                c = getContentResolver().query(CallLog.Calls.CONTENT_URI,
                        new String[]{CallLog.Calls.NUMBER, CallLog.Calls.TYPE, CallLog.Calls.DATE, CallLog.Calls.DURATION},
                        null, null, CallLog.Calls.DATE + com.r3.common.Loc.t(" DESC"));
                while (c != null && c.moveToNext() && in.history.size() < 15) {
                    String k = G.key(c.getString(0));
                    for (String[] x : in.numbers) if (G.key(x[0]).equals(k)) {
                        in.history.add(new long[]{c.getInt(1), c.getLong(2), c.getLong(3)});
                        break;
                    }
                }
            } catch (Exception ignored) {
            } finally { if (c != null) c.close(); }

            try { in.blocked = BlockedNumberContract.isBlocked(this, number); } catch (Exception ignored) {}
            ui(in);
        }).start();
    }

    private void ui(Info in) { runOnUiThread(() -> { info = in; build(); }); }

    // ---------------- UI ----------------
    private String key() { return G.key(info.number); }

    private void build() {
        box.setClipChildren(false);
        box.setClipToPadding(false);
        box.removeAllViews();
        final Info in = info;
        final boolean known = in.id > 0;

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), G.pageInk(this, 0xFFFFFFFF));
        back.setOnClickListener(v -> finish());
        top.addView(back);
        top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        View edit = T.badge(this, known ? R.drawable.ic_edit : R.drawable.ic_person_add, 44, 22, T.card(this, 22), G.pageInk(this, 0xFFFFFFFF));
        edit.setOnClickListener(v -> editContact());
        top.addView(edit);
        box.addView(top);

        AvatarView av = new AvatarView(this, 120);
        av.bind(in.name, in.photo, in.number);
        av.setRelation(Relations.of(this, in.id, in.number));
        // The VIP mark sits on the photo itself, so it is reachable the moment the page opens and
        // never needs a row of its own. It is its own control: it reads and writes Vip only.
        android.widget.FrameLayout photo = new android.widget.FrameLayout(this);
        photo.setClipChildren(false);
        photo.setClipToPadding(false);
        photo.addView(av, new android.widget.FrameLayout.LayoutParams(dp(120), dp(120)));
        photo.addView(vipMark(in), vipWhere());
        LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(dp(120), dp(120));
        pl.gravity = Gravity.CENTER_HORIZONTAL;
        pl.topMargin = dp(6);
        if (vipPlace == 2) pl.bottomMargin = dp(12);
        box.addView(photo, pl);

        TextView nm = G.tv(this, in.name.isEmpty() ? (in.number.isEmpty() ? com.r3.common.Loc.t("Unknown") : com.r3.common.Numbers.show(in.number)) : in.name, 28, G.pageInk(this, 0xFFFFFFFF));
        nm.setTypeface(com.r3.common.Loc.bold());
        nm.setGravity(Gravity.CENTER);
        nm.setPadding(0, dp(14), 0, 0);
        box.addView(nm);
        if (!in.name.isEmpty()) {
            TextView s = G.tv(this, com.r3.common.Numbers.show(in.number), 15, G.pageInk(this, 0xCCFFFFFF));
            s.setGravity(Gravity.CENTER);
            box.addView(s);
        }
        String job = in.title.isEmpty() ? in.company : (in.company.isEmpty() ? in.title : in.title + "  \u2022  " + in.company);
        if (!job.isEmpty()) {
            TextView jt = G.tv(this, job, 15, G.pageInk(this, 0xFFFFFFFF));
            jt.setGravity(Gravity.CENTER);
            jt.setTypeface(com.r3.common.Loc.bold());
            jt.setPadding(0, dp(4), 0, 0);
            box.addView(jt);
        }

        if (!in.number.isEmpty()) {
            // With nothing talked this month, the line says only that: "you talked this month · no
            // calls this month" contradicted itself.
            long secs = TalkTime.secondsThisMonth(this, in.number);
            String said = TalkTime.text(secs);
            TextView tt = G.tv(this, secs > 0 ? Loc.t("Talked this month") + "  \u2022  " + said : said,
                    13, G.pageInk(this, 0x99F2F4F8));
            tt.setGravity(Gravity.CENTER);
            tt.setPadding(0, dp(8), 0, 0);
            box.addView(tt);
        }

        // action buttons
        LinearLayout acts = new LinearLayout(this);
        acts.setPadding(0, dp(18), 0, dp(4));
        boolean fav = known && in.starred;
        acts.addView(action(R.drawable.ic_call, com.r3.common.Loc.t("Call"), G.green(this, 28), true, () -> Dial.call(this, in.number)));
        acts.addView(action(R.drawable.ic_sms, com.r3.common.Loc.t("Message"), T.accentBg(this, 28), () -> Dial.sms(this, in.number)));
        acts.addView(action(R.drawable.ic_share, com.r3.common.Loc.t("Share"), T.card(this, 28), onCard(), () -> {
            Intent i = new Intent(Intent.ACTION_SEND).setType(com.r3.common.Loc.t("text/plain"))
                    .putExtra(Intent.EXTRA_TEXT, (in.name.isEmpty() ? "" : in.name + com.r3.common.Loc.t("\n")) + com.r3.common.Numbers.copy(in.number));
            startActivity(Intent.createChooser(i, com.r3.common.Loc.t("Share contact")));
        }));
        if (known) acts.addView(action(fav ? R.drawable.ic_star : R.drawable.ic_star_border, fav ? com.r3.common.Loc.t("Favorite") : com.r3.common.Loc.t("Favorite"),
                fav ? G.round(this, 28, 0xFFFFA000) : T.card(this, 28), fav ? 0xFFFFFFFF : onCard(), () -> {
                    toggleFav();
                    build();
                }));
        box.addView(acts);

        // numbers
        if (!in.numbers.isEmpty()) {
            box.addView(T.section(this, com.r3.common.Loc.t("Phone numbers")));
            LinearLayout g = T.group(this);
            for (String[] x : in.numbers) T.add(this, g, numberRow(x[0], x[1]));
            box.addView(g);
        }

        // history
        box.addView(T.section(this, com.r3.common.Loc.t("Recent calls")));
        LinearLayout hg = T.group(this);
        if (in.history.isEmpty()) {
            TextView e = G.tv(this, com.r3.common.Loc.t("No calls yet"), 14, G.pageInk(this, 0xB3FFFFFF));
            e.setPadding(dp(16), dp(14), dp(16), dp(14));
            hg.addView(e);
        } else {
            for (long[] h : in.history) T.add(this, hg, historyRow((int) h[0], h[1], h[2]));
            TextView clr = G.tv(this, com.r3.common.Loc.t("Clear call history"), 15, 0xFFFF6B60);
            clr.setPadding(dp(16), dp(14), dp(16), dp(14));
            clr.setOnClickListener(v -> clearHistory());
            T.add(this, hg, clr);
        }
        box.addView(hg);

        // notes (also written from the call screen)
        box.addView(T.section(this, com.r3.common.Loc.t("Notes")));
        final String nkey = "notes_" + (key().isEmpty() ? "unknown" : key());
        android.widget.EditText et = com.r3.common.Loc.edit(this);
        et.setHint(com.r3.common.Loc.t("Add notes about this person\u2026"));
        et.setHintTextColor(G.pageInk(this, 0x99FFFFFF));
        et.setTextColor(com.r3.common.G.pageInk(this, 0xFFFFFFFF));
        et.setTextSize(15);
        et.setMinLines(3);
        et.setGravity(Gravity.TOP);
        et.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE
                | android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        et.setPadding(dp(16), dp(12), dp(16), dp(12));
        et.setBackground(T.card(this, 22));
        et.setText(sp.getString(nkey, ""));
        et.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
            public void onTextChanged(CharSequence s, int a, int b2, int c) {}
            public void afterTextChanged(android.text.Editable e) { sp.edit().putString(nkey, e.toString()).apply(); }
        });
        box.addView(et, new LinearLayout.LayoutParams(-1, -2));

        // relationship + email
        box.addView(T.section(this, com.r3.common.Loc.t("Relationship")));
        LinearLayout relg = T.group(this);
        Relations.R cur = Relations.of(this, in.id, in.number);
        T.add(this, relg, T.row(this, R.drawable.ic_heart, cur == null ? 0x998A8A85 : cur.color, com.r3.common.Loc.t("Related to you as"),
                cur == null ? com.r3.common.Loc.t("Not set") : cur.label(), () -> Relations.choose(this, k -> {
                    Relations.set(this, in.id, in.number, k.isEmpty() ? null : k);
                    build();
                })));
        T.add(this, relg, T.row(this, R.drawable.ic_palette, T.accent(this), com.r3.common.Loc.t("Customize relations & effects"), "",
                () -> startActivity(new Intent(this, RelationsActivity.class))));
        box.addView(relg);
        if (!in.emails.isEmpty()) {
            box.addView(T.section(this, com.r3.common.Loc.t("Email")));
            LinearLayout eg = T.group(this);
            for (String e : in.emails) {
                T.add(this, eg, T.row(this, R.drawable.ic_mail, T.accent(this), e, "", () -> {
                    try { startActivity(new Intent(Intent.ACTION_SENDTO, Uri.parse(com.r3.common.Loc.t("mailto:") + e))); } catch (Exception ignored) {}
                }));
            }
            box.addView(eg);
        }

        // controls
        box.addView(T.section(this, com.r3.common.Loc.t("Controls")));
        LinearLayout cg = T.group(this);
        T.add(this, cg, T.segment(this, com.r3.common.Loc.t("Show photo during calls"), new String[]{com.r3.common.Loc.t("Default"), com.r3.common.Loc.t("Show"), com.r3.common.Loc.t("Hide")}, sp.getInt("photo_" + key(), 0),
                v -> sp.edit().putInt("photo_" + key(), v).apply()));
        if (known) {
            T.add(this, cg, T.row(this, R.drawable.ic_music, 0xFFFF9F0A, com.r3.common.Loc.t("Custom ringtone"),
                    in.ringtone.isEmpty() ? com.r3.common.Loc.t("Default") : com.r3.common.Loc.t("Custom"), this::pickRingtone));
            T.add(this, cg, toggle(R.drawable.ic_voicemail, 0xFF5E5CE6, com.r3.common.Loc.t("Send calls to voicemail"), in.voicemail, on -> setVoicemail(on)));
        }
        T.add(this, cg, toggle(R.drawable.ic_ring, 0xFFFF9F0A, com.r3.common.Loc.t("Ring again if they call twice"),
                CallRules.ringAgain(this, in.number), on -> {
                    if (!on) { CallRules.setRingAgain(this, in.number, false); return; }
                    // Nothing is turned on before the person has read what it does.
                    Consent.askRing(this,
                            () -> {
                                CallRules.setRingAgain(this, in.number, true);
                                if (!Silence.allowed(this)) askDnd();
                                build();
                            },
                            this::build);
                }));
        TextView ringNote = G.tv(this, Consent.warningLine(), 12, Consent.muted(this));
        ringNote.setPadding(dp(58), 0, dp(14), dp(10));
        T.add(this, cg, ringNote);
        T.add(this, cg, toggle(R.drawable.ic_block, 0xFFFF453A, com.r3.common.Loc.t("Block this number"), in.blocked, on -> setBlocked(on)));
        T.add(this, cg, T.row(this, R.drawable.ic_copy, 0x998A8A85, com.r3.common.Loc.t("Copy number"), "", () -> {
            ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                    .setPrimaryClip(android.content.ClipData.newPlainText("number", com.r3.common.Numbers.copy(in.number)));
            Toast.makeText(this, com.r3.common.Loc.t("Copied"), Toast.LENGTH_SHORT).show();
        }));
        T.add(this, cg, T.row(this, known ? R.drawable.ic_edit : R.drawable.ic_person_add, T.accent(this),
                known ? com.r3.common.Loc.t("Edit contact") : com.r3.common.Loc.t("Add to contacts"), "", this::editContact));
        if (known) {
            View del = T.row(this, R.drawable.ic_delete, 0xFFFF453A, com.r3.common.Loc.t("Delete contact"), "", this::deleteContact);
            T.add(this, cg, del);
        }
        box.addView(cg);
    }

    private View action(int icon, String label, android.graphics.drawable.Drawable bg, Runnable r) { return action(icon, label, bg, false, r); }

    /** A circle button: white on a coloured circle, page ink on a plain white one - never white on white. */
    private int onCard() { return G.pageInk(this, 0xFFFFFFFF); }

    private View action(int icon, String label, android.graphics.drawable.Drawable bg, int tint, Runnable r) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(T.badge(this, icon, 56, 26, bg, tint));
        TextView l = G.tv(this, label, 12, G.pageInk(this, 0xFFFFFFFF));
        l.setGravity(Gravity.CENTER);
        l.setPadding(0, dp(6), 0, 0);
        c.addView(l, new LinearLayout.LayoutParams(-1, -2));
        c.setOnClickListener(v -> r.run());
        c.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        return c;
    }

    private View action(int icon, String label, android.graphics.drawable.Drawable bg, boolean onAccent, Runnable r) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(onAccent ? T.onAccent(T.badge(this, icon, 56, 26, bg, 0xFFFFFFFF)) : T.badge(this, icon, 56, 26, bg, onCard()));
        // The label sits on the page, not on the circle, so it follows the page's ink: white type
        // under the green call circle was invisible on the light page.
        TextView l = G.tv(this, label, 12, G.pageInk(this, 0xFFFFFFFF));
        if (onAccent && !G.inkPage(this)) l.setTextColor(0xFFFFFFFF);
        l.setGravity(Gravity.CENTER);
        l.setPadding(0, dp(6), 0, 0);
        c.addView(l, new LinearLayout.LayoutParams(-1, -2));
        c.setOnClickListener(v -> r.run());
        c.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        return c;
    }

    private View numberRow(String number, String label) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(10), dp(12), dp(10));
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        if (!label.isEmpty()) t.addView(G.tv(this, label, 12, G.pageInk(this, 0xB3FFFFFF)));
        t.addView(G.tv(this, com.r3.common.Numbers.show(number), 17, G.pageInk(this, 0xFFFFFFFF)));
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        View sms = T.badge(this, R.drawable.ic_sms, 38, 18, T.card(this, 19), G.pageInk(this, 0xFFFFFFFF));
        sms.setOnClickListener(v -> Dial.sms(this, number));
        row.addView(sms);
        View call = T.onAccent(T.badge(this, R.drawable.ic_call, 38, 18, G.circle(G.callGreen(this)), 0xFFFFFFFF));
        ((LinearLayout.LayoutParams) call.getLayoutParams()).leftMargin = dp(8);
        call.setOnClickListener(v -> Dial.call(this, number));
        row.addView(call);
        return row;
    }

    private View historyRow(int type, long date, long dur) {
        boolean missed = type == CallLog.Calls.MISSED_TYPE || type == CallLog.Calls.REJECTED_TYPE || type == CallLog.Calls.BLOCKED_TYPE;
        int icon = missed ? R.drawable.ic_missed : type == CallLog.Calls.OUTGOING_TYPE ? R.drawable.ic_out : R.drawable.ic_in;
        int color = missed ? 0xFFFF453A : type == CallLog.Calls.OUTGOING_TYPE ? T.accent(this) : G.callGreen(this);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(16), dp(10), dp(16), dp(10));
        row.addView(T.badge(this, icon, 30, 16, G.circle(color), 0xFFFFFFFF));
        LinearLayout t = new LinearLayout(this);
        t.setOrientation(LinearLayout.VERTICAL);
        t.setPadding(dp(12), 0, 0, 0);
        t.addView(G.tv(this, missed ? com.r3.common.Loc.t("Missed call") : type == CallLog.Calls.OUTGOING_TYPE ? com.r3.common.Loc.t("Outgoing call") : com.r3.common.Loc.t("Incoming call"), 15,
                missed ? RowSkin.missedInk(this) : G.pageInk(this, 0xFFFFFFFF)));
        t.addView(G.tv(this, DateUtils.formatDateTime(this, date, DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_TIME | DateUtils.FORMAT_ABBREV_MONTH), 12, G.pageInk(this, 0xB3FFFFFF)));
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        if (dur > 0) row.addView(G.tv(this, String.format(Locale.US, com.r3.common.Loc.t("%d:%02d"), dur / 60, dur % 60), 13, G.pageInk(this, 0xCCFFFFFF)));
        return row;
    }

    private interface BoolCb { void on(boolean b); }

    /** The switch cannot do its job on a silent phone without this access, so it is asked for on the spot. */
    private void askDnd() {
        new android.app.AlertDialog.Builder(this)
                .setTitle(com.r3.common.Loc.t("Do Not Disturb access"))
                .setMessage(com.r3.common.Loc.t("For the ringer to come back when this contact calls twice, 3R Phone needs access to Do Not Disturb. Without it the call still arrives, but it stays silent."))
                .setPositiveButton(com.r3.common.Loc.t("Open settings"), (d, w) -> Silence.ask(this))
                .setNegativeButton(com.r3.common.Loc.t("Later"), null)
                .show();
    }


    /** Which corner the VIP mark takes: 0 top-start, 1 top-end, 2 a pill on the photo's lower edge. */
    static int vipPlace = 1;

    private android.widget.FrameLayout.LayoutParams vipWhere() {
        int size = dp(38);
        android.widget.FrameLayout.LayoutParams l;
        if (vipPlace == 2) {
            l = new android.widget.FrameLayout.LayoutParams(dp(46), dp(22), Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
            l.bottomMargin = -dp(11);
        } else {
            l = new android.widget.FrameLayout.LayoutParams(size, size,
                    Gravity.TOP | (vipPlace == 0 ? Gravity.START : Gravity.END));
            l.topMargin = dp(2);
            if (vipPlace == 0) l.leftMargin = -dp(4); else l.rightMargin = -dp(4);
        }
        return l;
    }

    /**
     * The VIP control: a small round badge on the corner of the photo. Off, it is a quiet outline
     * star; on, the gold star with the same gold fill the log uses. It never touches Favorite.
     */
    private View vipMark(final Info in) {
        final boolean on = Vip.has(this, in.number);
        LinearLayout pill = new LinearLayout(this);
        pill.setGravity(Gravity.CENTER);
        pill.setOrientation(LinearLayout.HORIZONTAL);
        if (on) pill.setBackground(G.round(this, vipPlace == 2 ? 13 : 19, Vip.GOLD));
        else pill.setBackground(T.card(this, vipPlace == 2 ? 13 : 19));
        android.widget.ImageView star = new android.widget.ImageView(this);
        star.setImageResource(on ? R.drawable.ic_star : R.drawable.ic_star_border);
        star.setColorFilter(on ? G.fg(this, 0xFFFFFFFF) : G.pageInk(this, 0x99000000));
        int starDp = vipPlace == 2 ? 15 : 20;
        pill.addView(star, new LinearLayout.LayoutParams(dp(starDp), dp(starDp)));
        if (vipPlace == 2) {
            TextView t = G.tv(this, "VIP", 10, on ? 0xFFFFFFFF : G.pageInk(this, 0x8AFFFFFF));
            t.setTypeface(com.r3.common.Loc.bold());
            t.setPadding(dp(2), 0, dp(6), 0);
            pill.addView(t);
        }
        pill.setTag("vip:mark");
        pill.setOnClickListener(v -> {
            Vip.set(this, in.number, !Vip.has(this, in.number));
            build();
        });
        return pill;
    }

    private View toggle(int icon, int color, String title, boolean checked, BoolCb cb) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(14), dp(8), dp(14), dp(8));
        row.addView(T.badge(this, icon, 30, 18, G.round(this, 8, color), 0xFFFFFFFF));
        TextView t = G.tv(this, title, 16, G.pageInk(this, 0xFFFFFFFF));
        t.setPadding(dp(14), 0, dp(6), 0);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        T.Toggle sw = new T.Toggle(this);
        sw.setChecked(checked);
        sw.setOnChange(v -> cb.on(v == 1));
        row.addView(sw);
        row.setOnClickListener(v -> sw.toggle());
        return row;
    }

    // ---------------- actions ----------------
    private void toggleFav() {
        android.content.ContentValues v = new android.content.ContentValues();
        v.put(ContactsContract.Contacts.STARRED, info.starred ? 0 : 1);
        try {
            getContentResolver().update(android.content.ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, info.id), v, null, null);
        } catch (Exception ignored) {}
        load();
    }

    private void clearHistory() {
        new AlertDialog.Builder(this).setTitle(com.r3.common.Loc.t("Clear call history?")).setPositiveButton(com.r3.common.Loc.t("Clear"), (d, w) -> {
            try {
                for (String[] x : info.numbers)
                    getContentResolver().delete(CallLog.Calls.CONTENT_URI, CallLog.Calls.NUMBER + "=?", new String[]{x[0]});
            } catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("Allow call-log access first"), Toast.LENGTH_SHORT).show(); }
            load();
        }).setNegativeButton(com.r3.common.Loc.t("Cancel"), null).show();
    }

    private void editContact() {
        if (info.id <= 0) {
            startActivity(new Intent(this, SaveContactActivity.class).putExtra("number", info.number));
            return;
        }
        startActivity(new Intent(this, ContactEditActivity.class).putExtra("id", info.id)
                .putExtra("number", info.number).putExtra("name", info.name));
    }

    private boolean needWrite() {
        if (has(Manifest.permission.WRITE_CONTACTS)) return false;
        requestPermissions(new String[]{Manifest.permission.WRITE_CONTACTS}, 3);
        return true;
    }

    private void pickRingtone() {
        if (needWrite()) return;
        Intent i = new Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true);
        if (!info.ringtone.isEmpty()) i.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, Uri.parse(info.ringtone));
        startActivityForResult(i, 11);
    }

    @Override protected void onActivityResult(int rc, int res, Intent d) {
        super.onActivityResult(rc, res, d);
        if (rc == 11 && res == RESULT_OK && d != null && info != null && info.id > 0) {
            Uri u = d.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);
            try {
                ContentValues v = new ContentValues();
                v.put(ContactsContract.Contacts.CUSTOM_RINGTONE, u == null ? null : u.toString());
                getContentResolver().update(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, info.id), v, null, null);
            } catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("Could not save ringtone"), Toast.LENGTH_SHORT).show(); }
            load();
        }
    }

    private void setVoicemail(boolean on) {
        if (needWrite()) { build(); return; }
        try {
            ContentValues v = new ContentValues();
            v.put(ContactsContract.Contacts.SEND_TO_VOICEMAIL, on ? 1 : 0);
            getContentResolver().update(ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, info.id), v, null, null);
        } catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("Could not change"), Toast.LENGTH_SHORT).show(); }
    }

    private void setBlocked(boolean on) {
        try {
            if (on) {
                ContentValues v = new ContentValues();
                v.put(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, info.number);
                getContentResolver().insert(BlockedNumberContract.BlockedNumbers.CONTENT_URI, v);
            } else BlockedNumberContract.unblock(this, info.number);
        } catch (Exception e) {
            Toast.makeText(this, com.r3.common.Loc.t("Set 3R Phone as the default Phone app to block numbers"), Toast.LENGTH_LONG).show();
            build();
        }
    }

    private void deleteContact() {
        if (needWrite()) return;
        new AlertDialog.Builder(this).setTitle(com.r3.common.Loc.t("Delete ") + (info.name.isEmpty() ? "contact" : info.name) + "?")
                .setPositiveButton(com.r3.common.Loc.t("Delete"), (d, w) -> {
                    try {
                        getContentResolver().delete(ContactsContract.Contacts.getLookupUri(info.id, info.lookup), null, null);
                        finish();
                    } catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("Could not delete"), Toast.LENGTH_SHORT).show(); }
                }).setNegativeButton(com.r3.common.Loc.t("Cancel"), null).show();
    }
}
