package com.r3.contacts;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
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

import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/** Import from / export to vCard and CSV files. */
public class TransferActivity extends Activity {

    private static final int RQ_IMPORT_VCF = 41, RQ_IMPORT_CSV = 42, RQ_EXPORT_VCF = 43, RQ_EXPORT_CSV = 44;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private TextView status;

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(Loc.wrap(base)); }
    private int dp(float v) { return G.dp(this, v); }
    private boolean has(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }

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
        box.setPadding(dp(16), dp(10), dp(16), dp(40));
        sv.addView(box);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, sv);
        setContentView(root);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), 0xFFFFFFFF);
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView t = G.tv(this, com.r3.common.Loc.t("Import / Export"), 22, 0xFFFFFFFF);
        t.setTypeface(Loc.bold());
        t.setPadding(dp(14), 0, 0, 0);
        head.addView(t);
        box.addView(head, new LinearLayout.LayoutParams(-1, -2));

        box.addView(T.section(this, com.r3.common.Loc.t("Import contacts")));
        LinearLayout ig = T.group(this);
        T.add(this, ig, T.row(this, R.drawable.ic_download, 0xFF30D158, com.r3.common.Loc.t("Import vCard file"), com.r3.common.Loc.t("vCard file (.vcf)"), () -> pick(RQ_IMPORT_VCF, "*/*")));
        T.add(this, ig, T.row(this, R.drawable.ic_download, 0xFF0A84FF, com.r3.common.Loc.t("Import CSV file"), com.r3.common.Loc.t("CSV file (.csv)"), () -> pick(RQ_IMPORT_CSV, "*/*")));
        box.addView(ig);

        box.addView(T.section(this, com.r3.common.Loc.t("Export contacts")));
        LinearLayout eg = T.group(this);
        T.add(this, eg, T.row(this, R.drawable.ic_share, 0xFFBF5AF2, com.r3.common.Loc.t("Export all as vCard"), com.r3.common.Loc.t("vCard file (.vcf)"), () -> create(RQ_EXPORT_VCF, com.r3.common.Loc.t("text/vcard"), com.r3.common.Loc.t("3R_Contacts.vcf"))));
        T.add(this, eg, T.row(this, R.drawable.ic_share, 0xFFFF9F0A, com.r3.common.Loc.t("Export all as CSV"), com.r3.common.Loc.t("CSV file (.csv)"), () -> create(RQ_EXPORT_CSV, com.r3.common.Loc.t("text/csv"), com.r3.common.Loc.t("3R_Contacts.csv"))));
        box.addView(eg);

        box.addView(T.section(this, com.r3.common.Loc.t("Clean up")));
        LinearLayout cg = T.group(this);
        T.add(this, cg, T.row(this, R.drawable.ic_copy, 0xFFFF375F, com.r3.common.Loc.t("Merge duplicate contacts"), com.r3.common.Loc.t("Same name becomes one contact, each number kept once"), this::mergeDuplicates));
        box.addView(cg);

        status = G.tv(this, "", 14, 0xCCFFFFFF);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(18), 0, 0);
        box.addView(status, new LinearLayout.LayoutParams(-1, -2));
    }

    @Override protected void onResume() {
        super.onResume();
        if (!has(Manifest.permission.READ_CONTACTS) || !has(Manifest.permission.WRITE_CONTACTS))
            requestPermissions(new String[]{Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS}, 1);
    }

    private void pick(int rc, String type) {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type);
        startActivityForResult(i, rc);
    }

    private void create(int rc, String type, String name) {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType(type).putExtra(Intent.EXTRA_TITLE, name);
        startActivityForResult(i, rc);
    }

    private void mergeDuplicates() {
        startActivity(new Intent(this, DuplicatesActivity.class));
    }

    private void runMerge(List<List<Dedupe.C>> plan) {
        new Thread(() -> {
            int removed = 0, failed = 0;
            for (List<Dedupe.C> g : plan) {
                if (g.size() < 2 && !Dedupe.hasDuplicateNumbers(g.get(0))) continue;
                try { removed += Dedupe.merge(getContentResolver(), g); }
                catch (Exception e) { failed++; }
            }
            say(com.r3.common.Loc.t("Merged ") + removed + com.r3.common.Loc.t(" duplicate contacts") + (failed > 0 ? ", " + failed + com.r3.common.Loc.t(" could not be merged") : ""));
        }).start();
    }

    private void say(String msg) { ui.post(() -> status.setText(msg)); }

    @Override protected void onActivityResult(int rc, int res, Intent d) {
        super.onActivityResult(rc, res, d);
        if (res != RESULT_OK || d == null || d.getData() == null) return;
        final Uri uri = d.getData();
        if (!has(Manifest.permission.WRITE_CONTACTS) && (rc == RQ_IMPORT_VCF || rc == RQ_IMPORT_CSV)) return;
        new Thread(() -> {
            try {
                if (rc == RQ_IMPORT_VCF || rc == RQ_IMPORT_CSV) {
                    say(com.r3.common.Loc.t("Working\u2026"));
                    InputStream in = getContentResolver().openInputStream(uri);
                    List<Transfer.P> list = rc == RQ_IMPORT_VCF ? Transfer.parseVcf(in) : Transfer.parseCsv(in);
                    if (in != null) in.close();
                    if (list.isEmpty()) { say(com.r3.common.Loc.t("Nothing to import")); return; }
                    int n = Transfer.insert(getContentResolver(), list);
                    say(com.r3.common.Loc.t("Imported ") + n + com.r3.common.Loc.t(" contacts"));
                } else {
                    say(com.r3.common.Loc.t("Working\u2026"));
                    List<Transfer.P> list = Transfer.loadAll(getContentResolver());
                    OutputStream os = getContentResolver().openOutputStream(uri);
                    if (rc == RQ_EXPORT_VCF) Transfer.writeVcf(os, list);
                    else Transfer.writeCsv(os, list);
                    os.close();
                    say(com.r3.common.Loc.t("Exported ") + list.size() + com.r3.common.Loc.t(" contacts"));
                }
            } catch (Exception e) {
                say(com.r3.common.Loc.t("Import failed: ") + e.getMessage());
            }
        }).start();
    }
}
