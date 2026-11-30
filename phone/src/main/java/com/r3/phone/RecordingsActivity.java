package com.r3.phone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.ContactsContract;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Every call recording, with an in-app player and share/open-with actions. */
public class RecordingsActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.r3.common.Loc.wrap(base));
    }

    private LinearLayout box;
    private TextView playerTitle, playerTime;
    private SeekBar seek;
    private View playerBox, playBtn;
    private final Handler h = new Handler(Looper.getMainLooper());
    private MediaPlayer player;
    private CallRecorder.Rec current;
    private String filter = "";

    private int dp(float v) { return G.dp(this, v); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, col);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(12), dp(16), dp(4));
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), 0xFFFFFFFF);
        back.setOnClickListener(v -> finish());
        head.addView(back);
        TextView title = G.tv(this, com.r3.common.Loc.t("Recordings"), 20, 0xFFFFFFFF);
        title.setPadding(dp(14), 0, 0, 0);
        head.addView(title);
        col.addView(head);

        EditText search = com.r3.common.Loc.edit(this);
        search.setHint(com.r3.common.Loc.t("Search by name or number"));
        search.setHintTextColor(0x99FFFFFF);
        search.setTextColor(0xFFFFFFFF);
        search.setTextSize(15);
        search.setSingleLine(true);
        search.setPadding(dp(16), dp(10), dp(16), dp(10));
        search.setBackground(T.card(this, 22));
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, -2);
        sl.setMargins(dp(16), dp(8), dp(16), 0);
        col.addView(search, sl);
        search.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
            public void onTextChanged(CharSequence s, int a, int b2, int c) {}
            public void afterTextChanged(android.text.Editable e) { filter = e.toString().trim(); build(); }
        });

        ScrollView sv = new ScrollView(this);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(8), dp(16), dp(16));
        sv.addView(box);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        col.addView(playerBar());
        setContentView(root);
        build();
    }

    @Override protected void onResume() { super.onResume(); build(); }

    @Override protected void onDestroy() {
        stopPlayer();
        h.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    // ---------------- list ----------------

    private void build() {
        if (box == null) return;
        box.removeAllViews();
        List<CallRecorder.Rec> all = CallRecorder.all(this);
        String lastName = null;
        boolean any = false;
        for (CallRecorder.Rec r : all) {
            String name = contactName(r.num);
            String label = name.isEmpty() ? r.num : name;
            if (!filter.isEmpty() && !label.contains(filter) && !r.num.contains(filter)) continue;
            any = true;
            if (!label.equals(lastName)) {
                lastName = label;
                box.addView(T.section(this, label));
            }
            LinearLayout g = T.group(this);
            T.add(this, g, row(r, label));
            box.addView(g);
        }
        if (!any) {
            TextView e = G.tv(this, com.r3.common.Loc.t("No recordings yet"), 14, 0xB3FFFFFF);
            e.setGravity(Gravity.CENTER);
            e.setPadding(0, dp(40), 0, 0);
            box.addView(e);
        }
    }

    private View row(CallRecorder.Rec r, String label) {
        String title = new SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault()).format(new Date(r.ts));
        String durS = String.format(Locale.US, "%d:%02d", r.dur / 60, r.dur % 60);
        View row = T.row(this, R.drawable.ic_record, 0xFFFF375F, title, durS, () -> play(r, label));
        row.setOnLongClickListener(v -> {
            String[] items = {com.r3.common.Loc.t("Translate to Arabic"), com.r3.common.Loc.t("Delete")};
            new AlertDialog.Builder(this).setItems(items, (d, w) -> {
                if (w == 0) translateRec(r);
                else new AlertDialog.Builder(this)
                    .setTitle(com.r3.common.Loc.t("Delete recording?"))
                    .setPositiveButton(com.r3.common.Loc.t("Delete"), (d2, w2) -> {
                        if (current == r) stopPlayer();
                        CallRecorder.delete(this, r);
                        build();
                    })
                    .setNegativeButton(com.r3.common.Loc.t("Cancel"), null)
                    .show();
            }).show();
            return true;
        });
        return row;
    }

    private void translateRec(CallRecorder.Rec r) {
        final TextView out = G.tv(this, "", 15, 0xFF000000);
        out.setPadding(dp(20), dp(12), dp(20), dp(12));
        final TextView st = G.tv(this, "", 13, 0xFF555555);
        st.setPadding(dp(20), dp(12), dp(20), 0);
        LinearLayout lay = new LinearLayout(this);
        lay.setOrientation(LinearLayout.VERTICAL);
        lay.addView(st);
        ScrollView sc = new ScrollView(this);
        sc.addView(out);
        lay.addView(sc, new LinearLayout.LayoutParams(-1, dp(320)));
        new AlertDialog.Builder(this).setTitle(com.r3.common.Loc.t("Translation")).setView(lay)
                .setNegativeButton(com.r3.common.Loc.t("Close"), (d, w) -> VoskEngine.fileJobRunning = false)
                .setOnCancelListener(d -> VoskEngine.fileJobRunning = false).show();
        final VoskEngine.StatusCb status = t -> st.setText(t);
        VoskEngine.translator().downloadModelIfNeeded();
        VoskEngine.ensure(this, status, () -> VoskEngine.translateWav(this, r, status,
                (en, ar) -> out.append(en + "\n" + ar + "\n\n"),
                () -> { if (out.length() == 0) st.setText(com.r3.common.Loc.t("No speech was recognized in this recording.")); else st.setText(com.r3.common.Loc.t("Done")); }));
    }

    private String contactName(String num) {
        if (num == null || num.isEmpty()) return "";
        try {
            Uri uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(num));
            Cursor c = getContentResolver().query(uri, new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME}, null, null, null);
            if (c != null) { String n = c.moveToFirst() ? c.getString(0) : ""; c.close(); return n == null ? "" : n; }
        } catch (Exception ignored) {}
        return "";
    }

    // ---------------- player bar ----------------

    private View playerBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.VERTICAL);
        bar.setPadding(dp(16), dp(10), dp(16), dp(14));
        bar.setBackground(T.card(this, 26));
        bar.setVisibility(View.GONE);
        playerBox = bar;

        playerTitle = G.tv(this, "", 15, 0xFFFFFFFF);
        playerTitle.setSingleLine(true);
        bar.addView(playerTitle, new LinearLayout.LayoutParams(-1, -2));

        seek = new SeekBar(this);
        seek.setPadding(0, dp(8), 0, 0);
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                if (fromUser && player != null) { player.seekTo(p); tick(); }
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        bar.addView(seek, new LinearLayout.LayoutParams(-1, -2));

        playerTime = G.tv(this, "0:00 / 0:00", 12, 0xB3FFFFFF);
        bar.addView(playerTime, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout acts = new LinearLayout(this);
        acts.setGravity(Gravity.CENTER);
        acts.setPadding(0, dp(8), 0, 0);
        android.widget.ImageView pb = new android.widget.ImageView(this);
        pb.setImageResource(R.drawable.ic_play);
        pb.setBackground(G.circle(T.accent(this)));
        pb.setPadding(dp(14), dp(14), dp(14), dp(14));
        pb.setLayoutParams(new LinearLayout.LayoutParams(dp(52), dp(52)));
        pb.setOnClickListener(v -> toggle());
        playBtn = pb;
        acts.addView(playBtn);
        View share = T.badge(this, R.drawable.ic_share, 44, 20, T.card(this, 22), 0xFFFFFFFF);
        ((LinearLayout.LayoutParams) share.getLayoutParams()).leftMargin = dp(14);
        share.setOnClickListener(v -> { if (current != null) share(current); });
        acts.addView(share);
        View open = T.badge(this, R.drawable.ic_open, 44, 20, T.card(this, 22), 0xFFFFFFFF);
        ((LinearLayout.LayoutParams) open.getLayoutParams()).leftMargin = dp(10);
        open.setOnClickListener(v -> { if (current != null) openWith(current); });
        acts.addView(open);
        View close = T.badge(this, R.drawable.ic_close, 44, 20, T.card(this, 22), 0xFFFFFFFF);
        ((LinearLayout.LayoutParams) close.getLayoutParams()).leftMargin = dp(10);
        close.setOnClickListener(v -> stopPlayer());
        acts.addView(close);
        bar.addView(acts, new LinearLayout.LayoutParams(-1, -2));
        return bar;
    }

    private void play(CallRecorder.Rec r, String label) {
        if (current == r && player != null) { toggle(); return; }
        stopPlayerOnly();
        try {
            player = new MediaPlayer();
            if (r.isUri()) player.setDataSource(this, Uri.parse(r.uri));
            else player.setDataSource(r.path);
            player.prepare();
            player.start();
            current = r;
            seek.setMax(player.getDuration());
            playerTitle.setText(label + "  ·  " +
                    new SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(new Date(r.ts)));
            playerBox.setVisibility(View.VISIBLE);
            player.setOnCompletionListener(p -> updatePlayIcon());
            updatePlayIcon();
            tick();
        } catch (Exception e) {
            stopPlayer();
            Toast.makeText(this, com.r3.common.Loc.t("Could not play this recording"), Toast.LENGTH_SHORT).show();
        }
    }

    private void toggle() {
        if (player == null) return;
        try {
            if (player.isPlaying()) player.pause();
            else player.start();
        } catch (Exception ignored) {}
        updatePlayIcon();
        tick();
    }

    private void updatePlayIcon() {
        boolean playing = player != null && player.isPlaying();
        ((android.widget.ImageView) playBtn).setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
    }

    private void tick() {
        h.removeCallbacks(ticker);
        h.post(ticker);
    }

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (player == null) return;
            try {
                int pos = player.getCurrentPosition(), dur = player.getDuration();
                seek.setProgress(pos);
                playerTime.setText(String.format(Locale.US, "%d:%02d / %d:%02d",
                        pos / 60000, (pos / 1000) % 60, dur / 60000, (dur / 1000) % 60));
            } catch (Exception ignored) {}
            h.postDelayed(this, 250);
        }
    };

    private void stopPlayerOnly() {
        try { if (player != null) { player.stop(); player.release(); } } catch (Exception ignored) {}
        player = null;
        current = null;
    }

    private void stopPlayer() {
        stopPlayerOnly();
        if (playerBox != null) playerBox.setVisibility(View.GONE);
        h.removeCallbacks(ticker);
    }

    // ---------------- share / open ----------------

    private Uri shareUri(CallRecorder.Rec r) {
        if (r.isUri()) return Uri.parse(r.uri);
        try {
            return androidx.core.content.FileProvider.getUriForFile(this,
                    getPackageName() + ".files", new File(r.path));
        } catch (Exception e) { return null; }
    }

    private void share(CallRecorder.Rec r) {
        Uri u = shareUri(r);
        if (u == null) { Toast.makeText(this, com.r3.common.Loc.t("Could not play this recording"), Toast.LENGTH_SHORT).show(); return; }
        Intent i = new Intent(Intent.ACTION_SEND)
                .setType("audio/*")
                .putExtra(Intent.EXTRA_STREAM, u)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(i, com.r3.common.Loc.t("Share")));
    }

    private void openWith(CallRecorder.Rec r) {
        Uri u = shareUri(r);
        if (u == null) return;
        try {
            startActivity(Intent.createChooser(
                    new Intent(Intent.ACTION_VIEW).setDataAndType(u, "audio/*")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                    com.r3.common.Loc.t("Open with")));
        } catch (Exception ignored) {}
    }
}
