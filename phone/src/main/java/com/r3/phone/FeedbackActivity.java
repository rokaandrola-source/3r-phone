package com.r3.phone;

import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * «اقتراح أو شكوى»: one screen, three kinds, one box, an optional number, an optional picture.
 *
 * Nothing technical is asked of the person: pick what it is, write, add a picture if it helps, send.
 * The counter follows the typing, and the confirmation says what happened to that kind of message.
 */
public class FeedbackActivity extends Activity {

    /** The most a message can be; the counter shows it and the send stops there. */
    static final int MAX = 1000;

    private static final String[] KINDS = {"Suggestion", "Complaint", "Question"};

    /** The approved sentence for each kind, shown once the message has gone. */
    private static final String[] SENT = {
            "Thanks for the suggestion, and for taking the time to think with us. Suggestions like this are what make the app better.",
            "We've got your complaint, and we're sorry something let you down. We read these carefully and will get back to you as soon as we can.",
            "We've got your question, and we'll get back to you as soon as we can."};

    private int kind = 0;
    private TextView counter;
    private EditText body;
    private EditText phoneField;
    private TextView picLabel;
    private String picB64 = "";
    private FrameLayout host;

    private int dp(float v) { return G.dp(this, v); }

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    /** Secondary ink that stays readable on the solid page in every theme: muted grey on white, muted white on dark. */
    private int muted() { return T.mode(this) == 3 ? 0x99000000 : 0xB3FFFFFF; }
    private int mutedStrong() { return T.mode(this) == 3 ? 0xCC000000 : 0xE6FFFFFF; }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Tour.attach(this, Tour.FEEDBACK);
        G.style(this);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        // The form is read, not looked at: nothing on it is allowed to sit on the wallpaper.
        sv.setBackgroundColor(T.opaquePage(this));
        G.insets(root, sv);
        host = new FrameLayout(this);
        sv.addView(host);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        com.r3.common.Feedback.flush(this);   // anything written offline goes out now
        showForm();
    }

    private void showForm() {
        LinearLayout box = page();
        host.removeAllViews();
        host.addView(box);

        TextView sub = G.tv(this, Loc.t("Tell us what is on your mind. Every message is read."), 13, muted());
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, dp(8), 0, dp(4));
        box.addView(sub);

        // ---- what it is about: three pills, side by side, never a dropdown ----
        box.addView(T.section(this, Loc.t("What is it about?")));
        LinearLayout kindCard = T.group(this);
        LinearLayout pills = new LinearLayout(this);
        pills.setPadding(dp(5), dp(5), dp(5), dp(5));
        pills.setBackground(G.round(this, 16, G.calm(this) ? 0x0F000000 : 0x33000000));
        for (int i = 0; i < KINDS.length; i++) {
            final int idx = i;
            TextView p = new TextView(this);
            p.setText(Loc.t(KINDS[i]));
            p.setTextSize(14);
            p.setGravity(Gravity.CENTER);
            p.setSingleLine(true);
            p.setTypeface(i == kind ? Loc.bold() : Loc.regular());
            p.setPadding(dp(4), dp(12), dp(4), dp(12));
            if (i == kind) {
                p.setBackground(G.round(this, 13, T.accent(this)));
                p.setTextColor(0xFFFFFFFF);
            } else {
                p.setTextColor(G.fg(this, 0xFFFFFFFF));
            }
            p.setOnClickListener(v -> { kind = idx; showForm(); });
            pills.addView(p, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        kindCard.addView(pills, new LinearLayout.LayoutParams(-1, -2));
        box.addView(kindCard, new LinearLayout.LayoutParams(-1, -2));

        // ---- the message, with a counter that moves as it is typed ----
        box.addView(T.section(this, Loc.t("Your message")));
        LinearLayout card = T.group(this);
        body = Loc.edit(this);
        body.setHint(Loc.t("Write here…"));
        body.setHintTextColor(muted());
        body.setTextColor(G.fg(this, 0xFFFFFFFF));
        body.setTextSize(15);
        body.setBackground(null);
        body.setGravity(Gravity.TOP | Gravity.START);
        body.setMinLines(5);
        body.setPadding(dp(14), dp(12), dp(14), dp(4));
        card.addView(body, new LinearLayout.LayoutParams(-1, -2));
        counter = G.tv(this, "0 / " + MAX, 11, muted());
        counter.setTextDirection(View.TEXT_DIRECTION_LTR);   // used / limit, in that order in every language
        counter.setGravity(Gravity.END);
        counter.setPadding(dp(14), 0, dp(14), dp(10));
        card.addView(counter, new LinearLayout.LayoutParams(-1, -2));
        body.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
            public void onTextChanged(CharSequence s, int a, int b2, int c) {
                if (counter != null) counter.setText(s.length() + " / " + MAX);
            }
            public void afterTextChanged(Editable e) {}
        });
        box.addView(card);

        // ---- how to reach them, honestly optional ----
        box.addView(T.section(this, Loc.t("How we reach you (optional)")));
        LinearLayout ph = T.group(this);
        LinearLayout prow = new LinearLayout(this);
        prow.setGravity(Gravity.CENTER_VERTICAL);
        prow.setPadding(dp(14), dp(12), dp(14), dp(12));
        prow.addView(T.badge(this, R.drawable.ic_call, 40, 18, G.round(this, 13, 0x1A7EA69B), T.accent(this)));
        phoneField = Loc.edit(this);
        phoneField.setHint(Loc.t("Mobile number — optional"));
        phoneField.setHintTextColor(muted());
        phoneField.setTextColor(G.fg(this, 0xFFFFFFFF));
        phoneField.setTextSize(15);
        phoneField.setBackground(null);
        phoneField.setTextDirection(View.TEXT_DIRECTION_LTR);
        phoneField.setInputType(android.text.InputType.TYPE_CLASS_PHONE);
        phoneField.setPadding(dp(12), 0, dp(6), 0);
        prow.addView(phoneField, new LinearLayout.LayoutParams(0, -2, 1f));
        T.add(this, ph, prow);
        box.addView(ph);

        // ---- a picture, clearly optional ----
        box.addView(T.section(this, Loc.t("A picture (optional)")));
        LinearLayout pic = T.group(this);
        LinearLayout slot = new LinearLayout(this);
        slot.setGravity(Gravity.CENTER_VERTICAL);
        slot.setPadding(dp(14), dp(14), dp(14), dp(14));
        slot.addView(T.badge(this, R.drawable.ic_camera, 44, 20, G.round(this, 14, 0x1A7EA69B), T.accent(this)));
        TextView addT = G.tv(this, Loc.t("Add a picture"), 15, 0xFFFFFFFF);
        addT.setTypeface(Loc.bold());
        addT.setPadding(dp(12), 0, 0, 0);
        slot.addView(addT, new LinearLayout.LayoutParams(0, -2, 1f));
        picLabel = G.tv(this, Loc.t("Camera or gallery"), 12, muted());
        slot.addView(picLabel);
        slot.setOnClickListener(v -> pickPicture());
        T.add(this, pic, slot);
        box.addView(pic);

        TextView send = G.tv(this, Loc.t("Send"), 16, 0xFFFFFFFF);
        send.setTypeface(Loc.bold());
        send.setGravity(Gravity.CENTER);
        send.setPadding(dp(16), dp(15), dp(16), dp(15));
        send.setBackground(G.round(this, 18, T.accent(this)));
        T.onAccent(send);
        send.setOnClickListener(v -> submit());
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.topMargin = dp(16);
        box.addView(send, sl);

        TextView fine = G.tv(this, Loc.t("It goes straight to the developer. Nothing is shared with anyone."), 11, muted());
        fine.setGravity(Gravity.CENTER);
        fine.setPadding(dp(6), dp(10), dp(6), 0);
        box.addView(fine);
    }

    /** Opens the phone's own picture picker. The picture is shrunk before it is sent. */
    private void pickPicture() {
        try {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            startActivityForResult(i, 71);
        } catch (Exception ignored) {}
    }

    @Override protected void onActivityResult(int req, int res, android.content.Intent data) {
        super.onActivityResult(req, res, data);
        if (req != 71 || res != RESULT_OK || data == null || data.getData() == null) return;
        try {
            android.graphics.Bitmap bm = android.provider.MediaStore.Images.Media
                    .getBitmap(getContentResolver(), data.getData());
            picB64 = encode(bm);
            if (picLabel != null) picLabel.setText(Loc.t("Picture ready"));
        } catch (Exception ignored) {}
    }

    /** A picture big enough to read, small enough to send: longest side 1280, JPEG 80. */
    private static String encode(android.graphics.Bitmap src) {
        int w = src.getWidth(), h = src.getHeight(), max = 1280;
        if (w > max || h > max) {
            float f = Math.min(max / (float) w, max / (float) h);
            src = android.graphics.Bitmap.createScaledBitmap(src, Math.round(w * f), Math.round(h * f), true);
        }
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        src.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, out);
        return android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP);
    }

    /** Sends what was written, then shows the confirmation. Nothing is asked twice. */
    private void submit() {
        String txt = body == null ? "" : body.getText().toString().trim();
        if (txt.length() < 3) {
            if (body != null) body.requestFocus();
            return;
        }
        String t = kind == 1 ? "c" : kind == 2 ? "q" : "s";
        String num = phoneField == null ? "" : phoneField.getText().toString().trim();
        com.r3.common.Feedback.send(this, t, txt, num, picB64);
        showSent();
    }

    /** The confirmation: a big tick, the kind, the approved sentence, one way back. */
    void showSent() {
        LinearLayout box = page();
        host.removeAllViews();
        host.addView(box);
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setBackground(T.card(this, 22));
        c.setPadding(dp(20), dp(34), dp(20), dp(30));
        c.addView(T.badge(this, R.drawable.ic_check, 64, 30, G.round(this, 32, 0x1A7EA69B), T.accent(this)));
        TextView small = G.tv(this, Loc.t(KINDS[kind]) + "  \u00b7  " + Loc.t("Sent"), 12, muted());
        small.setGravity(Gravity.CENTER);
        small.setPadding(0, dp(14), 0, dp(6));
        c.addView(small);
        TextView head = G.tv(this, Loc.t("It reached us, thank you"), 18, 0xFFFFFFFF);
        head.setTypeface(Loc.bold());
        head.setGravity(Gravity.CENTER);
        c.addView(head);
        TextView text = G.tv(this, Loc.t(SENT[kind]), 14, mutedStrong());
        text.setGravity(Gravity.CENTER);
        text.setPadding(0, dp(10), 0, 0);
        c.addView(text);
        TextView ok = G.tv(this, Loc.t("Done"), 16, 0xFFFFFFFF);
        ok.setTypeface(Loc.bold());
        ok.setGravity(Gravity.CENTER);
        ok.setPadding(dp(16), dp(14), dp(16), dp(14));
        ok.setBackground(G.round(this, 18, T.accent(this)));
        T.onAccent(ok);
        ok.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams okp = new LinearLayout.LayoutParams(-1, -2);
        okp.topMargin = dp(22);
        c.addView(ok, okp);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = dp(18);
        box.addView(c, cp);
    }

    /** Header, then an empty column the caller fills. */
    private LinearLayout page() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(10), dp(14), dp(40));
        // An opaque page under every line: the title, the labels and the counter are solid ink on
        // solid colour in the calm theme and in the glass theme over his own picture alike.
        box.setBackgroundColor(T.opaquePage(this));

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        View back = T.badge(this, R.drawable.ic_back, 44, 20, T.card(this, 22), com.r3.common.G.pageInk(this, 0xFFFFFFFF));
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView title = G.tv(this, Loc.t("Suggestion or complaint"), 20, 0xFFFFFFFF);
        title.setTypeface(Loc.bold());
        title.setGravity(Gravity.CENTER);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(new View(this), new LinearLayout.LayoutParams(dp(44), dp(1)));
        box.addView(head, new LinearLayout.LayoutParams(-1, -2));
        return box;
    }

    @Override protected void onPause() { Tour.detach(this); super.onPause(); }
}
