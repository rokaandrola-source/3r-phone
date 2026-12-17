package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * Design preview only, nothing here ships: the feedback form drawn in the app's own look, at a real
 * phone size, in the three languages and in the calm and glass themes, plus the "it arrived" state.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class FeedbackPreview {

    /** The app's activities wrap their base context for language; the preview has to do the same. */
    public static class Shell extends Activity {
        @Override protected void attachBaseContext(android.content.Context base) {
            super.attachBaseContext(Loc.wrap(base));
        }
    }


    private static final String[] LANGS = {"en", "ar", "arz"};

    private static void prefs(String lang, int theme) {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", lang).putInt("theme", theme).putInt("accent", 6).putInt("wall", 0).apply();
        RuntimeEnvironment.setQualifiers(("ar".equals(lang) || "arz".equals(lang))
                ? "ar-rEG-w411dp-h891dp-xhdpi" : "w411dp-h891dp-xhdpi");
    }

    @Test public void formCalmThree() throws Exception {
        for (String l : LANGS) { prefs(l, 3); shot(form(l, false), "fb-form-calm-" + l); }
    }

    @Test public void formGlassAr() throws Exception {
        prefs("ar", 0); shot(form("ar", false), "fb-form-glass-ar");
    }

    @Test public void sentThree() throws Exception {
        String[] kinds = {Loc.t("Suggestion"), Loc.t("Complaint"), Loc.t("Question")};
        for (int k = 0; k < 3; k++) { prefs("arz", 3); shot(form("arz", true, k), "fb-sent-arz-" + k); }
        prefs("ar", 3); shot(form("ar", true, 1), "fb-sent-ar-1");
        prefs("en", 3); shot(form("en", true, 1), "fb-sent-en-1");
    }

    /** The form as it would look: header, the three kinds, the box, the picture slot, the send button. */
    private Activity form(String lang, boolean sent) throws Exception { return form(lang, sent, 0); }

    private Activity form(String lang, boolean sent, int kind) throws Exception {
        int kindSel = sent ? kind : 0;
        Activity a = Robolectric.buildActivity(Shell.class).setup().get();
        G.style(a);
        FrameLayout root = new FrameLayout(a);
        T.root(a, root);
        ScrollView sv = new ScrollView(a);
        sv.setVerticalScrollBarEnabled(false);
        G.insets(root, sv);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 40));
        sv.addView(box);

        LinearLayout head = new LinearLayout(a);
        head.setGravity(Gravity.CENTER_VERTICAL);
        View back = T.badge(a, R.drawable.ic_back, 44, 20, T.card(a, 22), 0xFFFFFFFF);
        head.addView(back);
        TextView title = G.tv(a, Loc.t("Suggestion or complaint"), 20, 0xFFFFFFFF);
        title.setTypeface(Loc.bold());
        title.setGravity(Gravity.CENTER);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(new View(a), new LinearLayout.LayoutParams(dp(a, 44), dp(a, 1)));
        box.addView(head, new LinearLayout.LayoutParams(-1, -2));

        if (sent) {
            box.addView(sentCard(a, kind));
        } else {
            TextView sub = G.tv(a, Loc.t("Tell us what is on your mind. Every message is read."), 13, 0x99000000);
            sub.setGravity(Gravity.CENTER);
            sub.setPadding(0, dp(a, 8), 0, dp(a, 4));
            box.addView(sub);

            box.addView(T.section(a, Loc.t("What is it about?")));
            LinearLayout kindCard = T.group(a);
            LinearLayout pillRow = new LinearLayout(a);
            pillRow.setPadding(dp(a, 5), dp(a, 5), dp(a, 5), dp(a, 5));
            pillRow.setBackground(G.round(a, 16, G.calm(a) ? 0x0F000000 : 0x33000000));
            String[] kinds = {Loc.t("Suggestion"), Loc.t("Complaint"), Loc.t("Question")};
            for (int i = 0; i < kinds.length; i++) {
                TextView p = new TextView(a);
                p.setText(kinds[i]);
                p.setTextSize(14);
                p.setTextColor(i == kindSel ? 0xFFFFFFFF : (G.calm(a) ? 0xFF1B1B1B : 0xFFFFFFFF));
                p.setGravity(Gravity.CENTER);
                p.setSingleLine(true);
                p.setTypeface(i == kindSel ? Loc.bold() : Loc.regular());
                p.setPadding(dp(a, 4), dp(a, 12), dp(a, 4), dp(a, 12));
                if (i == kindSel) p.setBackground(G.round(a, 13, T.accent(a)));
                pillRow.addView(p, new LinearLayout.LayoutParams(0, -2, 1f));
            }
            kindCard.addView(pillRow, new LinearLayout.LayoutParams(-1, -2));
            box.addView(kindCard, new LinearLayout.LayoutParams(-1, -2));

            box.addView(T.section(a, Loc.t("Your message")));
            LinearLayout card = T.group(a);
            EditText body = Loc.edit(a);
            body.setHint(Loc.t("Write here…"));
            body.setHintTextColor(G.fg(a, 0x99000000));
            body.setTextColor(G.fg(a, 0xFFFFFFFF));
            body.setTypeface(Loc.regular());
            body.setTextSize(15);
            body.setBackground(null);
            body.setMinLines(4);
            body.setGravity(Gravity.TOP | Gravity.START);
            body.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 4));
            card.addView(body, new LinearLayout.LayoutParams(-1, -2));
            String sample = Loc.t("The keypad is hard to read in the sun.");
            body.setText(sample);
            TextView count = G.tv(a, sample.length() + " / 1000", 11, 0x99000000);
            count.setTextDirection(View.TEXT_DIRECTION_LTR);
            count.setGravity(Gravity.END);
            // live: the number follows the text as it is typed, never only on send
            body.addTextChangedListener(new android.text.TextWatcher() {
                public void beforeTextChanged(CharSequence x, int i, int j, int k) {}
                public void onTextChanged(CharSequence x, int i, int j, int k) {
                    count.setText(x.length() + " / 1000");
                }
                public void afterTextChanged(android.text.Editable x) {}
            });
            count.setPadding(dp(a, 14), 0, dp(a, 14), dp(a, 10));
            card.addView(count, new LinearLayout.LayoutParams(-1, -2));
            box.addView(card);

            box.addView(T.section(a, Loc.t("How we reach you (optional)")));
            LinearLayout ph = T.group(a);
            LinearLayout prow = new LinearLayout(a);
            prow.setGravity(Gravity.CENTER_VERTICAL);
            prow.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
            prow.addView(T.badge(a, R.drawable.ic_call, 40, 18, G.round(a, 13, 0x1A7EA69B), T.accent(a)));
            EditText phone = Loc.edit(a);
            phone.setHint(Loc.t("Mobile number — optional"));
            phone.setHintTextColor(G.fg(a, 0x99000000));
            phone.setTextColor(G.fg(a, 0xFFFFFFFF));
            phone.setTypeface(Loc.regular());
            phone.setTextSize(15);
            phone.setBackground(null);
            phone.setTextDirection(View.TEXT_DIRECTION_LTR);
            phone.setPadding(dp(a, 12), 0, dp(a, 6), 0);
            prow.addView(phone, new LinearLayout.LayoutParams(0, -2, 1f));
            T.add(a, ph, prow);
            box.addView(ph);

            box.addView(T.section(a, Loc.t("A picture (optional)")));
            LinearLayout pic = T.group(a);
            LinearLayout slot = new LinearLayout(a);
            slot.setGravity(Gravity.CENTER_VERTICAL);
            slot.setPadding(dp(a, 14), dp(a, 14), dp(a, 14), dp(a, 14));
            View add = T.badge(a, R.drawable.ic_camera, 44, 20, G.round(a, 14, 0x1A7EA69B), T.accent(a));
            slot.addView(add);
            TextView addT = G.tv(a, Loc.t("Add a picture"), 15, 0xFFFFFFFF);
            addT.setTypeface(Loc.bold());
            addT.setPadding(dp(a, 12), 0, 0, 0);
            slot.addView(addT, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView from = G.tv(a, Loc.t("Camera or gallery"), 12, 0x99000000);
            slot.addView(from);
            T.add(a, pic, slot);
            box.addView(pic);

            TextView send = G.tv(a, Loc.t("Send"), 16, 0xFFFFFFFF);
            send.setTypeface(Loc.bold());
            send.setGravity(Gravity.CENTER);
            send.setPadding(dp(a, 16), dp(a, 15), dp(a, 16), dp(a, 15));
            send.setBackground(G.round(a, 18, T.accent(a)));
            T.onAccent(send);
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
            sl.topMargin = dp(a, 16);
            box.addView(send, sl);

            TextView fine = G.tv(a, Loc.t("It goes straight to the developer. Nothing is shared with anyone."), 11, 0x99000000);
            fine.setGravity(Gravity.CENTER);
            fine.setPadding(dp(a, 6), dp(a, 10), dp(a, 6), 0);
            box.addView(fine);
        }

        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        a.setContentView(root);
        return a;
    }

    private View sentCard(Activity a, int kind) {
        String[] texts = {
                "Thanks for the suggestion, and for taking the time to think with us. Suggestions like this are what make the app better.",
                "We've got your complaint, and we're sorry something let you down. We read these carefully and will get back to you as soon as we can.",
                "We've got your question, and we'll get back to you as soon as we can."};
        String[] heads = {"Suggestion", "Complaint", "Question"};
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.setBackground(T.card(a, 22));
        c.setPadding(dp(a, 20), dp(a, 34), dp(a, 20), dp(a, 30));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, -2);
        cp.topMargin = dp(a, 20);
        c.setLayoutParams(cp);
        c.addView(T.badge(a, R.drawable.ic_check, 64, 30, G.round(a, 32, 0x1A7EA69B), T.accent(a)));
        TextView t1 = G.tv(a, Loc.t(heads[kind]) + " · " + Loc.t("Sent"), 13, 0x99000000);
        t1.setGravity(Gravity.CENTER);
        c.addView(t1);
        TextView t1b = G.tv(a, Loc.t("It reached us, thank you"), 18, 0xFFFFFFFF);
        t1b.setTypeface(Loc.bold());
        t1b.setGravity(Gravity.CENTER);
        t1b.setPadding(0, dp(a, 10), 0, dp(a, 8));
        c.addView(t1b);
        TextView t2 = G.tv(a, Loc.t(texts[kind]), 14, 0xCC000000);
        t2.setGravity(Gravity.CENTER);
        c.addView(t2);
        TextView ok = G.tv(a, Loc.t("Done"), 16, 0xFFFFFFFF);
        ok.setTypeface(Loc.bold());
        ok.setGravity(Gravity.CENTER);
        ok.setPadding(dp(a, 16), dp(a, 14), dp(a, 16), dp(a, 14));
        ok.setBackground(G.round(a, 18, T.accent(a)));
        T.onAccent(ok);
        LinearLayout.LayoutParams okp = new LinearLayout.LayoutParams(-1, -2);
        okp.topMargin = dp(a, 22);
        c.addView(ok, okp);
        return c;
    }

    private int dp(Activity a, float v) { return G.dp(a, v); }


    private void shot(Activity a, String name) throws Exception {
        View decor = a.getWindow().getDecorView();
        if (Build.VERSION.SDK_INT >= 29) {
            int top = Math.round(24 * a.getResources().getDisplayMetrics().density);
            int bottom = Math.round(48 * a.getResources().getDisplayMetrics().density);
            WindowInsets ins = new WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.systemBars(), android.graphics.Insets.of(0, top, 0, bottom))
                    .build();
            decor.dispatchApplyWindowInsets(ins);
        }
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));
        File out = new File("/tmp/lang/" + name + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath());
    }
}
