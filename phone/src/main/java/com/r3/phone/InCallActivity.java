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
    /** 1.0 on a tall phone, smaller when the screen has less height: every size on this screen comes from it. */
    private float ui = 1f;

    private Call call;
    private String number = "";
    private boolean incoming = false, ended = false, retry = false, keypadOpen = false;
    private int lastState = -99, countdown = 10;
    private TextView nameT, subT, statusT, simChip, relChip, dtmfT, cancelLabel;
    /** True while the number on the line is on the private list and the list is locked. */
    private boolean priv;
    private AvatarView avatar;
    private CallViews.PulseView pulse;
    private CallViews.WaveView wave;
    private EffectView effect;
    private FrameLayout stage;
    /** The wash that follows the swipe: green as he drags to answer, red as he drags to decline. */
    private View answerTint;
    private long contactId = -1;
    private Relations.R rel;
    private ImageView bg;
    private LinearLayout controls, chips;
    private String contactName = "", contactLabel = "", simLabel = "";
    private SharedPreferences sp;
    private final Handler h = new Handler(Looper.getMainLooper());
    private LinearLayout callStrip;
    /** When he last picked a call himself, so the screen does not jump to another one right after. */
    private long switchedAt = 0;
    /** The keypad hides the screen-off sensor while it is open; the call service reads this. */
    static volatile boolean keypadVisible = false;
    private final StringBuilder dtmf = new StringBuilder();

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

    /** Everything here is sized from the height the screen actually has, never from a fixed dp. */
    private float uiScale() {
        int h = getResources().getConfiguration().screenHeightDp;
        if (h <= 0) return 1f;
        return Math.max(0.62f, Math.min(1f, h / 780f));
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true); }
        G.style(this);
        sp = T.sp(this);
        ui = uiScale();
        Call c = GlassInCallService.current;
        if (c == null) { finish(); return; }

        FrameLayout root = new FrameLayout(this);
        bg = new ImageView(this);
        bg.setScaleType(ImageView.ScaleType.CENTER_CROP);
        bg.setVisibility(View.GONE);
        root.addView(bg, new FrameLayout.LayoutParams(-1, -1));
        View dim = new View(this);
        // Calm and glass are both light pages: the same flat surface, the same dark ink on it.
        int calm = (T.mode(this) == 3 || T.mode(this) == 0) ? 1 : 0;
        // The photo used to sit under an 87% black wash, which buried it. It is light enough to read
        // now across the middle, and still darkest at the foot, where the button deck needs a floor.
        int ov = calm == 1 ? 0x00FAFAF8 : 0x990A0D16;
        if (calm == 1) {
            dim.setBackgroundColor(com.r3.common.G.glassLook(this) ? com.r3.common.G.GLASS_PAGE : 0xFFFAFAF8);
        } else {
            dim.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                    new int[]{ov, (ov & 0x00FFFFFF) | 0x22000000, (ov & 0x00FFFFFF) | 0xB8000000}));
        }
        root.addView(dim, new FrameLayout.LayoutParams(-1, -1));
        effect = new EffectView(this);
        effect.setEffect(0);
        effect.setClipBounds(null);
        if (calm == 1) effect.setVisibility(View.GONE);   // the light look keeps its surface still
        root.addView(effect, new FrameLayout.LayoutParams(-1, -1));

        CallFit fit = new CallFit(this);
        fit.setOnApplyWindowInsetsListener((v, ins) -> {
            int top = ins.getSystemWindowInsetTop(), bottom = ins.getSystemWindowInsetBottom();
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sb = ins.getInsets(android.view.WindowInsets.Type.systemBars()
                        | android.view.WindowInsets.Type.displayCutout());
                top = Math.max(top, sb.top);
                bottom = Math.max(bottom, sb.bottom);
            }
            v.setPadding(0, top, 0, bottom);      // the bars take their space instead of sitting on the buttons
            return ins;
        });
        root.addView(fit, new FrameLayout.LayoutParams(-1, -1));
        answerTint = new View(this);
        answerTint.setBackgroundColor(0x00000000);
        answerTint.setClickable(false);
        answerTint.setFocusable(false);
        root.addView(answerTint, new FrameLayout.LayoutParams(-1, -1));

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        fit.addView(col, new FrameLayout.LayoutParams(-1, -1));

        chips = new LinearLayout(this);
        chips.setGravity(Gravity.CENTER);
        chips.setPadding(dp(16), dp(10 * ui), dp(16), 0);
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
        int avSize = Math.round(128 * ui);
        avatar = new AvatarView(this, avSize);
        stage.addView(avatar, new FrameLayout.LayoutParams(dp(avSize), dp(avSize), Gravity.CENTER));
        // The photo and its pulse rings sit in the middle of the stage, always: there is no placement
        // setting. The rings are laid out over the whole stage, so they stay centred on the picture.
        CallDeck.clearPhotoPos(sp);   // drop a placement an older build stored
        col.addView(stage, new LinearLayout.LayoutParams(dp(Math.round(300 * ui)), dp(Math.round(280 * ui))));

        nameT = G.tv(this, "", Math.round(36 * ui), 0xFFFFFFFF);
        nameT.setTypeface(com.r3.common.Loc.bold());
        nameT.setGravity(Gravity.CENTER);
        nameT.setSingleLine(true);
        nameT.setPadding(dp(20), dp(4), dp(20), 0);
        if (T.mode(this) != 3 && !com.r3.common.G.glassLook(this)) nameT.setShadowLayer(10, 0, 2, 0x66000000);
        col.addView(nameT, new LinearLayout.LayoutParams(-1, -2));

        subT = G.tv(this, "", Math.round(15 * ui), 0xCCFFFFFF);
        subT.setGravity(Gravity.CENTER);
        subT.setPadding(0, dp(4), 0, 0);
        col.addView(subT, new LinearLayout.LayoutParams(-1, -2));

        statusT = G.tv(this, "", Math.round(19 * ui), 0xFFFFFFFF);
        statusT.setGravity(Gravity.CENTER);
        statusT.setPadding(0, dp(8), 0, 0);
        col.addView(statusT, new LinearLayout.LayoutParams(-1, -2));

        wave = new CallViews.WaveView(this, T.lighten(T.accent(this), 0.35f));
        LinearLayout.LayoutParams wl = new LinearLayout.LayoutParams(dp(Math.round(230 * ui)), dp(Math.round(34 * ui)));
        wl.topMargin = dp(12 * ui);
        col.addView(wave, wl);

        col.addView(new View(this), new LinearLayout.LayoutParams(-1, 0, 1f));

        // Two or three calls at once: one card per call, tap to switch, the red button ends that one.
        callStrip = new LinearLayout(this);
        callStrip.setOrientation(LinearLayout.HORIZONTAL);
        callStrip.setPadding(dp(10), dp(6 * ui), dp(10), dp(6));
        callStrip.setVisibility(View.GONE);
        android.widget.HorizontalScrollView stripScroll = new android.widget.HorizontalScrollView(this);
        stripScroll.setHorizontalScrollBarEnabled(false);
        stripScroll.setFillViewport(false);
        stripScroll.addView(callStrip);
        col.addView(stripScroll, new LinearLayout.LayoutParams(-1, -2));

        controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.VERTICAL);
        controls.setGravity(Gravity.CENTER_HORIZONTAL);
        controls.setPadding(dp(18), dp(8 * ui), dp(18), dp(12 * ui));
        col.addView(controls, new LinearLayout.LayoutParams(-1, -2));

        setContentView(root);
        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBack);
        }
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
        GlassInCallService.uiRefresh = this::onCallsChanged;
        buildStrip();
        CallOverlay.sync(this);
    }

    @Override protected void onStop() {
        visible = false;
        if (GlassInCallService.uiRefresh != null) GlassInCallService.uiRefresh = null;
        CallOverlay.sync(this);
        Proximity.update(this, false);      // off this screen the keypad is gone, so the ear sensor takes over again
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

    /** Paints the whole screen the way the finger is going, before he lets go. */
    private void tintWith(float progress) {
        if (answerTint == null) return;
        float p = Math.min(1f, Math.abs(progress));
        if (p < 0.02f) { answerTint.setBackgroundColor(0x00000000); return; }
        int alpha = (int) (p * 0x3D);                       // light, so the name and the buttons stay readable
        int rgb = progress > 0 ? 0x2E7D4F : 0xB3261E;       // green for answer, red for decline
        answerTint.setBackgroundColor((alpha << 24) | rgb);
    }

    private void bind(Call c) {
        if (call != null && call != c) {
            try { call.unregisterCallback(cb); } catch (Exception ignored) {}
        }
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
        // A number on the private list says nothing on the call screen either, in either mode: no
        // name, no number, no photo, no relationship. It was only masked for one of the two modes,
        // so a number marked "hidden completely" still showed its name here.
        priv = Private.anonymous(this, number);
        nameT.setText(priv ? com.r3.common.Loc.t("Private Number")
                : Vip.name(this, number.isEmpty() ? com.r3.common.Loc.t("Unknown") : number, number, true));
        nameT.setTextSize(Math.round((number.length() > 12 ? 30 : 36) * ui));
        avatar.bind("", null, priv ? "" : number);
        contactId = -1;
        applyRelation();
        bg.setVisibility(View.GONE);
        simLabel = SimInfo.describe(this, c);
        simChip.setText(simLabel);
        simChip.setVisibility(simLabel.isEmpty() ? View.GONE : View.VISIBLE);
        refreshSub();
        if (!priv) lookup();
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
        if (priv) {   // the relationship chip would name her as surely as her photo would
            rel = null;
            avatar.setRelation(null);
            effect.setEffect(0);
            pulse.setColor(T.lighten(T.accent(this), 0.25f));
            relChip.setVisibility(View.GONE);
            return;
        }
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
        String nm = Private.anonymous(this, n) ? "" : G.name(this, n);
        if (Private.anonymous(this, n)) n = com.r3.common.Loc.t("Private Number");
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
        if (priv) { subT.setText(""); subT.setVisibility(View.GONE); return; }
        String s = contactLabel;
        boolean named = !contactName.isEmpty() && !number.isEmpty() && !contactName.trim().equals(number.trim());
        boolean hideNumber = named && sp.getBoolean("hideNumbers", false);
        if (!contactName.isEmpty() && !number.isEmpty())
            s = s.isEmpty() ? (hideNumber ? "" : number) : (hideNumber ? s : number + "  \u2022  " + s);
        subT.setText(s);
        subT.setVisibility(s.isEmpty() ? View.GONE : View.VISIBLE);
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
                if (!fn.isEmpty()) nameT.setText(Vip.name(InCallActivity.this, fn, number, true));
                avatar.bind(fn, fp, number);
                applyRelation();
                refreshSub();
                if (fb != null) {
                    bg.setImageBitmap(fb);
                    bg.setVisibility(T.mode(this) == 3 ? View.GONE : View.VISIBLE);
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
            case Call.STATE_RINGING: st = com.r3.common.Loc.t("Incoming call\u2026"); break;
            case Call.STATE_HOLDING: st = "On hold"; break;
            case Call.STATE_ACTIVE: {
                long sec = Math.max(0, (System.currentTimeMillis() - call.getDetails().getConnectTimeMillis()) / 1000);
                st = sec >= 3600 ? String.format(Locale.US, com.r3.common.Loc.t("%d:%02d:%02d"), sec / 3600, (sec / 60) % 60, sec % 60)
                        : String.format(Locale.US, com.r3.common.Loc.t("%02d:%02d"), sec / 60, sec % 60);
                break;
            }
            default: st = AutoRedial.running(this)
                    ? String.format(com.r3.common.Loc.t("Attempt %d"), Math.max(1, AutoRedial.attempt(this)))
                    : com.r3.common.Loc.t("Calling\u2026");
        }
        statusT.setTextColor(com.r3.common.G.fg(this, 0xFFFFFFFF));
        statusT.setText(st);
    }

    // ---------------- controls ----------------
    /**
     * The one audio control on the deck. One tap moves the call to the next place it can go - earpiece,
     * then speaker, then the headset when one is connected - through Telecom's own route request, and
     * the button always says where the audio is right now.
     */
    private LinearLayout audioDeckBtn(boolean spk, boolean btOn, boolean btAvail) {
        int icon = btOn ? R.drawable.ic_bluetooth : R.drawable.ic_volume;
        String label = btOn ? com.r3.common.Loc.t("Bluetooth")
                : spk ? com.r3.common.Loc.t("Speaker") : com.r3.common.Loc.t("Earpiece");
        LinearLayout b = deckBtn(icon, label, spk || btOn, () -> {});
        CallDeck.tap(b, () -> {
            int target = nextAudioRoute();
            showAudioTarget(b, target);              // the button answers the finger before Telecom moves
            AudioRoute.switchTo(this, target);
        });
        return b;
    }

    /** The next place the audio can go on one tap: earpiece, speaker, headset. */
    private int nextAudioRoute() {
        GlassInCallService svc = GlassInCallService.inst;
        CallAudioState as = svc == null ? null : svc.getCallAudioState();
        int cur = as == null ? CallAudioState.ROUTE_EARPIECE : as.getRoute();
        return AudioRoute.nextRoute(cur, AudioRoute.btOffered(this, as));
    }

    /** The label moves with the finger; the route itself follows through Telecom. */
    private void showAudioTarget(LinearLayout b, int route) {
        String name = route == CallAudioState.ROUTE_SPEAKER ? com.r3.common.Loc.t("Speaker")
                : route == CallAudioState.ROUTE_BLUETOOTH ? com.r3.common.Loc.t("Bluetooth")
                : com.r3.common.Loc.t("Earpiece");
        TextView l = b.findViewWithTag("label");
        if (l != null) l.setText(name);
    }

    /** One deck button. The look lives in CallDeck so the settings preview cannot drift from it. */
    /**
     * The WhatsApp button: WhatsApp's own green circle with its white mark, beside the call's own
     * buttons and plainly not one of them, with the label under it like the rest of the deck.
     */
    private LinearLayout whatsappBtn() {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        View disc = T.onAccent(T.badge(this, R.drawable.ic_whatsapp, Math.round(48 * ui), Math.round(26 * ui),
                G.circle(0xFF25D366), 0xFFFFFFFF));
        cell.addView(disc);
        TextView t = G.tv(this, com.r3.common.Loc.t("WhatsApp"), 11, G.pageInk(this, 0xFFFFFFFF));
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, dp(6), 0, 0);
        cell.addView(t);
        CallDeck.tap(cell, () -> Dial.whatsapp(this, number));
        return cell;
    }

    private LinearLayout deckBtn(int icon, String label, boolean on, Runnable r) {
        return CallDeck.cell(this, icon, label, on, CallDeck.boxes(sp), ui, r);
    }


    private View endButton() {
        FrameLayout end = T.badge(this, R.drawable.ic_call_end, Math.round(76 * ui), Math.round(34 * ui), G.red(this, 38), 0xFFFFFFFF);
        ((LinearLayout.LayoutParams) end.getLayoutParams()).topMargin = dp(12 * ui);
        CallDeck.tap(end, () -> call.disconnect());
        return end;
    }

    private LinearLayout pill(int icon, String label, Runnable r) {
        LinearLayout p = new LinearLayout(this);
        p.setGravity(Gravity.CENTER_VERTICAL);
        p.setPadding(dp(16), dp(10), dp(18), dp(10));
        p.setBackground(T.mode(this) == 3 ? T.card(this, 22) : G.grad(this, 22, new int[]{0x44FFFFFF, 0x22FFFFFF}, 0x66FFFFFF));
        p.addView(T.icon(this, icon, 18, 0xFFFFFFFF));
        TextView t = G.tv(this, label, 14, 0xFFFFFFFF);
        t.setPadding(dp(8), 0, 0, 0);
        p.addView(t);
        CallDeck.tap(p, r);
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
        keypadVisible = keypadOpen;
        Proximity.update(this, keypadOpen);          // also keeps the ear sensor working behind the bubble
        buildStrip();
        pulse.setActive(s != Call.STATE_HOLDING);
        wave.setActive(s == Call.STATE_ACTIVE);
        if (s == Call.STATE_DISCONNECTED) { EarSwitch.stop(); onDisconnected(); return; }
        if (s == Call.STATE_ACTIVE && lastState != Call.STATE_ACTIVE) {
            // The call is up: the car kit takes it if one is linked, and the ear can take it back.
            EarSwitch.callStarted(this, as);
            EarSwitch.watch(this);
        }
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
            if (AnswerPick.current(this) == AnswerPick.BUTTONS) {
                LinearLayout pair = new LinearLayout(this);
                pair.setGravity(Gravity.CENTER);
                FrameLayout yes = T.badge(this, R.drawable.ic_call, 74, 32, G.green(this, 37), 0xFFFFFFFF);
                yes.setOnClickListener(v -> call.answer(VideoProfile.STATE_AUDIO_ONLY));
                FrameLayout no = T.badge(this, R.drawable.ic_call_end, 74, 32, G.red(this, 37), 0xFFFFFFFF);
                no.setOnClickListener(v -> call.reject(false, null));
                LinearLayout.LayoutParams yl = new LinearLayout.LayoutParams(dp(74), dp(74));
                yl.leftMargin = dp(10);
                yl.rightMargin = dp(10);
                pair.addView(yes, yl);
                pair.addView(no, new LinearLayout.LayoutParams(dp(74), dp(74)));
                LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1, -2);
                pl.setMargins(dp(10), dp(26), dp(10), dp(10));
                controls.addView(pair, pl);
                return;
            }
            CallViews.SlideAnswer slide = new CallViews.SlideAnswer(this, new CallViews.SlideAnswer.L() {
                @Override public void onAnswer() { call.answer(VideoProfile.STATE_AUDIO_ONLY); }
                @Override public void onDecline() { call.reject(false, null); }
                @Override public void onDrag(float progress) { tintWith(progress); }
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
        boolean btAvail = AudioRoute.btOffered(this, as);
        boolean btOn = as != null && as.getRoute() == CallAudioState.ROUTE_BLUETOOTH;
        boolean holding = s == Call.STATE_HOLDING;


        LinearLayout deck = CallDeck.panel(this, ui);
        List<View> items = new ArrayList<>();
        for (String id : CallDeck.shown(sp)) {
            LinearLayout b = deckBtnFor(id, muted, spk, btAvail, btOn, holding, svc);
            if (b != null) items.add(b);
        }
        // WhatsApp beside the call's own buttons: the same deck, one green button that opens the
        // chat with this person, so a call can be followed by a message without leaving the screen.
        if (number != null && !number.isEmpty()) items.add(whatsappBtn());
        // With every button switched off the deck is a blank bar, so it is left out.
        if (!items.isEmpty()) {
            CallDeck.rows(this, deck, items, ui);
            controls.addView(deck, new LinearLayout.LayoutParams(-1, -2));
        }
        controls.addView(endButton());
    }

    private LinearLayout deckBtnFor(String id, boolean muted, boolean spk, boolean btAvail, boolean btOn, boolean holding, GlassInCallService svc) {
        switch (id) {
            case "mute": return deckBtn(muted ? R.drawable.ic_mic_off : R.drawable.ic_mic, com.r3.common.Loc.t("Mute"), muted, () -> { if (svc != null) svc.setMuted(!muted); });
            case "speaker": return audioDeckBtn(spk, btOn, btAvail);
            case "keypad": return deckBtn(R.drawable.ic_dialpad, com.r3.common.Loc.t("Keypad"), false, () -> { keypadOpen = true; lastState = -99; render(); });
            case "hold": return deckBtn(R.drawable.ic_pause, com.r3.common.Loc.t("Hold"), holding, () -> { if (holding) call.unhold(); else call.hold(); });
            case "merge": return deckBtn(R.drawable.ic_people, com.r3.common.Loc.t("Merge"), false, this::mergeCalls);
            case "addcall": return deckBtn(R.drawable.ic_person_add, com.r3.common.Loc.t("Add call"), false, () ->
                    startActivity(new Intent(this, DialerActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)));
            case "notes": return deckBtn(R.drawable.ic_edit, com.r3.common.Loc.t("Notes"), false, this::showNotes);
            case "bt": return deckBtn(R.drawable.ic_sms, com.r3.common.Loc.t("Message"), false, () -> Dial.sms(this, number));
        }
        return null;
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
                    String line = "\u2022 " + new SimpleDateFormat(com.r3.common.Loc.t("d MMM HH:mm"), com.r3.common.Loc.isAr() ? new java.util.Locale("ar", "EG") : java.util.Locale.US).format(new Date()) + "  " + t;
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
        dtmfT.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        controls.addView(dtmfT, new LinearLayout.LayoutParams(-1, dp(40)));
        String[][] rows = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"*", "0", "#"}};
        for (String[] r : rows) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER);
            // Digits read 1-2-3 left to right even in Arabic RTL.
            row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            for (String k : r) {
                TextView t = G.tv(this, k, 24, 0xFFFFFFFF);
                t.setGravity(Gravity.CENTER);
                t.setBackground(G.round(this, 34, T.mode(this) == 3 ? 0x14000000 : 0x22FFFFFF));
                CallDeck.tap(t, () -> {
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
        CallDeck.tap(hide, this::closeKeypad);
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
        keypadVisible = false;
        Proximity.update(this, false);
        controls.removeAllViews();
        wave.setActive(false);
        DisconnectCause dc = call.getDetails().getDisconnectCause();
        // Say what actually happened. When the cause is unknown we say so instead of guessing.
        String reason = DisconnectReasons.text(dc);
        retry = !incoming && DisconnectReasons.retryable(dc);
        statusT.setText(reason);
        // The platform's own description of the disconnect is untranslated system text ("Local" on an
        // ordinary hang-up), and our line above already says what happened in the app's language.
        // Nothing else is put under the name.
        subT.setText("");
        subT.setVisibility(View.GONE);
        DisconnectReasons.remember(this, number, System.currentTimeMillis(), dc);

        // A second or third call is still alive: it takes the screen over instead of closing it.
        Call next = null;
        for (Call c : GlassInCallService.live()) {
            if (c != call && c.getState() != Call.STATE_DISCONNECTED) { next = c; break; }
        }
        if (next != null) {
            final Call nn = next;
            h.postDelayed(() -> {
                if (isFinishing() || isDestroyed()) return;
                Call p = GlassInCallService.pickPrimary();
                ended = false; retry = false; keypadOpen = false; lastState = -99; countdown = 10;
                bind(p != null ? p : nn);
            }, 600);
            return;
        }
        if (retry) {
            countdown = 10;
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER);
            LinearLayout cancel = retryBtn(R.drawable.ic_close, com.r3.common.Loc.t("Cancel (10)"), G.circle(0xFF6B7380), this::finish);
            cancelLabel = (TextView) cancel.findViewWithTag("label");
            LinearLayout redial = retryBtn(R.drawable.ic_call, com.r3.common.Loc.t("Redial"), G.circle(T.accent(this)), () -> {
                // leave the screen only after the press has gone through, or the line chooser dies with it
                Dial.call(this, number, this::finish);
            });
            row.addView(cancel);
            row.addView(redial);
            LinearLayout auto = retryBtn(R.drawable.ic_alarm, com.r3.common.Loc.t("Auto redial"), G.circle(0xFF6B7380), () -> {
                // The line this call was on: every try continues on it, with no chooser in between.
                // Only a phone that has never placed a call has to ask.
                android.telecom.PhoneAccountHandle own = null;
                try { own = call.getDetails().getAccountHandle(); } catch (Exception ignored) {}
                if (own == null) own = Dial.lastLine(this);
                if (own != null) { AutoRedial.start(this, number, own); finish(); return; }
                Dial.chooseLine(this, h -> { AutoRedial.start(this, number, h); finish(); });
            });
            row.addView(auto);
            controls.addView(row, new LinearLayout.LayoutParams(-1, -2));
        } else {
            final String ended = number;
            final long seconds = connectedSeconds();
            final String who = Private.anonymous(this, ended) ? com.r3.common.Loc.t("Private Number") : G.name(this, ended);
            h.postDelayed(() -> {
                if (Notes.on(this)) NoteSheetActivity.open(this, ended, who, seconds);
                finish();
            }, 900);
        }
    }

    /** How long the call was actually up, for the line under the sheet's title. */
    private long connectedSeconds() {
        try {
            long t = call.getDetails().getConnectTimeMillis();
            if (t > 0) return Math.max(0, (System.currentTimeMillis() - t) / 1000);
        } catch (Exception ignored) {}
        return 0;
    }

    /** The keypad only matters while the call screen is on top; behind the bubble it must not hold the sensor off. */
    static boolean keypadShowing() { return keypadVisible && visible; }

    /** One card per live call: who it is, what state it is in, tap to bring it to the front, red button to end it. */
    private void buildStrip() {
        if (callStrip == null) return;
        List<Call> l = GlassInCallService.live();
        callStrip.removeAllViews();
        if (l.size() < 2) { callStrip.setVisibility(View.GONE); return; }
        callStrip.setVisibility(View.VISIBLE);
        for (Call c : l) callStrip.addView(callCard(c));
    }

    private View callCard(final Call c) {
        boolean front = c == call;
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(12), dp(7), dp(12), dp(7));
        card.setBackground(front ? T.accentBg(this, 18) : T.card(this, 18));
        TextView nm = G.tv(this, GlassInCallService.label(this, c), 13, 0xFFFFFFFF);
        nm.setTypeface(com.r3.common.Loc.bold());
        nm.setSingleLine(true);
        nm.setEllipsize(android.text.TextUtils.TruncateAt.END);
        nm.setMaxWidth(dp(130));
        nm.setGravity(Gravity.CENTER);
        card.addView(nm, new LinearLayout.LayoutParams(-2, -2));
        int st = c.getState();
        TextView state = G.tv(this, GlassInCallService.stateWord(c), 11,
                st == Call.STATE_HOLDING ? 0xFFFFB300 : st == Call.STATE_ACTIVE ? 0xFF30D158 : 0xCCFFFFFF);
        state.setGravity(Gravity.CENTER);
        state.setPadding(0, dp(2), 0, 0);
        card.addView(state, new LinearLayout.LayoutParams(-2, -2));
        View end = T.badge(this, R.drawable.ic_call_end, 34, 16, G.circle(0xFFFF3B30), 0xFFFFFFFF);
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(dp(34), dp(34));
        el.topMargin = dp(6);
        el.gravity = Gravity.CENTER_HORIZONTAL;
        end.setOnClickListener(v -> endCall(c));
        card.addView(end, el);
        CallDeck.tap(card, () -> switchTo(c));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = dp(8);
        card.setLayoutParams(lp);
        return card;
    }

    /** Tap a card: that call comes to the front and the one that was live goes on hold. */
    private void switchTo(final Call target) {
        if (target == null || target == call) return;
        switchedAt = System.currentTimeMillis();          // his own choice: the automatic follow below stays out of it
        if (target.getState() == Call.STATE_RINGING) {
            try { target.answer(VideoProfile.STATE_AUDIO_ONLY); } catch (Exception ignored) {}
            return;
        }
        final Call from = call;
        if (target.getState() == Call.STATE_HOLDING) {
            try {
                if (from != null && from.getState() == Call.STATE_ACTIVE) from.hold();
            } catch (Exception ignored) {}
            h.postDelayed(() -> { try { target.unhold(); } catch (Exception ignored) {} }, 300);
        }
        lastState = -99;
        bind(target);
        render();
    }

    private void endCall(Call c) {
        if (c == null) return;
        try { c.disconnect(); } catch (Exception ignored) {}
    }

    /** The call list changed under us: follow it, so no call is ever left without a screen. */
    private void onCallsChanged() {
        if (isFinishing() || isDestroyed()) return;
        List<Call> l = GlassInCallService.live();
        if (l.isEmpty()) return;                        // the last call ended: onDisconnected says goodbye
        if (call == null || call.getState() == Call.STATE_DISCONNECTED || !l.contains(call)) {
            Call next = GlassInCallService.pickPrimary();
            if (next != null && next != call) {
                ended = false; retry = false; keypadOpen = false; lastState = -99; countdown = 10;
                bind(next);
            }
        } else if (call.getState() == Call.STATE_HOLDING && System.currentTimeMillis() - switchedAt > 800) {
            // A call left on hold must never sit in front while another call is live: the live one takes the screen.
            Call front = GlassInCallService.pickPrimary();
            if (front != null && front != call && front.getState() == Call.STATE_ACTIVE) {
                ended = false; retry = false; keypadOpen = false; lastState = -99; countdown = 10;
                bind(front);
            }
        }
        buildStrip();
        render();
    }

    private LinearLayout retryBtn(int icon, String label, Drawable bgd, Runnable r) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        c.addView(T.badge(this, icon, Math.round(78 * ui), Math.round(34 * ui), bgd, 0xFFFFFFFF));
        TextView l = G.tv(this, label, Math.round(14 * ui), 0xFFFFFFFF);
        l.setGravity(Gravity.CENTER);
        l.setPadding(0, dp(6), 0, 0);
        l.setTag("label");
        c.addView(l, new LinearLayout.LayoutParams(-1, -2));
        CallDeck.tap(c, r);
        c.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        return c;
    }

    @Override
    protected void onDestroy() {
        h.removeCallbacksAndMessages(null);
        visible = false;
        keypadVisible = false;
        Proximity.update(this, false);
        if (GlassInCallService.uiRefresh != null) GlassInCallService.uiRefresh = null;
        GlassInCallService.onAudio = null;
        if (call != null) call.unregisterCallback(cb);
        super.onDestroy();
    }
}
