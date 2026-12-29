package com.r3.phone;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.telephony.TelephonyManager;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.r3.common.G;
import com.r3.common.Loc;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The card he can show instead of reading his number out loud: name, number and a square that any
 * camera turns back into a contact. The square is drawn by {@link Qr}, nothing is sent anywhere.
 */
public class MyCardActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    static final String K_NAME = "cardName";
    static final String K_NUMBER = "cardNumber";

    private SharedPreferences sp;
    private ImageView square;
    private TextView hint;
    private String name = "", number = "";
    private int dp(float v) { return G.dp(this, v); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        sp = T.sp(this);
        name = sp.getString(K_NAME, "");
        number = sp.getString(K_NUMBER, "");
        if (number.isEmpty()) number = line1();

        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, col);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(12), dp(16), dp(6));
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), com.r3.common.G.pageInk(this, 0xFFFFFFFF));
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView t = G.tv(this, Loc.t("My card"), 20, 0xFFFFFFFF);
        t.setTypeface(Loc.bold());
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView share = G.tv(this, Loc.t("Share"), 14, 0xFFFFFFFF);
        share.setTypeface(Loc.bold());
        share.setGravity(Gravity.CENTER);
        share.setPadding(dp(18), dp(9), dp(18), dp(9));
        share.setBackground(T.accentBg(this, 20));
        share.setOnClickListener(v -> shareCard());
        head.addView(share);
        col.addView(head);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(30));
        sv.addView(box);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setBackground(T.card(this, 22));
        card.setPadding(dp(18), dp(20), dp(18), dp(18));

        TextView title = G.tv(this, name.isEmpty() ? Loc.t("3R Phone") : name, 22, 0xFFFFFFFF);
        title.setTypeface(Loc.bold());
        title.setGravity(Gravity.CENTER);
        card.addView(title);

        TextView num = G.tv(this, number.isEmpty() ? Loc.t("Write your number first") : number, 17, G.pageInk(this, 0x99F2F4F8));
        num.setGravity(Gravity.CENTER);
        num.setPadding(0, dp(4), 0, dp(14));
        card.addView(num);

        square = new ImageView(this);
        square.setAdjustViewBounds(true);
        card.addView(square, new LinearLayout.LayoutParams(dp(230), dp(230)));

        hint = G.tv(this, Loc.t("Point any camera at the square and the number lands in their phone"),
                12, G.pageInk(this, 0x99F2F4F8));
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(14), 0, 0);
        card.addView(hint);
        box.addView(card);

        box.addView(section(Loc.t("The name on the card")));
        EditText nameIn = Loc.edit(this);
        nameIn.setText(name);
        nameIn.setHint(Loc.t("Your name"));
        nameIn.setTextColor(G.pageInk(this, 0xFFF2F4F8));
        nameIn.setHintTextColor(G.pageInk(this, 0x99F2F4F8));
        nameIn.setBackground(T.card(this, 14));
        nameIn.setPadding(dp(14), dp(12), dp(14), dp(12));
        nameIn.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
            public void onTextChanged(CharSequence s, int a, int b2, int c) {}
            public void afterTextChanged(Editable e) {
                name = e.toString().trim();
                sp.edit().putString(K_NAME, name).apply();
                title.setText(name.isEmpty() ? Loc.t("3R Phone") : name);
                draw();
            }
        });
        box.addView(nameIn);

        box.addView(section(Loc.t("The number on the card")));
        EditText numIn = Loc.edit(this);
        numIn.setText(number);
        numIn.setHint(Loc.t("Your number"));
        numIn.setInputType(InputType.TYPE_CLASS_PHONE);
        numIn.setTextColor(G.pageInk(this, 0xFFF2F4F8));
        numIn.setHintTextColor(G.pageInk(this, 0x99F2F4F8));
        numIn.setBackground(T.card(this, 14));
        numIn.setPadding(dp(14), dp(12), dp(14), dp(12));
        numIn.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
            public void onTextChanged(CharSequence s, int a, int b2, int c) {}
            public void afterTextChanged(Editable e) {
                number = e.toString().trim();
                sp.edit().putString(K_NUMBER, number).apply();
                num.setText(number.isEmpty() ? Loc.t("Write your number first") : number);
                draw();
            }
        });
        box.addView(numIn);
        setContentView(root);
        draw();
    }

    private void draw() {
        if (number.isEmpty()) { square.setImageDrawable(null); return; }
        Bitmap b = qrBitmap(vcard(), dp(230));
        if (b != null) square.setImageBitmap(b);
    }

    private String vcard() {
        return "BEGIN:VCARD\nVERSION:3.0\nFN:" + (name.isEmpty() ? "3R Phone" : name)
                + "\nTEL;TYPE=CELL:" + number + "\nEND:VCARD";
    }

    private Bitmap qrBitmap(String text, int px) {
        boolean[][] m = Qr.encode(text);
        if (m == null) return null;
        int n = m.length, quiet = 4, total = n + quiet * 2;
        int scale = Math.max(2, px / total);
        int size = total * scale;
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        int[] pix = new int[size * size];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int mx = x / scale - quiet, my = y / scale - quiet;
                boolean dark = mx >= 0 && my >= 0 && mx < n && my < n && m[my][mx];
                pix[y * size + x] = dark ? 0xFF111111 : 0xFFFFFFFF;
            }
        }
        bmp.setPixels(pix, 0, size, 0, 0, size, size);
        return bmp;
    }

    private void shareCard() {
        if (number.isEmpty()) {
            Toast.makeText(this, Loc.t("Write your number first"), Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Bitmap b = qrBitmap(vcard(), dp(230));
            if (b == null) return;
            File dir = new File(getCacheDir(), "card");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, "3r-card.png");
            FileOutputStream o = new FileOutputStream(f);
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            Uri u = FileProvider.getUriForFile(this, getPackageName() + ".files", f);
            Intent i = new Intent(Intent.ACTION_SEND).setType("image/png")
                    .putExtra(Intent.EXTRA_STREAM, u)
                    .putExtra(Intent.EXTRA_TEXT, vcard())
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, Loc.t("Share the card")));
        } catch (Exception e) {
            Toast.makeText(this, Loc.t("Could not share the card"), Toast.LENGTH_SHORT).show();
        }
    }

    /** The phone's own number when the SIM knows it; often it does not, and the field stays empty. */
    private String line1() {
        try {
            TelephonyManager tm = (TelephonyManager) getSystemService(TELEPHONY_SERVICE);
            String n = tm == null ? null : tm.getLine1Number();
            return n == null ? "" : n.trim();
        } catch (Exception e) {
            return "";
        }
    }

    private View section(String label) {
        View v = T.section(this, label);
        v.setPadding(dp(6), dp(18), dp(6), dp(8));
        return v;
    }
}
