package com.r3.contacts;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Lists the duplicate groups so you can merge all of them, or only the ones you tick. */
public class DuplicatesActivity extends Activity {

    private final List<List<Dedupe.C>> groups = new ArrayList<>();
    private final Set<Integer> chosen = new HashSet<>();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private LinearLayout box;
    private TextView status;

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Loc.wrap(base)); }
    private int dp(float v) { return G.dp(this, v); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, col);
        setContentView(root);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(12), dp(16), dp(6));
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), 0xFFFFFFFF);
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView t = G.tv(this, com.r3.common.Loc.t("Duplicate contacts"), 22, 0xFFFFFFFF);
        t.setTypeface(Loc.bold());
        t.setPadding(dp(14), 0, 0, 0);
        head.addView(t);
        col.addView(head, new LinearLayout.LayoutParams(-1, -2));

        status = G.tv(this, "", 13, 0xCCFFFFFF);
        status.setPadding(dp(20), 0, dp(20), dp(6));
        col.addView(status, new LinearLayout.LayoutParams(-1, -2));

        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(4), dp(14), dp(16));
        sv.addView(box);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setPadding(dp(14), dp(6), dp(14), dp(14));
        bottom.addView(button(com.r3.common.Loc.t("Merge selected"), T.card(this, 22), () -> confirm(new ArrayList<>(chosen))));
        bottom.addView(button(com.r3.common.Loc.t("Merge all"), T.accentBg(this, 22), () -> {
            List<Integer> all = new ArrayList<>();
            for (int i = 0; i < groups.size(); i++) all.add(i);
            confirm(all);
        }));
        col.addView(bottom, new LinearLayout.LayoutParams(-1, -2));
    }

    @Override protected void onResume() {
        super.onResume();
        load();
    }

    private View button(String text, android.graphics.drawable.Drawable bg, Runnable r) {
        TextView b = G.tv(this, text, 15, 0xFFFFFFFF);
        b.setGravity(Gravity.CENTER);
        b.setTypeface(Loc.bold());
        b.setPadding(0, dp(14), 0, dp(14));
        b.setBackground(bg);
        b.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.setMargins(dp(4), 0, dp(4), 0);
        b.setLayoutParams(lp);
        return b;
    }

    private void load() {
        status.setText(com.r3.common.Loc.t("Looking for duplicates..."));
        new Thread(() -> {
            List<List<Dedupe.C>> found = new ArrayList<>();
            for (List<Dedupe.C> g : Dedupe.plan(Dedupe.load(getContentResolver()))) {
                if (g.size() > 1 || Dedupe.hasDuplicateNumbers(g.get(0))) found.add(g);
            }
            ui.post(() -> {
                groups.clear();
                groups.addAll(found);
                chosen.clear();
                for (int i = 0; i < groups.size(); i++) chosen.add(i);
                render();
            });
        }).start();
    }

    private void render() {
        box.removeAllViews();
        if (groups.isEmpty()) {
            status.setText(com.r3.common.Loc.t("Nothing to merge"));
            return;
        }
        status.setText(groups.size() + com.r3.common.Loc.t(" groups found. Tick the ones you want, or merge all."));
        for (int i = 0; i < groups.size(); i++) {
            final int idx = i;
            List<Dedupe.C> g = groups.get(i);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(14), dp(12), dp(14), dp(12));
            row.setBackground(T.card(this, 20));
            boolean on = chosen.contains(idx);
            row.addView(T.icon(this, on ? R.drawable.ic_check : R.drawable.ic_add, 22, on ? 0xFF4DA3FF : 0x66FFFFFF));
            LinearLayout mid = new LinearLayout(this);
            mid.setOrientation(LinearLayout.VERTICAL);
            mid.setPadding(dp(14), 0, 0, 0);
            String name = g.get(0).name.isEmpty() ? "(no name)" : g.get(0).name;
            TextView nm = G.tv(this, name, 16, 0xFFFFFFFF);
            nm.setTypeface(Loc.bold());
            mid.addView(nm, new LinearLayout.LayoutParams(-1, -2));
            Set<String> nums = new LinkedHashSet<>();
            for (Dedupe.C c : g) for (String p : c.phones) nums.add(p);
            mid.addView(G.tv(this, g.size() + com.r3.common.Loc.t(" contacts  \u2022  ") + nums.size() + com.r3.common.Loc.t(" numbers"), 12, 0xB3FFFFFF),
                    new LinearLayout.LayoutParams(-1, -2));
            row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
            row.setOnClickListener(v -> {
                if (chosen.contains(idx)) chosen.remove(idx); else chosen.add(idx);
                render();
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = dp(8);
            box.addView(row, lp);
        }
    }

    private void confirm(List<Integer> pick) {
        if (pick.isEmpty()) { Toast.makeText(this, com.r3.common.Loc.t("Tick at least one group"), Toast.LENGTH_SHORT).show(); return; }
        new AlertDialog.Builder(this).setTitle(com.r3.common.Loc.t("Merge ") + pick.size() + com.r3.common.Loc.t(" groups?"))
                .setMessage(com.r3.common.Loc.t("The extra contacts will be deleted and their numbers kept in one contact. This can't be undone."))
                .setPositiveButton(com.r3.common.Loc.t("Merge"), (d, w) -> mergeNow(pick))
                .setNegativeButton(com.r3.common.Loc.t("Cancel"), null).show();
    }

    private void mergeNow(List<Integer> pick) {
        final List<List<Dedupe.C>> targets = new ArrayList<>();
        for (int i : pick) targets.add(groups.get(i));
        status.setText(com.r3.common.Loc.t("Merging..."));
        new Thread(() -> {
            int removed = 0, failed = 0;
            for (List<Dedupe.C> g : targets) {
                try { removed += Dedupe.merge(getContentResolver(), g); }
                catch (Exception e) { failed++; }
            }
            final int fr = removed, ff = failed;
            ui.post(() -> {
                Toast.makeText(this, com.r3.common.Loc.t("Merged ") + fr + com.r3.common.Loc.t(" duplicate contacts") + (ff > 0 ? ", " + ff + com.r3.common.Loc.t(" could not be merged") : ""), Toast.LENGTH_LONG).show();
                load();
            });
        }).start();
    }
}
