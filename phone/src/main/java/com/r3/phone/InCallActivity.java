package com.r3.phone;

import com.r3.common.Loc;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.AlarmClock;
import android.provider.ContactsContract;
import android.telecom.Call;
import android.telecom.CallAudioState;
import android.telecom.DisconnectCause;
import android.telecom.PhoneAccount;
import android.telecom.TelecomManager;
import android.telecom.VideoProfile;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;

import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** The 3R call screen: pulsing avatar, live voice bars, glass control deck and a slide-to-answer pill. */
public class InCallActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.r3.common.Loc.wrap(base));
    }


    static boolean visible = false;

    private Call call;
    private String number = "";
    private boolean incoming = false, ended = false, retry = false, keypadOpen = false;
    private int lastState = -99, countdown = 10;
    private TextView nameT, subT, statusT, simChip, relChip, dtmfT, cancelLabel;
    private AvatarView avatar;
    private CallViews.PulseView pulse;
    private CallViews.WaveView wave;
    private EffectView effect;
    private FrameLayout stage;
    private long contactId = -1;
    private Relations.R rel;
    private ImageView bg;
    private LinearLayout controls, chips;
    private String contactName = "", contactLabel = "", simLabel = "";
    private SharedPreferences sp;
    private PowerManager.WakeLock prox;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final StringBuilder dtmf = new StringBuilder();
    private final LiveTranslate translator = new LiveTranslate();
    private boolean translating = false;
    private LinearLayout translatePanel;
    private TextView trStatus, trEn, trAr;
    private static final int REQ_MIC = 42;
    private boolean micForTranslate = false;
    private static final String[] BTN_IDS = {"mute", "speaker", "keypad", "hold", "merge", "addcall", "notes", "bt", "record", "translate"};
    private static final String BTN_DEFAULT = "mute,speaker,keypad,hold,merge,addcall,notes,bt,record,translate";

    private final Call.Callback cb = new Call.Callback() {
        @Override public void onStateChanged(Call c, int s) { render(); }
    };
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (call != null && call.getState() == Call.STATE_ACTIVE) updateStatus();
            if (retry) {
                countdown--;
                if (cancelLabel != null) cancelLabel.setText(com.r3.common.Loc.t("Cancel (") + Math.max(0, countdown) + ")");
                if (countdown <= 0) { finish(); return; }
            }
            h.postDelayed(this, 1000);
        }
    };

    private int dp(float v) { return G.dp(this, v); }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        G.style(this);
        sp = T.sp(this);
        Call c = GlassInCallService.current;
        if (c == null) { finish(); return; }

        FrameLayout root = new FrameLayout(this);
        bg = new ImageView(this);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bg.setVisibility(View.GONE);
        root.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        View dim = new View(this);
        int ov = T.mode(this) == 0 ? 0x77101A3A : 0xDD080B14;
        dim.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{ov, (ov & 0x00FFFFFF) | 0x44000000, (ov & 0x00FFFFFF) | 0xBB000000}));
        root.addView(dim, new FrameLayout.LayoutParams(-1, -1));
        effect = new EffectView(this);
        effect.setEffect(0);
        effect.setClipBounds(null);
        root.addView(effect, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, col);

        chips = new LinearLayout(this);
        chips.setGravity(Gravity.CENTER);
        chips.setPadding(dp(16), dp(34), dp(16), 0);
        simChip = chip("", 0x33FFFFFF);
        relChip = chip("", 0xCCFF4D8D);
        relChip.setVisibility(View.GONE);
        simChip.setVisibility(View.GONE);
        chips.addView(simChip);
        chips.addView(relChip);
        col.addView(chips, new LinearLayout.LayoutParams(-1, -2));

        col.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 0.35f));

        stage = new FrameLayout(this);
        pulse = new CallViews.PulseView(this, T.lighten(T.accent(this), 0.25f));
        if (T.lite(this)) pulse.setVisibility(View.GONE);
        stage.addView(pulse, new FrameLayout.LayoutParams(-1, -1));
        avatar = new AvatarView(this, 128);
        stage.addView(avatar, new FrameLayout.LayoutParams(dp(128), dp(128), Gravity.CENTER));
        col.addView(stage, new LinearLayout.LayoutParams(dp(300), dp(280)));

        nameT = G.tv(this, "", 36, 0xFFFFFFFF);
        nameT.setTypeface(com.r3.common.Loc.bold());
        nameT.setGravity(Gravity.CENTER);
        nameT.setSingleLine(true);
        nameT.setPadding(dp(20), dp(4), dp(20), 0);
        nameT.setShadowLayer(10, 0, 2, 0x66000000);
        col.addView(nameT, new LinearLayout.LayoutParams(-1, -2));

        subT = G.tv(this, "", 15, 0xCCFFFFFF);
        subT.setGravity(Gravity.CENTER);
        subT.setPadding(0, dp(4), 0, 0);
        col.addView(subT, new LinearLayout.LayoutParams(-1, -2));

        statusT = G.tv(this, "", 19, 0xFFFFFFFF);
        statusT.setGravity(Gravity.CENTER);
        statusT.setPadding(0, dp(8), 0, 0);
        col.addView(statusT, new LinearLayout.LayoutParams(-1, -2));

        wave = new CallViews.WaveView(this, T.lighten(T.accent(this), 0.35f));
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(dp(230), dp(34));
        wl.topMargin = dp(12);
        col.addView(wave, wl);

        translatePanel = new LinearLayout(this);
        translatePanel.setOrientation(LinearLayout.VERTICAL);
        translatePanel.setPadding(dp(16), dp(10), dp(16), dp(10));
        translatePanel.setBackground(G.round(this, 18, 0x33FFFFFF));
        translatePanel.setVisibility(View.GONE);
        trStatus = G.tv(this, "", 12, 0xB3FFFFFF);
        trStatus.setGravity(Gravity.CENTER);
        trEn = G.tv(this, "", 13, 0x99FFFFFF);
        trEn.setGravity(Gravity.CENTER);
        trAr = G.tv(this, "", 16, 0xFFFFFFFF);
        trAr.setGravity(Gravity.CENTER);
        translatePanel.addView(trStatus, new LinearLayout.LayoutParams(-1, -2));
        translatePanel.addView(trEn, new LinearLayout.LayoutParams(-1, -2));
        translatePanel.addView(trAr, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams tpl = new LinearLayout.LayoutParams(-1, -2);
        tpl.setMargins(dp(24), dp(10), dp(24), 0);
        col.addView(translatePanel, tpl);


        col.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1f));

        controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        controls.setGravity(Gravity.CENTER_HORIZONTAL);
        controls.setPadding(dp(18), dp(8), dp(18), dp(30));
        col.addView(controls, new LinearLayout.LayoutParams(-1, -2));

        setContentView(root);
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBack);
        }
        try {
            PowerManager pm = getSystemService(PowerManager.class);
            if (pm.isWakeLockLevelSupported(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK))
                prox = pm.newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, com.r3.common.Loc.t("3r:proximity"));
        } catch (Exception ignored) {}
        bind(c);
        GlassInCallService.onAudio = () -> { lastState = -99; render(); };
        h.postDelayed(tick, 1000);
    }

    private TextView chip(String t, int color) {
        TextView v = G.tv(this, t, 12, 0xFFFFFFFF);
        v.setPadding(dp(12), dp(5), dp(12), dp(5));
        v.setBackground(G.round(this, 14, color));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(dp(4), 0, dp(4), 0);
        v.setLayoutParams(lp);
        return v;
    }

    @Override protected void onStart() {
        super.onStart();
        visible = true;
        CallOverlay.sync(this);
    }

    @Override protected void onStop() {
        visible = false;
        CallOverlay.sync(this);
        super.onStop();
    }

    @Override
    protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        Call c = GlassInCallService.current;
        if (c != null && c != call) {
            if (call != null) call.unregisterCallback(cb);
            ended = false; retry = false; keypadOpen = false; lastState = -99; countdown = 10;
            bind(c);
        }
    }

    private void bind(Call c) {
        call = c;
        c.registerCallback(cb);
        number = GlassInCallService.numberOf(c);
        incoming = c.getState() == Call.STATE_RINGING;
        if (Build.VERSION.SDK_INT >= 29) {
            int d = c.getDetails().getCallDirection();
            if (d == Call.Details.DIRECTION_INCOMING) incoming = true;
            else if (d == Call.Details.DIRECTION_OUTGOING) incoming = false;
        }
        contactName = "";
        contactLabel = "";
        nameT.setText(number.isEmpty() ? com.r3.common.Loc.t("Unknown") : number);
        nameT.setTextSize(number.length() > 12 ? 30 : 36);
        avatar.bind("", null, number);
        contactId = -1;
        applyRelation();
        bg.setVisibility(View.GONE);
        simLabel = SimInfo.describe(this, c);
        simChip.setText(simLabel);
        simChip.setVisibility(simLabel.isEmpty() ? View.GONE : View.VISIBLE);
        refreshSub();
        lookup();
        render();
    }

    private String simLabel(Call c) {
        try {
            if (c.getDetails().getAccountHandle() == null) return "";
            PhoneAccount pa = getSystemService(TelecomManager.class).getPhoneAccount(c.getDetails().getAccountHandle());
            if (pa != null && pa.getLabel() != null) return pa.getLabel().toString();
        } catch (Exception ignored) {}
        return "";
    }

    private void applyRelation() {
        rel = Relations.of(this, contactId, number);
        avatar.setRelation(rel);
        effect.setEffect(rel == null ? 0 : rel.effect);
        pulse.setColor(T.lighten(rel == null ? T.accent(this) : rel.color, 0.25f));
        if (rel == null) relChip.setVisibility(View.GONE);
        else {
            relChip.setText(rel.label());
            relChip.setBackground(G.round(this, 14, (rel.color & 0x00FFFFFF) | 0xCC000000));
            relChip.setVisibility(View.VISIBLE);
        }
    }

    // ---------------- merge calls (conference) ----------------
    private void mergeCalls() {
        final java.util.List<Call> pool = new java.util.ArrayList<>();
        for (Call c : GlassInCallService.calls) {
            if (c.getParent() == null && c.getState() != Call.STATE_DISCONNECTED && c.getState() != Call.STATE_RINGING) pool.add(c);
        }
        if (pool.size() < 2) {
            Toast.makeText(this, com.r3.common.Loc.t("Need two calls to merge"), Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[pool.size()];
        for (int i = 0; i < pool.size(); i++) labels[i] = callLabel(pool.get(i));
        final boolean[] checked = new boolean[pool.size()];
        final AlertDialog dlg = new AlertDialog.Builder(this).setTitle(com.r3.common.Loc.t("Pick two calls to join"))
                .setMultiChoiceItems(labels, checked, (d, which, on) -> checked[which] = on)
                .setPositiveButton(com.r3.common.Loc.t("Merge"), null)
                .setNegativeButton(com.r3.common.Loc.t("Cancel"), null).create();
        dlg.setOnShowListener(x -> dlg.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            java.util.List<Call> two = new java.util.ArrayList<>();
            for (int i = 0; i < checked.length; i++) if (checked[i]) two.add(pool.get(i));
            if (two.size() != 2) {
                Toast.makeText(this, com.r3.common.Loc.t("Pick exactly two calls"), Toast.LENGTH_SHORT).show();
                return;
            }
            dlg.dismiss();
            joinPair(two.get(0), two.get(1));
        }));
        dlg.show();
    }

    private String callLabel(Call c) {
        String n = GlassInCallService.numberOf(c);
        String nm = G.name(this, n);
        String st = c.getState() == Call.STATE_ACTIVE ? com.r3.common.Loc.t("active")
                : c.getState() == Call.STATE_HOLDING ? com.r3.common.Loc.t("On hold") : com.r3.common.Loc.t("calling");
        return (nm.isEmpty() ? n : nm) + "  \u2022  " + st;
    }

    /** Puts one call on hold, keeps the other active, then joins them into one conference. */
    private void joinPair(Call a, Call b) {
        try {
            Call act = a, hold = b;
            if (b.getState() == Call.STATE_ACTIVE && a.getState() != Call.STATE_ACTIVE) { act = b; hold = a; }
            if (act.getState() == Call.STATE_HOLDING) act.unhold();
            if (hold.getState() == Call.STATE_ACTIVE) hold.hold();
            final Call fa = act, fb = hold;
            h.postDelayed(() -> {
                try { fa.conference(fb); }
                catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("This call can't be merged"), Toast.LENGTH_SHORT).show(); }
            }, 600);
        } catch (Exception e) {
            Toast.makeText(this, com.r3.common.Loc.t("This call can't be merged"), Toast.LENGTH_SHORT).show();
        }
    }


    private void refreshSub() {
        String s = contactLabel;
        if (!contactName.isEmpty() && !number.isEmpty()) s = s.isEmpty() ? number : number + "  \u2022  " + s;
        subT.setText(s);
    }

    private boolean usePhoto() {
        int ov = sp.getInt("photo_" + G.key(number), 0);
        if (ov == 1) return true;
        if (ov == 2) return false;
        return incoming ? sp.getBoolean("photoIn", true) : sp.getBoolean("photoOut", true);
    }

    private void lookup() {
        final String n = number;
        if (n.isEmpty()) return;
        new Thread(() -> {
            String name = "", label = "", photo = null;
            long cid = -1;
            if (checkSelfPermission(android.Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                Cursor c = null;
                try {
                    c = getContentResolver().query(Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(n)),
                            new String[]{ContactsContract.PhoneLookup.DISPLAY_NAME, ContactsContract.PhoneLookup.PHOTO_URI,
                                    ContactsContract.PhoneLookup.TYPE, ContactsContract.PhoneLookup.LABEL, ContactsContract.PhoneLookup._ID}, null, null, null);
                    if (c != null && c.moveToFirst()) {
                        name = c.getString(0) == null ? "" : c.getString(0);
                        photo = c.getString(1);
                        cid = c.getLong(4);
                        label = String.valueOf(ContactsContract.CommonDataKinds.Phone.getTypeLabel(getResources(), c.getInt(2), c.getString(3)));
                    }
                } catch (Exception ignored) {
                } finally { if (c != null) c.close(); }
            }
            Bitmap bm = null;
            if (photo != null && usePhoto()) {
                try {
                    InputStream in = getContentResolver().openInputStream(Uri.parse(photo));
                    BitmapFactory.Options o = new BitmapFactory.Options();
                    o.inSampleSize = 1;
                    bm = BitmapFactory.decodeStream(in, null, o);
                    if (in != null) in.close();
                } catch (Exception ignored) {}
            }
            final String fn = name, fl = label, fp = photo;
            final long fcid = cid;
            final Bitmap fb = bm;
            h.post(() -> {
                if (!n.equals(number)) return;
                contactName = fn;
                contactLabel = fl;
                contactId = fcid;
                if (!fn.isEmpty()) nameT.setText(fn);
                avatar.bind(fn, fp, number);
                applyRelation();
                refreshSub();
                if (fb != null) {
                    bg.setImageBitmap(fb);
                    bg.setVisibility(View.VISIBLE);
                    if (Build.VERSION.SDK_INT >= 31 && sp.getBoolean("photoBlur", false))
                        bg.setRenderEffect(RenderEffect.createBlurEffect(28f, 28f, Shader.TileMode.CLAMP));
                }
            });
        }).start();
    }

    // ---------------- status ----------------
    private void updateStatus() {
        if (call == null) return;
        String st;
        switch (call.getState()) {
            case Call.STATE_RINGING: st = "Incoming call\u2026"; break;
            case Call.STATE_HOLDING: st = "On hold"; break;
            case Call.STATE_ACTIVE: {
                long sec = Math.max(0, (System.currentTimeMillis() - call.getDetails().getConnectTimeMillis()) / 1000);
                st = sec >= 3600 ? String.format(Locale.US, com.r3.common.Loc.t("%d:%02d:%02d"), sec / 3600, (sec / 60) % 60, sec % 60)
                        : String.format(Locale.US, com.r3.common.Loc.t("%02d:%02d"), sec / 60, sec % 60);
                break;
            }
            default: st = com.r3.common.Loc.t("Calling\u2026");
        }
        if (CallRecorder.isActive()) {
            long rs = Math.max(0, (System.currentTimeMillis() - CallRecorder.startedAt()) / 1000);
            st += "   \u25CF " + com.r3.common.Loc.t("Recording") + " " + String.format(Locale.US, "%02d:%02d", rs / 60, rs % 60);
            statusT.setTextColor(0xFFFF453A);
        } else statusT.setTextColor(0xFFFFFFFF);
        statusT.setText(st);
    }

    private void updateProximity(CallAudioState as, int state) {
        if (prox == null) return;
        boolean ear = as == null || as.getRoute() == CallAudioState.ROUTE_EARPIECE || as.getRoute() == CallAudioState.ROUTE_WIRED_HEADSET;
        boolean want = sp.getBoolean("proximity", true) && ear && !keypadOpen && !ended
                && (state == Call.STATE_ACTIVE || state == Call.STATE_DIALING || state == Call.STATE_CONNECTING);
        try {
            if (want && !prox.isHeld()) prox.acquire(4 * 60 * 60 * 1000L);
            else if (!want && prox.isHeld()) prox.release();
        } catch (Exception ignored) {}
    }

    // ---------------- controls ----------------
    private LinearLayout deckBtn(int icon, String label, boolean on, Runnable r) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        Drawable bgd = on ? T.accentBg(this, 30) : G.round(this, 30, 0x22FFFFFF);
        c.addView(T.badge(this, icon, 58, 26, bgd, 0xFFFFFFFF));
        TextView l = G.tv(this, label, 11, 0xFFFFFFFF);
        l.setGravity(Gravity.CENTER);
        l.setSingleLine(true);
        l.setPadding(0, dp(5), 0, 0);
        l.setTag("label");
        c.addView(l, new LinearLayout.LayoutParams(-1, -2));
        c.setOnClickListener(v -> r.run());
        c.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        return c;
    }

    private LinearLayout deckRow(LinearLayout... vs) {
        LinearLayout r = new LinearLayout(this);
        r.setPadding(0, dp(6), 0, dp(6));
        for (LinearLayout v : vs) r.addView(v);
        return r;
    }

    private LinearLayout deck() {
        LinearLayout d = new LinearLayout(this);
        d.setOrientation(LinearLayout.VERTICAL);
        d.setPadding(dp(8), dp(10), dp(8), dp(10));
        d.setBackground(G.grad(this, 34, new int[]{0x40FFFFFF, 0x18FFFFFF}, 0x55FFFFFF));
        return d;
    }

    private View endButton() {
        FrameLayout end = T.badge(this, R.drawable.ic_call_end, 76, 34, G.red(this, 38), 0xFFFFFFFF);
        ((LinearLayout.LayoutParams) end.getLayoutParams()).topMargin = dp(16);
        end.setOnClickListener(v -> call.disconnect());
        return end;
    }

    private LinearLayout pill(int icon, String label, Runnable r) {
        LinearLayout p = new LinearLayout(this);
        p.setGravity(Gravity.CENTER_VERTICAL);
        p.setPadding(dp(16), dp(10), dp(18), dp(10));
        p.setBackground(G.grad(this, 22, new int[]{0x44FFFFFF, 0x22FFFFFF}, 0x66FFFFFF));
        p.addView(T.icon(this, icon, 18, 0xFFFFFFFF));
        TextView t = G.tv(this, label, 14, 0xFFFFFFFF);
        t.setPadding(dp(8), 0, 0, 0);
        p.addView(t);
        p.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(dp(5), 0, dp(5), 0);
        p.setLayoutParams(lp);
        return p;
    }

    private void render() {
        if (call == null) return;
        int s = call.getState();
        GlassInCallService svc = GlassInCallService.inst;
        CallAudioState as = svc == null ? null : svc.getCallAudioState();
        updateProximity(as, s);
        pulse.setActive(s != Call.STATE_HOLDING);
        wave.setActive(s == Call.STATE_ACTIVE);
        if (s == Call.STATE_DISCONNECTED) { onDisconnected(); return; }
        if (s == lastState) { updateStatus(); return; }
        lastState = s;
        updateStatus();
        controls.removeAllViews();

        if (s == Call.STATE_RINGING) {
            LinearLayout quick = new LinearLayout(this);
            quick.setGravity(Gravity.CENTER);
            quick.addView(pill(R.drawable.ic_sms, com.r3.common.Loc.t("Message"), this::quickReply));
            quick.addView(pill(R.drawable.ic_alarm, com.r3.common.Loc.t("Remind me"), () -> {
                call.reject(false, null);
                try {
                    startActivity(new Intent(AlarmClock.ACTION_SET_TIMER)
                            .putExtra(AlarmClock.EXTRA_LENGTH, 3600)
                            .putExtra(AlarmClock.EXTRA_MESSAGE, com.r3.common.Loc.t("Call back ") + (contactName.isEmpty() ? number : contactName))
                            .putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                } catch (Exception ignored) {}
            }));
            controls.addView(quick, new LinearLayout.LayoutParams(-2, -2));
            CallViews.SlideAnswer slide = new CallViews.SlideAnswer(this, new CallViews.SlideAnswer.L() {
                @Override public void onAnswer() { call.answer(VideoProfile.STATE_AUDIO_ONLY); }
                @Override public void onDecline() { call.reject(false, null); }
            });
            LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(-1, dp(78));
            sl.setMargins(dp(10), dp(22), dp(10), dp(8));
            controls.addView(slide, sl);
            return;
        }
        stage.setVisibility(keypadOpen ? View.GONE : View.VISIBLE);
        wave.setVisibility(keypadOpen ? View.GONE : View.VISIBLE);
        if (keypadOpen) { buildKeypad(); return; }

        boolean muted = as != null && as.isMuted();
        boolean spk = as != null && as.getRoute() == CallAudioState.ROUTE_SPEAKER;
        boolean btAvail = as != null && (as.getSupportedRouteMask() & CallAudioState.ROUTE_BLUETOOTH) != 0;
        boolean btOn = as != null && as.getRoute() == CallAudioState.ROUTE_BLUETOOTH;
        boolean holding = s == Call.STATE_HOLDING;

        LinearLayout deck = deck();
        List<LinearLayout> items = new ArrayList<>();
        for (String id : btnOrder()) {
            LinearLayout b = deckBtnFor(id, muted, spk, btAvail, btOn, holding, svc);
            if (b != null) items.add(b);
        }
        for (int i = 0; i < items.size(); i += 4) {
            LinearLayout[] r = new LinearLayout[4];
            for (int k = 0; k < 4; k++) {
                if (i + k < items.size()) r[k] = items.get(i + k);
                else { r[k] = new LinearLayout(this); r[k].setLayoutParams(new LinearLayout.LayoutParams(0, 1, 1f)); }
            }
            deck.addView(deckRow(r));
        }
        controls.addView(deck, new LinearLayout.LayoutParams(-1, -2));
        controls.addView(endButton());
    }

    /** Saved button order; hidden ids are left out. */
    private String[] btnOrder() {
        String saved = sp.getString("inCallBtns", BTN_DEFAULT);
        String hidden = "," + sp.getString("inCallBtnOff", "") + ",";
        List<String> out = new ArrayList<>();
        for (String id : saved.split(",")) {
            id = id.trim();
            boolean known = false;
            for (String k : BTN_IDS) if (k.equals(id)) { known = true; break; }
            if (!known || out.contains(id) || hidden.contains("," + id + ",")) continue;
            if (id.equals("record") && !sp.getBoolean("callRec", false)) continue;
            if (id.equals("translate") && !sp.getBoolean("liveTranslate", true)) continue;
            out.add(id);
        }
        return out.toArray(new String[0]);
    }

    private LinearLayout deckBtnFor(String id, boolean muted, boolean spk, boolean btAvail, boolean btOn, boolean holding, GlassInCallService svc) {
        switch (id) {
            case "mute": return deckBtn(muted ? R.drawable.ic_mic_off : R.drawable.ic_mic, com.r3.common.Loc.t("Mute"), muted, () -> { if (svc != null) svc.setMuted(!muted); });
            case "speaker": return deckBtn(R.drawable.ic_volume, com.r3.common.Loc.t("Speaker"), spk, () -> {
                if (svc != null) svc.setAudioRoute(spk ? CallAudioState.ROUTE_EARPIECE : CallAudioState.ROUTE_SPEAKER);
            });
            case "keypad": return deckBtn(R.drawable.ic_dialpad, com.r3.common.Loc.t("Keypad"), false, () -> { keypadOpen = true; lastState = -99; render(); });
            case "hold": return deckBtn(R.drawable.ic_pause, com.r3.common.Loc.t("Hold"), holding, () -> { if (holding) call.unhold(); else call.hold(); });
            case "merge": return deckBtn(R.drawable.ic_people, com.r3.common.Loc.t("Merge"), false, this::mergeCalls);
            case "addcall": return deckBtn(R.drawable.ic_person_add, com.r3.common.Loc.t("Add call"), false, () ->
                    startActivity(new Intent(this, DialerActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
            case "notes": return deckBtn(R.drawable.ic_edit, com.r3.common.Loc.t("Notes"), false, this::showNotes);
            case "bt": return btAvail ? deckBtn(R.drawable.ic_bluetooth, com.r3.common.Loc.t("Bluetooth"), btOn, () -> {
                if (svc != null) svc.setAudioRoute(btOn ? CallAudioState.ROUTE_EARPIECE : CallAudioState.ROUTE_BLUETOOTH);
            }) : deckBtn(R.drawable.ic_sms, com.r3.common.Loc.t("Message"), false, () -> Dial.sms(this, number));
            case "record": return deckBtn(R.drawable.ic_record, CallRecorder.isActive() ? com.r3.common.Loc.t("Stop") : com.r3.common.Loc.t("Record"), CallRecorder.isActive(), this::toggleRecording);
            case "translate": return deckBtn(R.drawable.ic_translate, com.r3.common.Loc.t("Translate"), translating, this::toggleTranslate);
        }
        return null;
    }

    // ---------------- call recording ----------------
    private void toggleRecording() {
        if (CallRecorder.isActive()) {
            CallRecorder.stop(this, true);
            Toast.makeText(this, com.r3.common.Loc.t("Saved to this contact's recordings"), Toast.LENGTH_SHORT).show();
            lastState = -99; render();
            return;
        }
        if (checkSelfPermission("android.permission.RECORD_AUDIO") != PackageManager.PERMISSION_GRANTED) {
            micForTranslate = false;
            requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, REQ_MIC);
            return;
        }
        startRecordingNow();
    }

    private void startRecordingNow() {
        GlassInCallService svc = GlassInCallService.inst;
        if (svc != null) svc.setAudioRoute(CallAudioState.ROUTE_SPEAKER);
        CallRecorder.start(this, number, sp.getBoolean("recNotice", true), reason ->
                runOnUiThread(() -> Toast.makeText(this, com.r3.common.Loc.t("Recording could not start. Android blocked the call audio on this device; keep the speaker on and try again."), Toast.LENGTH_LONG).show()));
        lastState = -99; render();
        silenceChecks = 0;
        h.postDelayed(silenceTick, 1500);
    }

    private int silenceChecks = 0;
    private final Runnable silenceTick = new Runnable() {
        @Override public void run() {
            if (!CallRecorder.isActive()) return;
            if (CallRecorder.maxAmplitude() > 0) return; // call audio is reaching the mic
            silenceChecks++;
            if (silenceChecks >= 4) {
                if (!RecHelperService.isEnabled(InCallActivity.this)) {
                    Toast.makeText(InCallActivity.this, com.r3.common.Loc.t("This phone is blocking call audio. Turn on the 3R call audio helper: 3R Phone settings > Call recording & translation."), Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(InCallActivity.this, com.r3.common.Loc.t("No call sound is reaching the microphone. This device may be blocking call recording; the recording could be silent."), Toast.LENGTH_LONG).show();
                }
                return;
            }
            h.postDelayed(this, 1200);
        }
    };

    // ---------------- live translation ----------------
    private void toggleTranslate() {
        if (translating) { stopTranslate(); lastState = -99; render(); return; }
        if (checkSelfPermission("android.permission.RECORD_AUDIO") != PackageManager.PERMISSION_GRANTED) {
            micForTranslate = true;
            requestPermissions(new String[]{"android.permission.RECORD_AUDIO"}, REQ_MIC);
            return;
        }
        startTranslateNow();
    }

    private void startTranslateNow() {
        GlassInCallService svc = GlassInCallService.inst;
        if (svc != null) svc.setAudioRoute(CallAudioState.ROUTE_SPEAKER);
        translating = true;
        trStatus.setText(com.r3.common.Loc.t("Downloading translation..."));
        trEn.setText("");
        trAr.setText("");
        translatePanel.setVisibility(View.VISIBLE);
        h.postDelayed(() -> {
            if (translating && trEn.getText().length() == 0) {
                String why = CallRecorder.isActive()
                        ? com.r3.common.Loc.t("Still no voice. Translation and recording share the microphone; stop the recording, or turn the speaker up.")
                        : (RecHelperService.isEnabled(this)
                            ? com.r3.common.Loc.t("Still no voice. Keep the speaker on; this phone may be blocking live translation during calls.")
                            : com.r3.common.Loc.t("Still no voice. Turn the speaker on, and turn on the 3R call audio helper in settings so the app can hear the call."));
                trStatus.setText(why);
            }
        }, 9000);
        translator.start(this, new LiveTranslate.Cb() {
            @Override public void onLine(String en, String ar) {
                runOnUiThread(() -> { trStatus.setText(com.r3.common.Loc.t("Listening...")); trEn.setText(en); trAr.setText(ar); });
            }
            @Override public void onStatus(String st) {
                runOnUiThread(() -> trStatus.setText(st));
            }
        });
        lastState = -99; render();
    }

    private void stopTranslate() {
        translating = false;
        translator.stop();
        if (translatePanel != null) translatePanel.setVisibility(View.GONE);
    }

    @Override public void onRequestPermissionsResult(int req, String[] perms, int[] grants) {
        super.onRequestPermissionsResult(req, perms, grants);
        if (req == REQ_MIC) {
            boolean ok = grants.length > 0 && grants[0] == PackageManager.PERMISSION_GRANTED;
            if (ok && micForTranslate) startTranslateNow();
            else if (ok) startRecordingNow();
            else Toast.makeText(this, com.r3.common.Loc.t("Allow the microphone to use this feature"), Toast.LENGTH_LONG).show();
        }
    }

    private void showNotes() {
        final String key = "notes_" + (G.key(number).isEmpty() ? "unknown" : G.key(number));
        String old = sp.getString(key, "");
        EditText et = com.r3.common.Loc.edit(this);
        et.setHint(com.r3.common.Loc.t("Write a note about this call\u2026"));
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        et.setMinLines(3);
        new AlertDialog.Builder(this).setTitle(com.r3.common.Loc.t("Call notes") + (contactName.isEmpty() ? "" : " \u2022 " + contactName))
                .setMessage(old.isEmpty() ? com.r3.common.Loc.t("Notes are saved on this contact's profile.") : old)
                .setView(et)
                .setPositiveButton(com.r3.common.Loc.t("Save"), (d, w) -> {
                    String t = et.getText().toString().trim();
                    if (t.isEmpty()) return;
                    String line = "\u2022 " + new SimpleDateFormat(com.r3.common.Loc.t("d MMM HH:mm"), Locale.getDefault()).format(new Date()) + "  " + t;
                    sp.edit().putString(key, old.isEmpty() ? line : old + com.r3.common.Loc.t("\n") + line).apply();
                }).setNegativeButton(com.r3.common.Loc.t("Close"), null).show();
    }

    private void closeKeypad() { keypadOpen = false; lastState = -99; render(); }

    private void handleBack() {
        if (keypadOpen) closeKeypad(); else finish();
    }

    @Override public void onBackPressed() { handleBack(); }

    private void buildKeypad() {
        controls.addView(pill(R.drawable.ic_back, com.r3.common.Loc.t("Back to call"), this::closeKeypad), new LinearLayout.LayoutParams(-2, -2));
        dtmfT = G.tv(this, dtmf.toString(), 28, 0xFFFFFFFF);
        dtmfT.setGravity(Gravity.CENTER);
        controls.addView(dtmfT, new LinearLayout.LayoutParams(-1, dp(40)));
        String[][] rows = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"*", "0", "#"}};
        for (String[] r : rows) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER);
            for (String k : r) {
                TextView t = G.tv(this, k, 24, 0xFFFFFFFF);
                t.setGravity(Gravity.CENTER);
                t.setBackground(G.round(this, 34, 0x22FFFFFF));
                t.setOnClickListener(v -> {
                    char ch = k.charAt(0);
                    call.playDtmfTone(ch);
                    h.postDelayed(() -> { if (call != null) call.stopDtmfTone(); }, 130);
                    dtmf.append(ch);
                    dtmfT.setText(dtmf);
                });
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(62), dp(62));
                lp.setMargins(dp(10), dp(3), dp(10), dp(3));
                row.addView(t, lp);
            }
            controls.addView(row);
        }
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER);
        FrameLayout hide = T.badge(this, R.drawable.ic_back, 56, 26, G.round(this, 28, 0x22FFFFFF), 0xFFFFFFFF);
        hide.setOnClickListener(v -> closeKeypad());
        bar.addView(hide);
        FrameLayout end = T.badge(this, R.drawable.ic_call_end, 66, 30, G.red(this, 33), 0xFFFFFFFF);
        ((LinearLayout.LayoutParams) end.getLayoutParams()).leftMargin = dp(24);
        end.setOnClickListener(v -> call.disconnect());
        bar.addView(end);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
        bl.topMargin = dp(10);
        controls.addView(bar, bl);
    }

    private void quickReply() {
        final String[] msgs = {com.r3.common.Loc.t("Sorry, I can't talk right now."), com.r3.common.Loc.t("I'll call you back."), com.r3.common.Loc.t("Can I call you later?"), com.r3.common.Loc.t("Can't talk now, what's up?")};
        new AlertDialog.Builder(this).setTitle(com.r3.common.Loc.t("Reply with message")).setItems(msgs, (d, w) -> {
            try { call.reject(true, msgs[w]); } catch (Exception e) { call.reject(false, null); }
        }).show();
    }

    private void onDisconnected() {
        if (ended) return;
        ended = true;
        keypadOpen = false;
        updateProximity(null, Call.STATE_DISCONNECTED);
        if (CallRecorder.isActive()) CallRecorder.stop(this, true);
        stopTranslate();
        controls.removeAllViews();
        wave.setActive(false);
        DisconnectCause dc = call.getDetails().getDisconnectCause();
        int code = dc == null ? DisconnectCause.UNKNOWN : dc.getCode();
        String reason = com.r3.common.Loc.t("Call ended");
        retry = false;
        if (!incoming) {
            if (code == DisconnectCause.BUSY) { reason = com.r3.common.Loc.t("Line busy"); retry = true; }
            else if (code == DisconnectCause.ERROR) { reason = com.r3.common.Loc.t("Call failed"); retry = true; }
            else if (code == DisconnectCause.REJECTED) { reason = com.r3.common.Loc.t("Call declined"); retry = true; }
            else if (code == DisconnectCause.RESTRICTED) reason = com.r3.common.Loc.t("Call restricted");
        } else if (code == DisconnectCause.MISSED) reason = com.r3.common.Loc.t("Missed call");
        statusT.setText(reason);
        if (retry) {
            countdown = 10;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER);
            LinearLayout cancel = retryBtn(R.drawable.ic_close, com.r3.common.Loc.t("Cancel (10)"), G.circle(0xFF6B7380), this::finish);
            cancelLabel = (TextView) cancel.findViewWithTag("label");
            LinearLayout redial = retryBtn(R.drawable.ic_call, com.r3.common.Loc.t("Redial"), G.circle(T.accent(this)), () -> {
                Dial.call(this, number);
                finish();
            });
            row.addView(cancel);
            row.addView(redial);
            controls.addView(row, new LinearLayout.LayoutParams(-1, -2));
        } else {
            h.postDelayed(this::finish, 900);
        }
    }

    private LinearLayout retryBtn(int icon, String label, Drawable bgd, Runnable r) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(T.badge(this, icon, 78, 34, bgd, 0xFFFFFFFF));
        TextView l = G.tv(this, label, 14, 0xFFFFFFFF);
        l.setGravity(Gravity.CENTER);
        l.setPadding(0, dp(6), 0, 0);
        l.setTag("label");
        c.addView(l, new LinearLayout.LayoutParams(-1, -2));
        c.setOnClickListener(v -> r.run());
        c.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        return c;
    }

    @Override
    protected void onDestroy() {
        h.removeCallbacksAndMessages(null);
        visible = false;
        try { if (prox != null && prox.isHeld()) prox.release(); } catch (Exception ignored) {}
        GlassInCallService.onAudio = null;
        if (call != null) call.unregisterCallback(cb);
        stopTranslate();
        if (ended && CallRecorder.isActive()) CallRecorder.stop(this, true);
        super.onDestroy();
    }
}
