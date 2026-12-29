package com.r3.phone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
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

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * Where he writes the card: a photo, a cover, the name, the number under it, and any number of other
 * numbers or links for other platforms. The card at the top is the real card and it redraws as he
 * types, so the square is always the one that leaves the app.
 */
public class CardEditActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    private CardStore draft;
    private CardView preview;
    private LinearLayout rowsBox;
    private TextView coverState;

    private int dp(float v) { return G.dp(this, v); }

    /** Ink that reads on the accent fill: from the accent's own lightness, not from the theme. */
    private int accentInk() { return T.lightSurface(T.accent(this)) ? 0xFF1B1B1B : 0xFFFFFFFF; }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        draft = CardStore.load(this);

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
        TextView t = G.tv(this, Loc.t("Edit the card"), 20, G.pageInk(this, 0xFFFFFFFF));
        t.setTypeface(Loc.bold());
        t.setGravity(Gravity.CENTER);
        t.setSingleLine(true);
        head.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView save = G.tv(this, Loc.t("Save"), 14, accentInk());
        save.setTypeface(Loc.bold());
        save.setGravity(Gravity.CENTER);
        save.setPadding(dp(20), dp(9), dp(20), dp(9));
        save.setBackground(T.accentBg(this, 20));
        save.setOnClickListener(v -> { draft.save(this); finish(); });
        head.addView(save);
        col.addView(head);

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(10), dp(16), dp(34));
        sv.addView(box);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        preview = new CardView(this);
        box.addView(preview, new LinearLayout.LayoutParams(-1, -2));

        // pictures
        LinearLayout pics = new LinearLayout(this);
        pics.setOrientation(LinearLayout.HORIZONTAL);
        pics.setPadding(0, dp(16), 0, 0);
        TextView photo = pill(Loc.t("Photo"), true);
        photo.setOnClickListener(v -> pick(11));
        pics.addView(photo, new LinearLayout.LayoutParams(0, -2, 1f));
        coverState = pill(Loc.t("Cover"), false);
        coverState.setOnClickListener(v -> pick(12));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1f);
        cl.leftMargin = dp(10);
        pics.addView(coverState, cl);
        box.addView(pics);

        TextView dropCover = G.tv(this, Loc.t("Remove cover"), 13, G.pageInk(this, 0x99FFFFFF));
        dropCover.setGravity(Gravity.CENTER);
        dropCover.setPadding(0, dp(10), 0, 0);
        dropCover.setOnClickListener(v -> {
            draft.cover = "";
            coverState.setText(Loc.t("Cover"));
            preview.setData(draft);
        });
        box.addView(dropCover);

        box.addView(section(Loc.t("The name on the card")));
        EditText nameIn = field(draft.name, Loc.t("Your name"), InputType.TYPE_CLASS_TEXT);
        nameIn.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
            public void onTextChanged(CharSequence s, int a, int b2, int c) {}
            public void afterTextChanged(Editable e) { draft.name = e.toString().trim(); preview.refresh(); }
        });
        box.addView(nameIn);

        box.addView(section(Loc.t("The number on the card")));
        EditText numIn = field(draft.number, Loc.t("Your number"), InputType.TYPE_CLASS_PHONE);
        numIn.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
            public void onTextChanged(CharSequence s, int a, int b2, int c) {}
            public void afterTextChanged(Editable e) { draft.number = e.toString().trim(); preview.refresh(); }
        });
        box.addView(numIn);

        box.addView(section(Loc.t("Numbers and links")));
        rowsBox = new LinearLayout(this);
        rowsBox.setOrientation(LinearLayout.VERTICAL);
        box.addView(rowsBox);

        TextView add = pill(Loc.t("Add another"), false);
        add.setOnClickListener(v -> {
            draft.rows.add(new String[]{nextKey(), ""});
            buildRows();
        });
        LinearLayout.LayoutParams al = new LinearLayout.LayoutParams(-1, -2);
        al.topMargin = dp(10);
        box.addView(add, al);

        setContentView(root);
        preview.setData(draft);
        buildRows();
    }

    /** The first platform he has not used yet, so a new row is usually the one he wants. */
    private String nextKey() {
        for (String k : CardStore.KEYS) {
            boolean used = false;
            for (String[] r : draft.rows) if (k.equals(r[0])) used = true;
            if (!used) return k;
        }
        return "link";
    }

    private void buildRows() {
        rowsBox.removeAllViews();
        for (int i = 0; i < draft.rows.size(); i++) {
            final int idx = i;
            String[] r = draft.rows.get(i);
            LinearLayout line = new LinearLayout(this);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(8);
            rowsBox.addView(line, lp);

            TextView plat = G.tv(this, CardStore.label(r[0]), 13,
                    T.lightSurface(T.cardSurface(this)) ? 0xFF4F6F66 : 0xFF9FC0B6);
            plat.setTypeface(Loc.bold());
            plat.setGravity(Gravity.CENTER);
            plat.setPadding(dp(12), dp(11), dp(12), dp(11));
            plat.setBackground(T.card(this, 14));
            plat.setOnClickListener(v -> choose(idx));
            line.addView(plat, new LinearLayout.LayoutParams(-2, -2));

            EditText val = field(r[1], Loc.t("The number or the link"), InputType.TYPE_CLASS_TEXT);
            LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(0, -2, 1f);
            vl.leftMargin = dp(8);
            line.addView(val, vl);
            val.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
                public void onTextChanged(CharSequence s, int a, int b2, int c) {}
                public void afterTextChanged(Editable e) {
                    draft.rows.get(idx)[1] = e.toString();
                    preview.refresh();
                }
            });

            TextView del = G.tv(this, "\u00d7", 22, G.pageInk(this, 0x99FFFFFF));
            del.setGravity(Gravity.CENTER);
            del.setPadding(dp(10), 0, dp(4), 0);
            del.setOnClickListener(v -> {
                draft.rows.remove(idx);
                buildRows();
                preview.refresh();
            });
            line.addView(del, new LinearLayout.LayoutParams(-2, -2));
        }
    }

    private void choose(int idx) {
        final String[] names = new String[CardStore.KEYS.length];
        for (int i = 0; i < names.length; i++) names[i] = CardStore.label(CardStore.KEYS[i]);
        new AlertDialog.Builder(this)
                .setTitle(Loc.t("Choose a platform"))
                .setItems(names, (dlg, which) -> {
                    draft.rows.get(idx)[0] = CardStore.KEYS[which];
                    buildRows();
                    preview.refresh();
                })
                .show();
    }

    private void pick(int code) {
        try {
            startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).setType("image/*"), code);
        } catch (Exception e) {
            Toast.makeText(this, Loc.t("No app to pick a picture"), Toast.LENGTH_SHORT).show();
        }
    }

    @Override protected void onActivityResult(int req, int res, Intent i) {
        super.onActivityResult(req, res, i);
        if (res != RESULT_OK || i == null || i.getData() == null) return;
        String as = req == 12 ? "cover" : "photo";
        String path = CardStore.keep(this, i.getData(), as);
        if (path.isEmpty()) {
            Toast.makeText(this, Loc.t("Could not read that picture"), Toast.LENGTH_SHORT).show();
            return;
        }
        if (req == 12) { draft.cover = path; coverState.setText(Loc.t("Cover set")); }
        else draft.photo = path;
        preview.setData(draft);
    }

    // ---------- small pieces ----------

    private TextView pill(String label, boolean filled) {
        TextView v = G.tv(this, label, 15, filled ? 0xFFFFFFFF : G.pageInk(this, 0xFFFFFFFF));
        v.setTypeface(Loc.bold());
        v.setGravity(Gravity.CENTER);
        v.setPadding(0, dp(13), 0, dp(13));
        v.setBackground(filled ? T.accentBg(this, 22) : T.card(this, 22));
        if (filled) v.setTextColor(accentInk());
        return v;
    }

    private EditText field(String value, String hint, int type) {
        EditText e = Loc.edit(this);
        e.setText(value);
        e.setHint(hint);
        e.setInputType(type);
        e.setTextColor(G.pageInk(this, 0xFFF2F4F8));
        e.setHintTextColor(G.pageInk(this, 0x99F2F4F8));
        e.setBackground(T.card(this, 14));
        e.setPadding(dp(14), dp(12), dp(14), dp(12));
        return e;
    }

    private View section(String label) {
        View v = T.section(this, label);
        v.setPadding(dp(6), dp(18), dp(6), dp(8));
        return v;
    }
}
