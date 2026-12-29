package com.r3.phone;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.ContactsContract;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.r3.common.G;
import com.r3.common.Loc;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

/**
 * His card, the way he chose it: the sage block with his badge, his photo, his name and his number,
 * and the white paper below with the details in columns and the square that carries them.
 */
public class MyCardActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    /** Kept where the older screens look for them; the card itself lives in {@link CardStore}. */
    static final String K_NAME = CardStore.K_NAME, K_NUMBER = CardStore.K_NUMBER;

    private CardView card;
    private CardStore data;
    private TextView note;

    private int dp(float v) { return G.dp(this, v); }

    /** Ink that reads on the accent fill: from the accent's own lightness, not from the theme. */
    private int accentInk() { return T.lightSurface(T.accent(this)) ? 0xFF1B1B1B : 0xFFFFFFFF; }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        data = CardStore.load(this);

        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, col);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(12), dp(16), dp(6));
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), G.pageInk(this, 0xFFFFFFFF));
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView t = G.tv(this, Loc.t("My card"), 20, G.pageInk(this, 0xFFFFFFFF));
        t.setTypeface(Loc.bold());
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView edit = G.tv(this, Loc.t("Edit"), 14, accentInk());
        edit.setTypeface(Loc.bold());
        edit.setGravity(Gravity.CENTER);
        edit.setPadding(dp(18), dp(9), dp(18), dp(9));
        edit.setBackground(T.accentBg(this, 20));
        edit.setOnClickListener(v -> startActivity(new Intent(this, CardEditActivity.class)));
        head.addView(edit);
        col.addView(head);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(10), dp(16), dp(30));
        sv.addView(box);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        card = new CardView(this);
        box.addView(card, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setPadding(0, dp(18), 0, 0);
        TextView save = G.tv(this, Loc.t("Save to contacts"), 15, accentInk());
        save.setTypeface(Loc.bold());
        save.setGravity(Gravity.CENTER);
        save.setPadding(0, dp(13), 0, dp(13));
        save.setBackground(T.accentBg(this, 22));
        save.setOnClickListener(v -> saveToContacts());
        actions.addView(save, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView export = G.tv(this, Loc.t("Export image"), 15, G.pageInk(this, 0xFFFFFFFF));
        export.setTypeface(Loc.bold());
        export.setGravity(Gravity.CENTER);
        export.setPadding(0, dp(13), 0, dp(13));
        export.setBackground(T.card(this, 22));
        export.setOnClickListener(v -> exportImage());
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(0, -2, 1f);
        el.leftMargin = dp(10);
        actions.addView(export, el);
        box.addView(actions);

        note = G.tv(this, "", 12, G.pageInk(this, 0x99FFFFFF));
        note.setGravity(Gravity.CENTER);
        note.setPadding(dp(6), dp(12), dp(6), 0);
        note.setVisibility(View.GONE);
        box.addView(note);

        setContentView(root);
    }

    @Override protected void onResume() {
        super.onResume();
        data = CardStore.load(this);
        card.setData(data);
        if (note != null) {
            int filled = data.filledRows(), fits = data.rowsInCode();
            if (fits < filled) {
                note.setText(Loc.t("The square carries") + " " + fits + " / " + filled + " "
                        + Loc.t("details; the rest is saved in the contact"));
                note.setVisibility(View.VISIBLE);
            } else {
                note.setVisibility(View.GONE);
            }
        }
    }

    /** Hands the card to the contacts app, filled in, so he only taps save there. */
    private void saveToContacts() {
        Intent i = new Intent(Intent.ACTION_INSERT, ContactsContract.Contacts.CONTENT_URI);
        i.putExtra(ContactsContract.Intents.Insert.NAME, data.name);
        if (!data.number.isEmpty()) i.putExtra(ContactsContract.Intents.Insert.PHONE, data.number);
        StringBuilder notes = new StringBuilder();
        for (String[] r : data.rows) {
            if (r[1] == null || r[1].trim().isEmpty()) continue;
            if (notes.length() > 0) notes.append('\n');
            notes.append(CardStore.label(r[0])).append(": ").append(r[1].trim());
        }
        if (notes.length() > 0) i.putExtra(ContactsContract.Intents.Insert.NOTES, notes.toString());
        try {
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, Loc.t("No contacts app to save into"), Toast.LENGTH_SHORT).show();
        }
    }

    /** The card as a picture, saved where his gallery can find it. */
    private void exportImage() {
        try {
            Bitmap b = card.export();
            String name = "3R-Phone-card-" + System.currentTimeMillis() + ".png";
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/3R Phone");
                Uri u = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                if (u == null) throw new Exception("no place to write");
                OutputStream o = getContentResolver().openOutputStream(u);
                b.compress(Bitmap.CompressFormat.PNG, 100, o);
                if (o != null) o.close();
            } else {
                File dir = new File(getExternalFilesDir(null), "cards");
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, name);
                FileOutputStream o = new FileOutputStream(f);
                b.compress(Bitmap.CompressFormat.PNG, 100, o);
                o.close();
            }
            Toast.makeText(this, Loc.t("Saved to your pictures"), Toast.LENGTH_SHORT).show();
            share(b);
        } catch (Exception e) {
            Toast.makeText(this, Loc.t("Could not save the image"), Toast.LENGTH_SHORT).show();
        }
    }

    /** Also offers the picture to whoever he wants to send it to. */
    private void share(Bitmap b) {
        try {
            File dir = new File(getCacheDir(), "card");
            if (!dir.exists()) dir.mkdirs();
            File f = new File(dir, "3r-card.png");
            FileOutputStream o = new FileOutputStream(f);
            b.compress(Bitmap.CompressFormat.PNG, 100, o);
            o.close();
            Uri u = FileProvider.getUriForFile(this, getPackageName() + ".files", f);
            Intent i = new Intent(Intent.ACTION_SEND).setType("image/png")
                    .putExtra(Intent.EXTRA_STREAM, u)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(i, Loc.t("Share the card")));
        } catch (Exception ignored) {}
    }
}
