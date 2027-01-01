package com.r3.phone;

import com.r3.common.Loc;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.role.RoleManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.CallLog;
import android.provider.ContactsContract;
import android.telecom.TelecomManager;
import android.text.Editable;
import android.text.InputType;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.text.format.DateFormat;
import android.text.style.AbsoluteSizeSpan;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DialerActivity extends Activity {
    @Override protected void attachBaseContext(android.content.Context base) {
        // The crash record goes in before anything else, so even a failure in the language step is
        // caught and reported instead of closing the app with nothing to show for it.
        CrashLog.install(base);
        android.content.Context wrapped = base;
        try { wrapped = com.r3.common.Loc.wrap(base); } catch (Throwable t) { CrashLog.record(base, t); }
        super.attachBaseContext(wrapped);
    }


    static class Rec { String number, name, photo, digits, key, acc; long id = -1; int type, count = 1; long date; }

    /** A row that is a saved contact with no call behind it: shown by the search, not by the log. */
    static final int TYPE_CONTACT = -99;

    /** A day heading in the log: not a call, just the name of the day the calls under it happened. */
    static final int TYPE_DAY = -98;
    /** A call the person has booked for later: it sits at the top of the log until its minute comes. */
    static final int TYPE_SCHEDULED = -97;

    /** The clock a booked call wears: amber, so it is not the green of a call or the red of a miss. */
    static final int SCHEDULED_COLOR = 0xFFE0A32E;

    /** The keys of the people called on four days or more in the last two weeks. */
    private final java.util.Set<String> frequentKeys = new java.util.HashSet<>();

    /** One query for both tabs, so a search typed in the log keeps working in the contacts list. */
    private String searchQ = "";
    /** The filter waiting for the typing to pause, so a fast finger does one pass, not ten. */
    private Runnable searchRun;
    /** What the suggestion row is showing, so a keystroke that changes nothing does no work. */
    private String smartKey;
    private boolean mirroring;
    /**
     * What a recents row says under the name: the number (unless it is hidden and there is a name),
     * the kind of call, the line it used, why it failed, and how many calls it stands for.
     */
    static String rowSubtitle(String shown, String number, boolean hideNumbers, String kind,
                              String sim, String why, int count) {
        boolean named = shown != null && number != null && !shown.equals(number) && !shown.isEmpty();
        // On a narrow phone the number and the kind together do not fit beside the name: the kind
        // is what the row is for, so the number gives way instead of being chopped in half.
        boolean hideNumber = (hideNumbers || NARROW) && named;
        String head = (hideNumber || number == null || shown == null || shown.equals(number) || shown.isEmpty())
                ? kind : com.r3.common.Numbers.show(number) + "  \u2022  " + kind;
        StringBuilder b = new StringBuilder(head);
        if (sim != null && !sim.isEmpty()) b.append("  \u2022  ").append(sim);
        if (why != null && !why.isEmpty()) b.append("  \u2022  ").append(why);
        if (count > 1) b.append("  \u2022  ").append(count).append(com.r3.common.Loc.t(" calls"));
        return b.toString();
    }

    /** True on a phone too narrow to hold a number and the kind of call under a name. */
    static boolean NARROW;

    static class RowH { AvatarView av; TextView nm, sub, when, sim; ImageView star, rep; View wa; View call; View row; LinearLayout panel; SwipeRow sw; }

    private SharedPreferences sp;
    private String sig;
    private boolean blockedMode = false;
    private final Handler ui = new Handler(Looper.getMainLooper());
    /**
     * True until the keypad has been drawn once. Everything that is not needed to type the first
     * digit waits for that frame: the log, the address book, the tour and the announcements.
     */
    private boolean firstFrame = true;
    /** True while the log is being dragged or is still flinging: no picture of it is taken then. */
    private boolean listScrolling;
    /** The whole band the floating bar sits in: the thing that takes the touches the pill misses. */
    private View barDockRef;
    private final Runnable frostSoon = () -> { if (!listScrolling) frostSnapshot(); };
    private EditText display;
    private EditText recSearch;
    private TextView banner, contactsBanner, recEmpty, contEmpty, pasteTxt;
    /** Quiet grey rows where the people will be, shown only before the very first read has landed. */
    private View contSkeleton;
    /** False until a real read of the system log has finished: the copy on disk is what shows first. */
    private boolean logLoaded;
    /** The glass banner is a row, not a slab: the box holds the tint, the text and the action. */
    private View bannerBox;
    /** Sits between the list and the keypad sheet in glass: it swallows taps on the list behind the pad. */
    private View blurScrim;
    /** The frosted pad sheet and what shows through it. */
    private HorizontalScrollView smartScrollRef;
    /** The recents search box and filters: hidden while the pad sits over the list. */
    private LinearLayout recHeaderBox;
    private View sheetView;
    private GlassSheet frost;
    private int frostHeight = -1;
    /** The floating tab bar of the glass look, and the column of keys the sheet has to leave room for. */
    private View barRowRef;
    private int lastBottomInset;
    /** The bar's own surface carried down to the last pixel of the screen, under the navigation inset. */
    private View barFoot;
    private LinearLayout keypadCol;
    private boolean barPadApplied;
    /** The number, on its own pill above the pad: it only appears once there is something to show. */
    private View glassFieldPill;
    private LinearLayout pasteBar;
    private String pasteNum = "";
    /** Set when the call log could not be read, so an empty list is never shown as "no calls". */
    private String logProblem;
    private View addBtn;
    private LinearLayout smartRow;
    private FrameLayout body;
    private View pageKeys, pageRecents, pageContacts;
    /** True while the glass pad has been pushed away so the recents list above it can be browsed. */
    private boolean padAway;

    private final LinearLayout[] tabs = new LinearLayout[3];
    private ListView recentsList, contactsList;
    private EditText csearch;
    private final RecAdapter ra = new RecAdapter();
    private final ContAdapter ca = new ContAdapter();
    private ToneGenerator tone;
    private LinearLayout minutesBadge;
    private TextView minutesText, minutesToday;
    private int tab = 1, pendingSpeed = -1;
    /** The number whose ringtone the picker is open for, kept across the trip. */
    private String pendingTone;
    // recents filters
    private int typeFilter = 0, dateMode = 0;
    private long customDay = 0;
    private final TextView[] dateChips = new TextView[4];
    private TextView pickChip;
    /** Latest call per number, built once from the call log: the keypad matches against this instead of querying on every keypress. */
    private final java.util.LinkedHashMap<String, Rec> histByKey = new java.util.LinkedHashMap<>();
    /** The one recents row that is open. A tap opens it, a second tap closes it, another row closes it. */
    private Rec openRow;
    private List<Rec> histOrder = new ArrayList<>();

    private int dp(float v) { return G.dp(this, v); }

    /**
     * How much room the floating tab bar takes at the bottom of the glass page. The pad's sheet and
     * the lists give themselves this much padding, so the bar floats over the surface instead of
     * sitting on a strip of its own colour.
     */
    /** How tall one key row may be: a 5-inch phone has 640dp and the pad still has to fit whole. */
    private int keyCell() {
        NARROW = getResources().getConfiguration().screenWidthDp < 380;
        int h = getResources().getConfiguration().screenHeightDp;
        if (h >= 740) return 64;
        if (h >= 680) return 58;
        if (h >= 620) return 50;
        return 46;
    }

    private int barExtraPad() {
        // The bar floats over the list in every look: without its height as padding the last row
        // ends up under it on a short screen.
        View band = barDockRef != null ? barDockRef : barRowRef;
        if (band == null) return 0;
        int h = band.getHeight();
        return h > 0 ? h + dp(18) : 0;
    }

    /**
     * The face of the surface at the bottom of the screen. In the glass look that is the pad's own
     * sheet, which frosts to white at its foot, so the strip under it is the sheet carrying on and
     * not a second surface. It is solid: not one pixel of the picture may show in the inset.
     */
    private int barSurface() {
        if (T.mode(this) == 0) return 0xFFFDFDFD;
        if (T.mode(this) == 3) return 0xFFFFFFFF;
        int page = T.opaquePage(this);
        int r = (int) (((page >> 16) & 255) * 0.86f + 255 * 0.14f);
        int g = (int) (((page >> 8) & 255) * 0.86f + 255 * 0.14f);
        int b = (int) ((page & 255) * 0.86f + 255 * 0.14f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /**
     * Sizes the strip so it runs from the bottom of the screen up to the bottom edge of the bar,
     * covering the navigation inset whatever its height: the gesture bar and the three buttons
     * report different ones. The bar keeps its 12dp gap above the strip, so no band of picture is
     * left between the two.
     */
    private void placeBarFoot(int bottomInset) {
        if (barFoot == null) return;
        // Only the pad's own surface runs to the bottom of the screen. With the pad away there is
        // no surface there at all: the picture takes the screen whole and the tabs float on it.
        barFoot.setVisibility(T.mode(this) == 0 && tab == 0 && !padAway ? View.VISIBLE : View.GONE);
        lastBottomInset = bottomInset;
        int h = bottomInset + dp(1);
        if (barFoot.getLayoutParams().height != h) {
            barFoot.getLayoutParams().height = h;
            barFoot.requestLayout();
        }
    }

    /** The bar's height is only known after it lays out, so the padding is filled in then, once. */
    private void applyBarPad() {
        int extra = barExtraPad();
        if (extra <= 0) return;
        // Every page is given the room again whenever it is opened: a page built later than the bar
        // would otherwise keep the padding it got while the bar was still zero high, and its last
        // row would sit under the tabs.
        if (keypadCol != null) keypadCol.setPadding(0, dp(8), 0, dp(10) + extra);
        if (recentsList != null) recentsList.setPadding(dp(14), dp(2), dp(14), dp(10) + extra);
        if (contactsList != null) contactsList.setPadding(dp(14), dp(2), dp(14), dp(10) + extra);
        if (!barPadApplied) {
            barPadApplied = true;
            if (frost != null) ui.post(this::frostSnapshot);
        }
    }

    /** The tab bar is drawn last, always: a page opened later must never cover the way back to it. */
    private void barOnTop() {
        if (barRowRef != null) barRowRef.bringToFront();
    }

    /** Ink for this page: on a light look every word has to be dark, not white on a light wallpaper. */
    private int ink(int color) { return G.pageInk(this, color); }

    /** Acts on touch down, like the call screen: the finger already chose, the ripple is the answer. */
    /**
     * The way into the private list: a double tap or a long press on the word Phone, or on any of
     * the three tabs. The single tap keeps its own meaning and fires at once, so a tab still
     * switches on the first touch; the gesture only listens alongside it.
     */
    private void secretTouch(View v, Runnable onDown) {
        final long[] last = {0};
        final Runnable[] hold = new Runnable[1];
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN: {
                    view.setPressed(true);
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                    long now = android.os.SystemClock.uptimeMillis();
                    boolean second = now - last[0] < 420;
                    last[0] = now;
                    if (second) { last[0] = 0; openPrivate(); return true; }
                    if (onDown != null) onDown.run();
                    hold[0] = () -> { last[0] = 0; openPrivate(); };
                    view.postDelayed(hold[0], 650);
                    return true;
                }
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    view.setPressed(false);
                    if (hold[0] != null) view.removeCallbacks(hold[0]);
                    return true;
                default:
                    return true;
            }
        });
    }

    private void openPrivate() {
        try { startActivity(new android.content.Intent(this, PrivateActivity.class)); }
        catch (Throwable t) { CrashLog.record(this, t); }
    }

    /** Every touch is timestamped on the way in, so the counter can say how long the answer took. */
    @Override public boolean dispatchTouchEvent(android.view.MotionEvent ev) {
        if (ev.getActionMasked() == android.view.MotionEvent.ACTION_DOWN) Jank.touch(ev.getEventTime());
        return super.dispatchTouchEvent(ev);
    }

    private static void fireOnDown(View v, Runnable action) {
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    view.setPressed(true);
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP);
                    action.run();
                    return true;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    view.setPressed(false);
                    return true;
                default:
                    return true;
            }
        });
    }

    /**
     * The colour of a caller's name in the recents list. It is the theme's own ink, never a fixed
     * white: on the calm page a white name sat invisibly on the white row. Missed calls keep red,
     * darkened on the light page so it still reads there.
     */
    static int nameInk(android.content.Context c, boolean missed) {
        if (missed) return RowSkin.missedInk(c);
        return G.pageInk(c, 0xFFFFFFFF);
    }

    private boolean has(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }

    /** The message about a missing call-log permission is a way to go and grant it, not just text. */
    private void openAppPermissions() {
        try { startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); }
        catch (Exception ignored) {}
    }

    /** The bar offers the system's own dialog while it can still be shown, and the settings after that. */
    private String contactsBarText() {
        return canAskContacts()
                ? "Contacts are not allowed: names will not show. Tap to allow."
                : "Contacts are not allowed: names will not show. Tap to open Settings.";
    }

    /** True while Android will still put its permission dialog on screen for this permission. */
    private boolean canAskContacts() {
        if (has(Manifest.permission.READ_CONTACTS)) return false;
        if (!sp.getBoolean("askedContacts", false)) return true;
        return shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS);
    }

    /** One tap asks for the permission; settings is only the way back once Android stops asking. */
    private void askContacts() {
        if (has(Manifest.permission.READ_CONTACTS)) { hideContactsBar(); return; }
        if (canAskContacts()) {
            sp.edit().putBoolean("askedContacts", true).apply();
            requestPermissions(new String[]{Manifest.permission.READ_CONTACTS}, 7);
        } else openAppPermissions();
    }

    /** The bar describes a state that has just ended, so it goes at once, without a restart. */
    private void hideContactsBar() {
        if (contactsBanner == null) return;
        ViewGroup parent = contactsBanner.getParent() instanceof ViewGroup ? (ViewGroup) contactsBanner.getParent() : null;
        if (parent != null) parent.removeView(contactsBanner);
        contactsBanner = null;
    }

    private boolean isDefault() {
        try { return getPackageName().equals(getSystemService(TelecomManager.class).getDefaultDialerPackage()); }
        catch (Exception e) { return false; }
    }

    @Override
    protected void onCreate(Bundle b) {
        ui.post(() -> { try { IconPick.heal(this); } catch (Throwable ignored) {} });
        // A failure while building the first screen must show itself, not close the app: the
        // person sees what went wrong and the stack goes to a file we can ask for.
        try {
            ui.post(() -> {
                try { AutoRedial.sweep(this); } catch (Throwable ignored) {}   // a redial that already ended leaves nothing in the shade
            });
            buildUi(b);
        } catch (Throwable t) {
            showStartupError(t);
        }
    }

    /** The real first screen. Wrapped by {@link #onCreate} so a crash is visible, not fatal. */
    private void buildUi(Bundle b) {
        super.onCreate(b);
        G.style(this);
        sp = T.sp(this);
        ui.post(() -> Silence.restore(this));   // if a repeat call ever left Do Not Disturb off, opening the app puts it back
        // Pull the published document in the background: announcement, release, theme, supporters.
        final android.content.Context ctx = getApplicationContext();
        new Thread(() -> {
            com.r3.common.Stats.ping(this, BuildConfig.VERSION_NAME);   // anonymous install/open count; off = nothing sent
        com.r3.common.Config.refresh(ctx, com.r3.common.Stats.ENDPOINT + "?config=1", null);
            runOnUiThread(this::maybeShowAnnounce);
        }).start();
        sig = T.sig(this);

        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        // The page stops at the navigation inset, so the bar's own colour is carried on down to the
        // last pixel of the screen: nothing of the picture may show under the gesture bar or under
        // the three buttons. Its height follows the inset, which differs between the two.
        barFoot = new View(this);
        barFoot.setBackgroundColor(barSurface());
        FrameLayout.LayoutParams footLp = new FrameLayout.LayoutParams(-1, 0, Gravity.BOTTOM);
        root.addView(barFoot, footLp);

        G.insets(root, col, (top, bottom) -> placeBarFoot(bottom));

        // header
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(22), dp(12), dp(16), dp(4));
        TextView title = G.tv(this, com.r3.common.Loc.t("Phone"), 32, ink(0xFFFFFFFF));
        title.setTypeface(com.r3.common.Loc.bold());
        // A double tap on the word Phone is the way into the private list: nothing on the screen
        // says so, which is the point, and a single tap still does nothing.
        title.setTag("tour:title");
        secretTouch(title, null);
        head.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        // The minutes talked today, beside the support star: minutes only, never money.
        minutesBadge = new LinearLayout(this);
        minutesBadge.setOrientation(LinearLayout.VERTICAL);
        minutesBadge.setGravity(Gravity.CENTER);
        minutesBadge.setPadding(dp(12), dp(5), dp(12), dp(5));
        minutesBadge.setBackground(G.round(this, 16, T.mode(this) == 3 ? 0xFFE7EFE7 : 0x22FFFFFF));
        minutesBadge.setVisibility(View.GONE);
        minutesText = G.tv(this, "", 12, ink(0xFFFFFFFF));
        minutesText.setTypeface(com.r3.common.Loc.bold());
        minutesText.setGravity(Gravity.CENTER);
        minutesBadge.addView(minutesText);
        minutesToday = G.tv(this, "النهاردة", 9, ink(0xB3FFFFFF));
        minutesToday.setGravity(Gravity.CENTER);
        minutesBadge.addView(minutesToday);
        LinearLayout.LayoutParams mb = new LinearLayout.LayoutParams(-2, -2);
        mb.leftMargin = dp(10);
        head.addView(minutesBadge, mb);

        // The card, one tap from the main screen: the same 44dp box and the same glyph weight as
        // the star beside it, drawn flat - it is a way in, not a badge of its own.
        FrameLayout cardBtn = new FrameLayout(this);
        ImageView qrIcon = new ImageView(this);
        qrIcon.setImageResource(R.drawable.ic_qr);
        qrIcon.setColorFilter(ink(0xFFFFFFFF));
        cardBtn.addView(qrIcon, new FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER));
        LinearLayout.LayoutParams qlp = new LinearLayout.LayoutParams(dp(44), dp(44));
        qlp.leftMargin = dp(10);
        cardBtn.setLayoutParams(qlp);
        cardBtn.setOnClickListener(v -> startActivity(new Intent(this, MyCardActivity.class)));
        head.addView(cardBtn);
        // Supporters badge, as rendered and approved: a 28dp gold disc inside a 44dp touch box,
        // with the gear's 10dp gap. Gold is the About card's sparkle gold, deepened for the bar.
        FrameLayout sup = new FrameLayout(this);
        GradientDrawable goldBg = new GradientDrawable();
        goldBg.setShape(GradientDrawable.OVAL);
        goldBg.setColor(0xFFD9AE4A);
        goldBg.setStroke(dp(1), 0xFFB98C2E);
        View disc = new View(this);
        disc.setBackground(goldBg);
        sup.addView(disc, new FrameLayout.LayoutParams(dp(28), dp(28), Gravity.CENTER));
        ImageView star = new ImageView(this);
        star.setImageResource(R.drawable.ic_star);
        star.setColorFilter(ink(0xFFFFFFFF));
        sup.addView(star, new FrameLayout.LayoutParams(dp(16), dp(16), Gravity.CENTER));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(dp(44), dp(44));
        slp.leftMargin = dp(10);
        sup.setLayoutParams(slp);
        sup.setOnClickListener(v -> startActivity(new Intent(this, SupportersActivity.class)));
        head.addView(sup);
        View gear = T.badge(this, R.drawable.ic_gear, 44, 22, T.card(this, 22), ink(0xFFFFFFFF));
        gear.setTag("tour:gear");
        ((LinearLayout.LayoutParams) gear.getLayoutParams()).leftMargin = dp(10);
        gear.setOnClickListener(v -> startActivity(new Intent(this, PhoneSettingsActivity.class)));
        head.addView(gear);
        col.addView(head);

        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-1, -2);
        bl.setMargins(dp(16), dp(6), dp(16), dp(4));
        if (T.mode(this) == 0) {
            // Glass: a light sage tint with the action at the trailing edge, the way the reference
            // has it - not a solid slab with the whole sentence shouting across the middle.
            int sage = T.accent(this);
            int deep = deepen(sage, 0.62f);
            LinearLayout box = new LinearLayout(this);
            box.setTag("default:banner");
            box.setGravity(Gravity.CENTER_VERTICAL);
            box.setPadding(dp(12), dp(9), dp(12), dp(9));
            box.setBackground(G.round(this, 14, T.lighten(sage, 0.86f)));
            box.addView(T.icon(this, R.drawable.ic_info_outline, 19, deep));
            ((LinearLayout.LayoutParams) box.getChildAt(0).getLayoutParams()).rightMargin = dp(10);
            TextView btxt = G.tv(this, com.r3.common.Loc.t("Set 3R Phone as your default Phone app"), 13, deep);
            btxt.setTypeface(com.r3.common.Loc.regular());
            box.addView(btxt, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView act = G.tv(this, com.r3.common.Loc.t("Set"), 13, deep);
            act.setTypeface(com.r3.common.Loc.bold());
            act.setSingleLine(true);
            act.setPadding(dp(10), 0, dp(2), 0);
            box.addView(act);
            box.addView(T.icon(this, R.drawable.ic_chevron, 16, deep));
            box.setOnClickListener(v -> askDefault());
            bannerBox = box;
            col.addView(box, bl);
        } else {
            banner = G.tv(this, com.r3.common.Loc.t("Set 3R Phone as your default Phone app"), 13, T.onAccent(this));
            banner.setGravity(Gravity.CENTER);
            banner.setPadding(dp(14), dp(10), dp(14), dp(10));
            banner.setBackground(G.round(this, 18, T.accent(this)));
            banner.setOnClickListener(v -> askDefault());
            col.addView(banner, bl);
        }

        // Contacts off is a visible state, not a silent one: the names would quietly disappear.
        if (!has(Manifest.permission.READ_CONTACTS)) {
            contactsBanner = G.tv(this, com.r3.common.Loc.t(contactsBarText()), 13, 0xFF7A4E00);
            contactsBanner.setGravity(Gravity.CENTER);
            contactsBanner.setPadding(dp(14), dp(10), dp(14), dp(10));
            contactsBanner.setBackground(G.round(this, 18, 0xFFFFF3D6));
            contactsBanner.setTag("contacts:banner");
            contactsBanner.setOnClickListener(v -> askContacts());
            LinearLayout.LayoutParams cnl = new LinearLayout.LayoutParams(-1, -2);
            cnl.setMargins(dp(16), dp(2), dp(16), dp(4));
            col.addView(contactsBanner, cnl);
        }

        pasteBar = new LinearLayout(this);
        pasteBar.setGravity(Gravity.CENTER_VERTICAL);
        pasteBar.setPadding(dp(14), dp(10), dp(8), dp(10));
        pasteBar.setBackground(G.grad(this, 20, new int[]{0x66FFFFFF, 0x33FFFFFF}, T.accent(this)));
        pasteBar.addView(T.icon(this, R.drawable.ic_paste, 20, 0xFFFFFFFF));
        pasteTxt = G.tv(this, "", 15, ink(0xFFFFFFFF));
        pasteTxt.setTypeface(com.r3.common.Loc.bold());
        pasteTxt.setPadding(dp(10), 0, 0, 0);
        pasteBar.addView(pasteTxt, new LinearLayout.LayoutParams(0, -2, 1f));
        View pasteX = T.badge(this, R.drawable.ic_close, 32, 16, null, ink(0xCCFFFFFF));
        pasteX.setOnClickListener(v -> dismissPaste());
        pasteBar.addView(pasteX);
        pasteBar.setOnClickListener(v -> {
            display.setText(pasteNum);
            display.setSelection(display.length());
            showTab(0);
            dismissPaste();
        });
        pasteBar.setVisibility(View.GONE);
        LinearLayout.LayoutParams pbl = new LinearLayout.LayoutParams(-1, -2);
        pbl.setMargins(dp(16), dp(4), dp(16), dp(2));
        col.addView(pasteBar, pbl);

        body = new PadHost(this);
        body.setTag("tour:body");
        col.addView(body, new LinearLayout.LayoutParams(-1, 0, 1f));
        // Only the keypad is built at start: the recents and contacts pages are built the first time they are opened.
        pageKeys = buildKeypad();
        pageKeys.setTag("tour:keypad");
        body.addView(pageKeys);

        // bottom tab bar (icon above its label)
        LinearLayout bar = new LinearLayout(this);
        bar.setTag("tour:tabs");
        bar.setPadding(dp(6), dp(6), dp(6), dp(6));
        // Glass: a solid pill, like the suggestion cards - the page behind it is the pad's own surface
        // now, and a see-through bar let the list read straight through the tabs.
        bar.setBackground(T.mode(this) == 0 ? solidPill(28) : T.card(this, 28));
        int[] icons = {R.drawable.ic_dialpad, R.drawable.ic_history, R.drawable.ic_people};
        String[] names = {com.r3.common.Loc.t("Keypad"), com.r3.common.Loc.t("Recents"), com.r3.common.Loc.t("Contacts")};   // labels take T.accentDeep below
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            LinearLayout t = new LinearLayout(this);
            t.setOrientation(LinearLayout.VERTICAL);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, dp(8), 0, dp(7));
            t.addView(T.icon(this, icons[i], 22, 0xFFFFFFFF));   // recoloured by showTab
            TextView l = G.tv(this, names[i], 11, ink(0xFFFFFFFF));
            l.setGravity(Gravity.CENTER);
            l.setPadding(0, dp(2), 0, 0);
            t.addView(l, new LinearLayout.LayoutParams(-1, -2));
            secretTouch(t, () -> showTab(idx));
            tabs[i] = t;
            bar.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(-1, -2);
        bp.setMargins(dp(14), dp(6), dp(14), dp(12));
        if (T.mode(this) == 0) {
            // Glass: the frosted pill of tabs and, beside it, the round grid button of its own. It sits
            // ON the keypad's own surface - the sheet runs behind it to the bottom of the page - so the
            // page never shows two tones, one for the pad and another for the strip under it.
            LinearLayout barRow = new LinearLayout(this);
            barRow.setGravity(Gravity.CENTER_VERTICAL);
            barRow.addView(bar, new LinearLayout.LayoutParams(0, -2, 1f));
            View grid = T.badge(this, R.drawable.ic_grid, 56, 22, solidPill(28), ink(0xFFFFFFFF));
            grid.setTag("tour:grid");
            // The round button is the keypad's own switch: it puts the sheet away and brings it
            // back, and from another tab it goes to the keypad, which is where the pad lives.
            grid.setOnClickListener(v -> togglePad());
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(dp(56), dp(56));
            glp.leftMargin = dp(8);
            barRow.addView(grid, glp);
            // The bar is a band across the bottom of the page, not just the pill: every touch inside
            // that band belongs to it, including the clear space beside the pill and the round grid
            // button. Without this the row underneath took the tap, and a thumb that landed beside
            // the tabs started a call.
            FrameLayout dock = new FrameLayout(this);
            dock.setTag("bar:dock");
            dock.setClickable(true);                 // eats the taps that land on the gaps
            dock.setFocusable(false);
            dock.setPadding(dp(14), 0, dp(14), dp(12));
            dock.addView(barRow, new FrameLayout.LayoutParams(-1, -2));
            FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
            barRowRef = barRow;
            barDockRef = dock;
            body.addView(dock, flp);
            barRow.addOnLayoutChangeListener((v, l, tp, r, bt, ol, ot, orr, ob) -> applyBarPad());
        } else {
            col.addView(bar, bp);
        }
        setContentView(root);
        // Nothing grabs focus on start: otherwise the first search box takes it and opens a keyboard
        // the moment the app is opened, which then follows him to the dialpad tab.
        body.setFocusableInTouchMode(true);
        body.requestFocus();
        if (csearch != null) csearch.setText("");  // a fresh start always begins with an empty search

        applyIntent(getIntent());

        // One batch, decided once at first run. Nothing is ever asked in the middle of a call: the
        // Bluetooth route works from Telecom alone, so this permission is a convenience, not a need.
        List<String> req = new ArrayList<>();
        if (!has(Manifest.permission.READ_CONTACTS) || !has(Manifest.permission.CALL_PHONE) || !has(Manifest.permission.READ_CALL_LOG)) {
            req.add(Manifest.permission.CALL_PHONE);
            req.add(Manifest.permission.READ_CONTACTS);
            req.add(Manifest.permission.READ_CALL_LOG);
            req.add(Manifest.permission.WRITE_CALL_LOG);
            req.add(Manifest.permission.READ_PHONE_STATE);
            req.add(Manifest.permission.ANSWER_PHONE_CALLS);
            req.add(com.r3.common.Loc.t("android.permission.POST_NOTIFICATIONS"));
            req.add(android.Manifest.permission.RECEIVE_SMS);
        }
        if (android.os.Build.VERSION.SDK_INT >= 31 && !has(android.Manifest.permission.BLUETOOTH_CONNECT))
            req.add(android.Manifest.permission.BLUETOOTH_CONNECT);
        if (!req.isEmpty()) {
            sp.edit().putBoolean("askedContacts", true).apply();
            requestPermissions(req.toArray(new String[0]), 1);
        } else root.post(this::startLoads);

        // The pad is on screen first; the rest follows on the next turn of the main thread.
        root.post(() -> {
            if (sp.getBoolean("autoUpdate", true)
                    && !BuildConfig.STORE_BUILD
                    && Edition.autoCheckDue(this)) Edition.checkUpdate(this, false);
            firstFrame = false;
        });
    }

    /** Where to land: explicit request first, otherwise the tab chosen in settings (Recents by default). */
    private void applyIntent(Intent i) {
        // A verification code tapped in the shade lands here: copy it and say so.
        String code = i == null ? null : i.getStringExtra("copyCode");
        if (code != null && !code.isEmpty()) {
            try {
                ((android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE))
                        .setPrimaryClip(android.content.ClipData.newPlainText("code", code));
                Toast.makeText(this, com.r3.common.Loc.t("The code is copied"), Toast.LENGTH_SHORT).show();
            } catch (Exception ignored) {}
        }
        Uri d = i == null ? null : i.getData();
        if (d != null && "tel".equals(d.getScheme())) {
            display.setText(com.r3.common.Numbers.display(Uri.decode(d.getSchemeSpecificPart())));
            display.setSelection(display.length());
            showTab(0);
        } else if (i.hasExtra("tab")) {
            showTab(i.getIntExtra("tab", 1));
        } else {
            int[] map = {1, 0, 2};
            int start = Math.max(0, Math.min(2, sp.getInt("startTab", 0)));
            // The glass look starts from the pad: it is the new shape, and it begins with a number.
            // A tab he picked himself still wins, in every theme.
            if (T.mode(this) == 0 && !sp.getBoolean("startTabSet", false)) start = 1;
            showTab(map[start]);
        }
    }

    @Override public void onWindowFocusChanged(boolean f) {
        super.onWindowFocusChanged(f);
        if (f && !blockedMode) checkClipboard();
    }

    /** A copied phone number (even inside a longer text) becomes a one-tap paste, digits only, no spaces. */
    static String extractNumber(CharSequence cs) {
        if (cs == null) return null;
        StringBuilder sb = new StringBuilder();
        for (char ch : cs.toString().toCharArray()) {
            if (ch >= '\u0660' && ch <= '\u0669') sb.append((char) ('0' + (ch - '\u0660')));
            else if (ch >= '\u06F0' && ch <= '\u06F9') sb.append((char) ('0' + (ch - '\u06F0')));
            else sb.append(ch);
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(com.r3.common.Loc.t("\\+?\\d[\\d\\s().\\-]{5,}\\d")).matcher(sb);
        while (m.find()) {
            String g = m.group();
            StringBuilder d = new StringBuilder();
            if (g.startsWith("+")) d.append('+');
            for (char ch : g.toCharArray()) if (ch >= '0' && ch <= '9') d.append(ch);
            int digits = d.length() - (d.charAt(0) == '+' ? 1 : 0);
            if (digits >= 7 && digits <= 15) return d.toString();
        }
        return null;
    }

    private void checkClipboard() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (!cm.hasPrimaryClip() || cm.getPrimaryClip() == null || cm.getPrimaryClip().getItemCount() == 0) { pasteBar.setVisibility(View.GONE); return; }
            String n = extractNumber(cm.getPrimaryClip().getItemAt(0).coerceToText(this));
            if (n == null || n.equals(sp.getString("lastPaste", "")) || n.equals(number())) { pasteBar.setVisibility(View.GONE); return; }
            pasteNum = n;
            pasteTxt.setText(com.r3.common.Loc.t("Paste  ") + n);
            pasteBar.setVisibility(View.VISIBLE);
        } catch (Exception ignored) {}
    }

    private void dismissPaste() {
        sp.edit().putString("lastPaste", pasteNum).apply();
        pasteBar.setVisibility(View.GONE);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (!blockedMode) applyIntent(i);
    }

    /** The badge says the minutes of today; with nothing talked yet it stays out of the way. */
    private void updateMinutes() {
        if (minutesBadge == null) return;
        long seconds = Stats.todaySeconds(this);
        if (seconds <= 0) { minutesBadge.setVisibility(View.GONE); return; }
        // Latin digits on purpose: Arabic-Indic digits break in the Arabic face.
        boolean ar = com.r3.common.Loc.isAr();
        // Under a minute it says the seconds: the counter was hiding itself until a whole minute had
        // been talked, so on a morning of short calls the badge beside the star was simply not there.
        minutesText.setText(seconds < 60 ? seconds + (ar ? " ث" : "s") : (seconds / 60) + (ar ? " د" : "m"));
        minutesToday.setText(ar ? "النهاردة" : "Today");
        minutesBadge.setVisibility(View.VISIBLE);
    }

    @Override protected void onResume() {
        VipGlow.start(this);   // the gold shine on the VIP rows runs only while the screen is up
        AppLock.veil(this);                      // the fingerprint lock, when it is turned on
        SimLines.clear();                        // a SIM taken out or put in changes the answer
        try {
            resumeUi();
            if (firstFrame) {
                ui.post(() -> { updateMinutes(); KeepInTouch.check(this); });
            } else {
                updateMinutes();
                KeepInTouch.check(this);             // who has not been called for too long
            }
            if (getIntent() != null && getIntent().getBooleanExtra("dueCalls", false)) {
                getIntent().removeExtra("dueCalls");
                KeepInTouch.choose(this);
            }
        } catch (Throwable t) {
            CrashLog.record(this, t);
            showStartupError(t);
        }
    }

    /** The real resume work; wrapped so a failure shows itself instead of closing the app. */
    private void resumeUi() {
        super.onResume();
        if (blockedMode) return;
        if (!sig.equals(T.sig(this))) { recreate(); return; }
        showBanner(!isDefault());
        if (has(Manifest.permission.READ_CONTACTS)) hideContactsBar();
        if (tab == 0) ui.postDelayed(this::frostSnapshot, 320);
        // Anything that reads the log, the book or a file runs after the pad has been drawn once.
        Runnable after = () -> {
            Tour.startIfNew(this);
            Tour.attach(this, Tour.HOME);
            Jank.start(this);
            if (has(Manifest.permission.READ_CALL_LOG)) loadRecents();
            refreshPrivateRows();
            if (csearch != null) ca.filter(csearch.getText().toString());
        };
        if (firstFrame) body.post(after); else after.run();
    }

    /** The grey coin a private row wears instead of a photo or a letter. */
    private android.graphics.Bitmap privateCoin(int px) {
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(px, px, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas cv = new android.graphics.Canvas(b);
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        // Opaque on purpose: a translucent coin would let the avatar's own colour show through,
        // and a private row must not wear a colour of its own.
        p.setColor(0xFFE9EDF2);
        cv.drawCircle(px / 2f, px / 2f, px / 2f, p);
        android.graphics.drawable.Drawable d = getDrawable(R.drawable.ic_shield);
        if (d != null) {
            int ip = Math.round(px * 0.46f);
            d.setBounds((px - ip) / 2, (px - ip) / 2, (px + ip) / 2, (px + ip) / 2);
            d.setTint(0xFF6B7280);
            d.draw(cv);
        }
        return b;
    }

    /**
     * The private rows follow the lock: open, they show their real names; the moment the two
     * minutes are up they close again, without waiting for the next redraw of the whole log.
     */
    /** A list that is being scrolled must not be rebuilt under the finger: notifyDataSetChanged
     *  cancels the running fling, which is the dead stop the user feels. A refresh that arrives
     *  while the list moves waits for it to settle. */
    private boolean listBusy, pendingRecentsRefresh;
    private int listState = 0, lastFirst = -1;

    private void refreshRecents() {
        if (recentsList != null && listBusy) { pendingRecentsRefresh = true; return; }
        ra.notifyDataSetChanged();
    }

    private void refreshPrivateRows() {
        if (!Private.hasPin(this)) return;
        refreshRecents();
        long until = Private.openUntil(this);
        long wait = until - System.currentTimeMillis();
        if (wait <= 0) return;
        privateTick.removeCallbacks(relockRows);
        privateTick.postDelayed(relockRows, wait + 200);
    }

    private final android.os.Handler privateTick = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable relockRows = () -> {
        try {
            refreshRecents();
            // A list still open keeps its own timer; otherwise the rows are closed for good now.
            if (Private.openUntil(this) > System.currentTimeMillis()) refreshPrivateRows();
        } catch (Throwable ignored) {}
    };

    @Override public void onRequestPermissionsResult(int rc, String[] p, int[] r) {
        if (blockedMode) return;
        if (has(Manifest.permission.READ_CONTACTS)) hideContactsBar();
        startLoads();
        loadRecents();
    }

    @Override protected void onPause() { Tour.detach(this); VipGlow.stop(); super.onPause(); }

    @Override protected void onStop() { AppLock.left(); super.onStop(); }

    /** The tour walks the tabs in order, so it can open one before it points at it. */
    void tourTab(int i) { showTab(i); }

    @Override protected void onDestroy() {
        if (tone != null) tone.release();
        super.onDestroy();
    }

    private void startLoads() {
        if (has(Manifest.permission.READ_CONTACTS)) {
            ContactsCache.load(this, () -> {
                if (csearch != null) ca.filter(csearch.getText().toString());
                updateSmart();
                refreshRecents();
            });
        }
    }


    /** Header layout under comparison: 0 = as shipped, 1 = hides while the pad is up, 2 = one compact row. */
    static int HEAD = 2;
    /** Render-only: the old fixed-width filter strip, kept so the before state can be shown. */
    static boolean OLD_SEG = false;
    /** The one row of filters and dates in the compact header, scrolled to keep the choice in view. */
    private HorizontalScrollView chipsScroll;
    /** How far the finger has pulled the sheet down so far, in pixels of the sheet's own travel. */
    private float padPulled;
    private android.animation.ValueAnimator padAnim;

    /**
     * The glass pad is a sheet lying over the list. A drag on the page pulls it down with the finger
     * from the first pixel, quickly, and the rows behind it do not move at all while it goes: the
     * sheet is what slides away, so nothing the user is reading jumps. Once it is out of the page
     * the same gesture carries on as an ordinary scroll. It never comes back on a drag - only the
     * keypad tab brings it back.
     */
    private void pullPad(float dy) {
        if (pageKeys == null || T.mode(this) != 0) return;
        int travel = padTravel();
        if (travel <= 0) return;
        float span = Math.max(dp(140), travel / 3f);
        // The drag moves the sheet and nothing else: the list is not scrolled by it at all, however
        // far or in whichever direction the finger goes. Once the sheet is gone, the next drag is an
        // ordinary scroll of the list.
        if (dy > 0) padPulled = Math.min(span, padPulled + dy);
        placePad();
    }

    /** Puts the sheet where the finger has pulled it, and the header with it. */
    private void placePad() {
        if (pageKeys == null || T.mode(this) != 0) return;
        int travel = padTravel();
        if (travel <= 0) return;
        float span = Math.max(dp(140), travel / 3f);
        float p = padAway ? 1f : Math.min(1f, padPulled / span);
        if (p >= 1f) padAway = true;
        // Away means away: the whole page goes past the bottom of the screen, so not a corner of the
        // sheet and not one digit is left showing under the tabs.
        float ty = travel * p;
        if (padAway) ty = Math.max(ty, pageKeys.getHeight());
        pageKeys.setTranslationY(ty);
        placeBarFoot(lastBottomInset);
        // Option 1: the header only exists once the sheet is out of the way, so the rows get the
        // whole page while the pad is up.
        if (recHeaderBox != null && HEAD == 1 && !padAway) recHeaderBox.setVisibility(View.GONE);
    }

    /** How far the sheet has to go to be out of the page: the part of it that is on screen. */
    private int padTravel() {
        if (pageKeys == null) return 0;
        if (sheetView != null && body != null) return Math.max(1, body.getHeight() - topInBody(sheetView));
        return pageKeys.getHeight();
    }

    /**
     * The page body, which takes a vertical drag over the list while the sheet is still up: the
     * sheet is what moves, so the rows under the finger stay exactly where they are. A tap is never
     * taken, so the rows keep working as they always did.
     */
    private class PadHost extends FrameLayout {
        private float downY, downX, lastY;
        private boolean pulling;

        PadHost(android.content.Context c) { super(c); }

        @Override public boolean onInterceptTouchEvent(android.view.MotionEvent e) {
            if (T.mode(DialerActivity.this) != 0 || tab != 0 || padAway) return false;
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    downY = e.getY();
                    downX = e.getX();
                    if (padAnim != null) padAnim.cancel();
                    return false;
                case android.view.MotionEvent.ACTION_MOVE:
                    float dy = downY - e.getY();
                    // No touch slop: the very first movement of the finger starts the sheet, so the
                    // page never feels like it is waiting for the drag to be recognised. A tap never
                    // moves, so rows keep working exactly as before.
                    if (Math.abs(dy) > 0 && Math.abs(dy) > Math.abs(e.getX() - downX)) {
                        pulling = true;
                        lastY = e.getY();
                        return true;
                    }
                    return false;
            }
            return false;
        }

        @Override public boolean onTouchEvent(android.view.MotionEvent e) {
            if (!pulling) return false;
            switch (e.getActionMasked()) {
                case android.view.MotionEvent.ACTION_MOVE:
                    float dy = lastY - e.getY();
                    lastY = e.getY();
                    pullPad(dy);
                    break;
                case android.view.MotionEvent.ACTION_UP:
                case android.view.MotionEvent.ACTION_CANCEL:
                    pulling = false;
                    settlePad();
                    break;
            }
            return true;
        }
    }

    /**
     * A pull that has started always finishes: once the sheet is moving it leaves the page, it
     * never rests half way down over the rows or over the tab bar.
     */
    private void settlePad() {
        if (pageKeys == null || T.mode(this) != 0 || padAway) return;
        int travel = padTravel();
        if (travel <= 0 || padPulled <= 0f) return;
        float span = Math.max(dp(140), travel / 3f);
        final float from = padPulled;
        padAnim = android.animation.ValueAnimator.ofFloat(from, span);
        padAnim.setDuration(150);
        padAnim.addUpdateListener(an -> { padPulled = (Float) an.getAnimatedValue(); placePad(); });
        // Option 1: the header comes back only once the pull is over and the finger is off the
        // glass, so nothing moves under the finger.
        padAnim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator an) {
                if (HEAD == 1 && padAway && recHeaderBox != null) recHeaderBox.setVisibility(View.VISIBLE);
            }
        });
        padAnim.start();
    }

    /** The round button beside the tabs: the keypad sheet in and out of the page. */
    private void togglePad() {
        if (pageKeys == null || T.mode(this) != 0) { openExtras(); return; }
        if (tab != 0) { showTab(0); return; }      // the pad lives on the keypad: go there first
        if (padAway) bringPadBack(); else sendPadAway();
    }

    /** Slides the sheet away, the way a pull does, and leaves it away. */
    private void sendPadAway() {
        int travel = padTravel();
        if (travel <= 0) return;
        float span = Math.max(dp(140), travel / 3f);
        if (padAnim != null) padAnim.cancel();
        padAnim = android.animation.ValueAnimator.ofFloat(padPulled, span);
        padAnim.setDuration(180);
        padAnim.addUpdateListener(an -> { padPulled = (Float) an.getAnimatedValue(); placePad(); });
        padAnim.start();
    }

    /** Brings the sheet back up into the page. */
    private void bringPadBack() {
        int travel = padTravel();
        if (travel <= 0) return;
        float span = Math.max(dp(140), travel / 3f);
        if (padAnim != null) padAnim.cancel();
        padAway = false;                            // the sheet follows the finger up again
        padAnim = android.animation.ValueAnimator.ofFloat(padPulled > 0 ? padPulled : span, 0f);
        padAnim.setDuration(180);
        padAnim.addUpdateListener(an -> { padPulled = (Float) an.getAnimatedValue(); placePad(); });
        padAnim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator an) {
                padPulled = 0f;
                padAway = false;
                if (pageKeys != null) pageKeys.setTranslationY(0);
                placePad();
            }
        });
        padAnim.start();
    }

    /** The list above the pad: normal scrolling once the sheet is out of the way. */
    private void watchRecentsScroll() {
        if (recentsList == null) return;
        // While the list is moving, the gold shine stops: it redraws every VIP row on every frame,
        // and that is exactly the work a drag cannot afford. It comes back when the list settles.
        recentsList.setOnScrollListener(new android.widget.AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(android.widget.AbsListView v, int state) {
                boolean idle = state == android.widget.AbsListView.OnScrollListener.SCROLL_STATE_IDLE;
                listScrolling = !idle;
                if (idle) {
                    VipGlow.start(DialerActivity.this);
                    if (T.mode(DialerActivity.this) == 0 && tab == 0) {
                        ui.removeCallbacks(frostSoon);
                        ui.postDelayed(frostSoon, 120);      // the one picture, once the list has stopped
                    }
                } else {
                    VipGlow.stop();
                    ui.removeCallbacks(frostSoon);
                }
            }
            @Override public void onScroll(android.widget.AbsListView v, int first, int visible, int total) {}
        });
        if (T.mode(this) != 0) return;
        // The sheet's height is only known after it lays out, so the pad is placed once more then.
        recentsList.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, orr, ob) -> {
            if (T.mode(DialerActivity.this) != 0) return;
            placePad();
        });
    }

    private void showTab(int i) {
        tab = Math.max(0, Math.min(2, i));
        // The log is in front of him now: the shade entry and the badge have done their job.
        if (tab == 1) MissedCalls.clear(this);
        final boolean glassPage = T.mode(this) == 0;
        // Glass: the pad is a sheet over the recents list, so the list has to be there behind it -
        // otherwise the frosted sheet has nothing to sit on and reads as a plain white page.
        if ((tab == 1 || (glassPage && tab == 0)) && pageRecents == null) {
            // The pad is what he types on: its frame comes first, the list behind it one frame later.
            if (firstFrame) body.post(this::buildRecentsPage); else buildRecentsPage();
        }
        if (tab == 2 && pageContacts == null) {
            pageContacts = buildContacts();
            // Under the bar, never over it: a page added last is drawn last, and the tabs have to
            // stay reachable from every page.
            body.addView(pageContacts, T.mode(this) == 0 ? 0 : body.getChildCount());
            ca.filter(csearch == null ? "" : csearch.getText().toString());
        }
        barOnTop();
        applyBarPad();
        pageKeys.setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        boolean behindSheet = glassPage && tab == 0;
        if (pageRecents != null) pageRecents.setVisibility(tab == 1 || behindSheet ? View.VISIBLE : View.GONE);
        if (recHeaderBox != null) recHeaderBox.setVisibility(HEAD == 1 && behindSheet ? View.GONE : View.VISIBLE);
        if (blurScrim != null) blurScrim.setVisibility(behindSheet ? View.VISIBLE : View.GONE);
        if (behindSheet) {
            ui.postDelayed(this::frostSnapshot, 180);
            // Coming back to the pad puts the sheet where it belongs, whatever the list did before:
            // the sheet is up, so the list it lies over starts at its own top.
            padPulled = 0;
            padAway = false;
            if (recentsList != null) recentsList.setSelectionFromTop(0, 0);
            if (pageKeys != null) pageKeys.setTranslationY(0);
        }
        if (pageContacts != null) pageContacts.setVisibility(tab == 2 ? View.VISIBLE : View.GONE);
        for (int k = 0; k < 3; k++) {
            boolean glassBar = G.inkPage(this);   // calm is a light page too
            tabs[k].setBackground(k == tab ? (glassBar ? G.round(this, dp(22), 0xFFEFF1F4) : T.accentBg(this, 20)) : null);
            // The chosen tab sits on the accent pill, so it keeps white ink in every look; the others
            // follow the page (dark on a light one). Glass puts the chosen tab on white with sage ink.
            int onPill = glassBar ? (k == tab ? T.accentDeep(this) : 0xFF5B6472)
                    : (k == tab ? T.onAccent(this) : ink(0xFFFFFFFF));
            View ic = tabs[k].getChildAt(0);
            if (ic instanceof ImageView) ((ImageView) ic).setColorFilter(onPill);
            View lbl = tabs[k].getChildAt(1);
            if (lbl instanceof TextView) ((TextView) lbl).setTextColor(onPill);
        }
        // The keypad has no search box, so the search keyboard must not stay open under the digits.
        if (tab == 0) hideSearchKeyboard();   // the keypad has no field that may take focus, so nothing can open a keyboard
    }

    /**
     * Only what sits behind the pad is frosted: the sheet takes a snapshot of the page, shrunk so
     * that drawing it back up is a blur, and shows that through its translucent face. The list
     * above the pad is never touched, so the people there stay sharp and readable.
     */
    private void frostSnapshot() {
        if (frost == null || pageRecents == null || sheetView == null) return;
        int w = pageRecents.getWidth(), h = pageRecents.getHeight();
        if (w <= 0 || h <= 0 || sheetView.getHeight() <= 0) return;
        final int offY = Math.max(0, topInBody(sheetView) - topInBody(pageRecents));
        final int sh = Math.min(sheetView.getHeight(), Math.max(1, h - offY));
        try {
            android.graphics.Bitmap region = android.graphics.Bitmap.createBitmap(w, sh, android.graphics.Bitmap.Config.ARGB_8888);
            // The hairlines between rows are not something to show through the glass: with them in,
            // a pale line cut straight across the sheet under the keys.
            java.util.List<View> rules = new java.util.ArrayList<>();
            collectTagged(pageRecents, "row:rule", rules);
            for (View v : rules) v.setVisibility(View.INVISIBLE);
            android.graphics.Canvas fc = new android.graphics.Canvas(region);
            int paper = 0xFFFFFFFF;
            android.graphics.drawable.Drawable bgd = body.getBackground();
            if (bgd instanceof android.graphics.drawable.ColorDrawable) {
                paper = ((android.graphics.drawable.ColorDrawable) bgd).getColor();
            }
            fc.drawColor(paper);
            fc.translate(0, -offY);
            pageRecents.draw(fc);
            for (View v : rules) v.setVisibility(View.VISIBLE);
            // A real blur on the pixels themselves, at their own size: nothing is scaled up, so the
            // haze is smooth instead of a grid of enlarged squares.
            android.graphics.Bitmap soft = Blur.blur(region, Math.max(2, dp(10)), 3);
            if (soft != region) region.recycle();
            frost.setSnapshot(soft, 1f, 0);
        } catch (Throwable ignored) { }
    }

    private static void collectTagged(View v, String tag, java.util.List<View> out) {
        if (tag.equals(v.getTag())) out.add(v);
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collectTagged(g.getChildAt(i), tag, out);
        }
    }

    /** Where a view sits inside the page body, walked by hand: the sheet is nested deeper than the list. */
    private int topInBody(View v) {
        int t = 0;
        while (v != null && v != body) { t += v.getTop(); v = (View) v.getParent(); }
        return t;
    }

    /** A nearly solid white card, for the things that sit on top of the pad and must read cleanly. */
    private GradientDrawable solidPill(float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(T.mode(this) == 0 ? 0xFFFFFFFF : 0xF2FFFFFF);   // glass cards are solid: no ghost of the list behind them
        g.setCornerRadius(dp(r));
        g.setStroke(Math.max(1, dp(1)), T.mode(this) == 0 ? 0xFFE7EAEF : 0x33FFFFFF);
        return g;
    }

    /** The pad sheet: white and a little translucent, only its top corners rounded. */
    private GradientDrawable sheetBg() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(0xEEFFFFFF);
        float r = dp(28);
        g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        g.setStroke(Math.max(1, dp(1)), 0xFFE7EAEF);
        return g;
    }

    /** A deeper shade of a colour, for text that has to read on a light tint of that same colour. */
    private static int deepen(int col, float f) {
        int r = (int) (((col >> 16) & 255) * f), g = (int) (((col >> 8) & 255) * f), b = (int) ((col & 255) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    /** The default-app banner is a slab in the dark looks and a row in glass, so both are told together. */
    private void showBanner(boolean show) {
        int v = show ? View.VISIBLE : View.GONE;
        if (banner != null) banner.setVisibility(v);
        if (bannerBox != null) bannerBox.setVisibility(v);
    }

    /** Drops the search field's focus and closes its keyboard, so it cannot follow him to the keypad. */
    private void hideSearchKeyboard() {
        try {
            android.view.inputmethod.InputMethodManager imm =
                    (android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            View focus = getCurrentFocus();
            android.os.IBinder token = focus != null ? focus.getWindowToken()
                    : recSearch != null ? recSearch.getWindowToken()
                    : csearch != null ? csearch.getWindowToken() : null;
            if (focus != null) focus.clearFocus();
            if (recSearch != null) recSearch.clearFocus();
            if (csearch != null) csearch.clearFocus();
            if (imm != null && token != null) imm.hideSoftInputFromWindow(token, 0);
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                android.view.WindowInsetsController wic = getWindow().getDecorView().getWindowInsetsController();
                if (wic != null) wic.hide(android.view.WindowInsets.Type.ime());
            }
        } catch (Exception ignored) {}
    }

    // ---------------- profile / menus ----------------
    private void openProfile(String number, String name, long id, String photo) {
        startActivity(new Intent(this, ProfileActivity.class).putExtra("number", number)
                .putExtra("name", name == null ? "" : name).putExtra("id", id).putExtra("photo", photo));
    }

    private void tap(String number, String name, long id, String photo) {
        if (sp.getInt("tapAction", 0) == 1) Dial.call(this, number); else openProfile(number, name, id, photo);
    }

    private void numberMenu(String number, String name, long id, String photo, boolean fromRecents) {
        List<String> items = new ArrayList<>();
        items.add(com.r3.common.Loc.t("Call")); items.add(com.r3.common.Loc.t("Message")); items.add(com.r3.common.Loc.t("Open profile")); items.add(com.r3.common.Loc.t("Copy number"));
        items.add(id > 0 ? com.r3.common.Loc.t("Edit contact") : com.r3.common.Loc.t("Save as new contact"));
        boolean blocked = Blocked.is(this, number);
        items.add(blocked ? com.r3.common.Loc.t("Unblock this number") : com.r3.common.Loc.t("Block this number"));
        items.add(com.r3.common.Loc.t("Ringtone for this person"));
        items.add(com.r3.common.Loc.t("Number card"));
        items.add(Private.is(this, number) ? com.r3.common.Loc.t("Show in the lists again") : com.r3.common.Loc.t("Keep out of the lists"));
        items.add(com.r3.common.Loc.t("Schedule a call"));
        if (fromRecents) items.add(com.r3.common.Loc.t("Delete from history"));
        new AlertDialog.Builder(this).setTitle(name == null || name.isEmpty() ? number : name)
                .setItems(items.toArray(new String[0]), (d, w) -> {
                    if (w == 0) Dial.call(this, number);
                    else if (w == 1) Dial.sms(this, number);
                    else if (w == 2) openProfile(number, name, id, photo);
                    else if (w == 3) {
                        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("number", com.r3.common.Numbers.copy(number)));
                        Toast.makeText(this, com.r3.common.Loc.t("Copied"), Toast.LENGTH_SHORT).show();
                    } else if (w == 4) {
                        if (id > 0) startActivity(new Intent(this, ContactEditActivity.class).putExtra("id", id).putExtra("number", number).putExtra("name", name));
                        else startActivity(new Intent(this, SaveContactActivity.class).putExtra("number", number));
                    } else if (w == 5) {
                        if (blocked) Blocked.unblock(this, number);
                        else {
                            Blocked.block(this, number);
                            Blocked.offerPrefix(this, number);
                        }
                        Toast.makeText(this, blocked ? com.r3.common.Loc.t("Unblocked") : com.r3.common.Loc.t("Blocked"), Toast.LENGTH_SHORT).show();
                    } else if (w == 6) {
                        pendingTone = number;
                        Tones.pick(this, number);
                    } else if (w == 7) {
                        NumberCard.show(this, number, name);
                    } else if (w == 9) {
                        scheduleCall(number, name);
                    } else if (w == 8) {
                        if (Private.is(this, number)) {
                            Private.remove(this, number);
                            Toast.makeText(this, com.r3.common.Loc.t("Back in the lists"), Toast.LENGTH_SHORT).show();
                        } else {
                            Private.add(this, number);
                            Toast.makeText(this, com.r3.common.Loc.t("Kept out of the lists"), Toast.LENGTH_SHORT).show();
                        }
                        loadRecents();
                    } else {
                        try { getContentResolver().delete(CallLog.Calls.CONTENT_URI, CallLog.Calls.NUMBER + "=?", new String[]{number}); }
                        catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("Allow call-log access first"), Toast.LENGTH_SHORT).show(); }
                        loadRecents();
                    }
                }).show();
    }

    /** When should the app call this person: soon, or at a time he picks. */
    private void scheduleCall(final String number, final String name) {
        final long booked = Scheduled.when(this, number);
        String[] items = booked > 0
                ? new String[]{com.r3.common.Loc.t("In 5 minutes"), com.r3.common.Loc.t("In 15 minutes"),
                        com.r3.common.Loc.t("In 30 minutes"), com.r3.common.Loc.t("In an hour"),
                        com.r3.common.Loc.t("Pick a time"), com.r3.common.Loc.t("Cancel the scheduled call")}
                : new String[]{com.r3.common.Loc.t("In 5 minutes"), com.r3.common.Loc.t("In 15 minutes"),
                        com.r3.common.Loc.t("In 30 minutes"), com.r3.common.Loc.t("In an hour"),
                        com.r3.common.Loc.t("Pick a time")};
        new android.app.AlertDialog.Builder(this)
                .setTitle(com.r3.common.Loc.t("Schedule a call"))
                .setItems(items, (d, w) -> {
                    long at;
                    switch (w) {
                        case 0: at = System.currentTimeMillis() + 5 * 60_000L; break;
                        case 1: at = System.currentTimeMillis() + 15 * 60_000L; break;
                        case 2: at = System.currentTimeMillis() + 30 * 60_000L; break;
                        case 3: at = System.currentTimeMillis() + 60 * 60_000L; break;
                        case 4: pickTime(number, name); return;
                        default:
                            Scheduled.cancel(this, number);
                            Toast.makeText(this, com.r3.common.Loc.t("The scheduled call is off"), Toast.LENGTH_SHORT).show();
                            return;
                    }
                    Scheduled.book(this, number, name, at);
                    Toast.makeText(this, com.r3.common.Loc.t("A call is booked for") + " " + Scheduled.describe(at),
                            Toast.LENGTH_LONG).show();
                })
                .show();
    }

    /**
     * A scheduled call asks for the day and then the time. It used to ask for the time alone, and a
     * time that had already gone by was quietly booked for tomorrow: the day is now his to choose,
     * and it stays in front of him while he picks the hour.
     */
    private void pickTime(final String number, final String name) {
        final java.util.Calendar now = java.util.Calendar.getInstance();
        android.content.Context themed = pickerContext();
        android.app.DatePickerDialog day = new android.app.DatePickerDialog(themed, (v, y, m, d) -> {
            java.util.Calendar chosen = java.util.Calendar.getInstance();
            chosen.set(y, m, d, 0, 0, 0);
            chosen.set(java.util.Calendar.MILLISECOND, 0);
            pickHour(number, name, chosen);
        }, now.get(java.util.Calendar.YEAR), now.get(java.util.Calendar.MONTH),
                now.get(java.util.Calendar.DAY_OF_MONTH));
        day.setTitle(com.r3.common.Loc.t("Which day?"));
        day.show();
    }

    private void pickHour(final String number, final String name, final java.util.Calendar day) {
        java.util.Calendar now = java.util.Calendar.getInstance();
        boolean today = sameDay(day, now);
        android.app.TimePickerDialog t = new android.app.TimePickerDialog(pickerContext(), (v, hour, minute) -> {
            java.util.Calendar at = (java.util.Calendar) day.clone();
            at.set(java.util.Calendar.HOUR_OF_DAY, hour);
            at.set(java.util.Calendar.MINUTE, minute);
            at.set(java.util.Calendar.SECOND, 0);
            if (at.getTimeInMillis() <= System.currentTimeMillis()) {
                Toast.makeText(this, com.r3.common.Loc.t("That time has already passed today"), Toast.LENGTH_LONG).show();
                return;
            }
            Scheduled.book(this, number, name, at.getTimeInMillis());
            Toast.makeText(this, com.r3.common.Loc.t("A call is booked for") + " " + Scheduled.describe(at.getTimeInMillis()),
                    Toast.LENGTH_LONG).show();
        }, now.get(java.util.Calendar.HOUR_OF_DAY), now.get(java.util.Calendar.MINUTE), false);
        // The day he chose stays on the picker while he sets the hour, so nothing is booked blind.
        t.setTitle(Scheduled.describeDay(day.getTimeInMillis()));
        t.show();
    }

    /** The picker wears the app's own colours, not the system's teal, in the look that is on. */
    private android.content.Context pickerContext() {
        boolean light = Vip.lightSurface(this);
        return new android.view.ContextThemeWrapper(this, light ? R.style.R3PickerLight : R.style.R3Picker);
    }

    private static boolean sameDay(java.util.Calendar a, java.util.Calendar b) {
        return a.get(java.util.Calendar.YEAR) == b.get(java.util.Calendar.YEAR)
                && a.get(java.util.Calendar.DAY_OF_YEAR) == b.get(java.util.Calendar.DAY_OF_YEAR);
    }

    // ---------------- keypad (with a movable cursor) ----------------
    private String number() { return display.getText().toString(); }

    private void typeKey(String k) {
        int a = Math.max(0, display.getSelectionStart()), b = Math.max(0, display.getSelectionEnd());
        int s = Math.min(a, b), e = Math.max(a, b);
        display.getText().replace(s, e, k);
        display.setSelection(Math.min(display.length(), s + k.length()));
    }

    private void backspace() {
        int a = Math.max(0, display.getSelectionStart()), b = Math.max(0, display.getSelectionEnd());
        int s = Math.min(a, b), e = Math.max(a, b);
        if (s != e) { display.getText().delete(s, e); display.setSelection(s); }
        else if (s > 0) { display.getText().delete(s - 1, s); display.setSelection(s - 1); }
    }

    private View buildKeypad() {
        LinearLayout k = new LinearLayout(this);
        k.setOrientation(LinearLayout.VERTICAL);
        k.setGravity(Gravity.CENTER);
        final boolean glass = T.mode(this) == 0;
        if (glass) {
            // The pad sits on one frosted sheet, the way the reference shows it: no key circles,
            // just the numbers on the sheet with a hairline round the edge, starting at the top of
            // the sheet instead of floating in the middle of it. The sheet itself is built at the
            // end of this method, so the column here carries no background of its own.
            // No side padding here: each row carries its own, so the three columns can spread to the
            // edges of the sheet the way the reference shows them.
            keypadCol = k;
            k.setPadding(0, dp(8), 0, dp(10) + barExtraPad());
            k.setGravity(Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        }

        DialField df = new DialField(this);        // never focusable, no input connection: no system keyboard can open
        display = df;
        display.setTypeface(com.r3.common.Loc.regular());
        display.setBackground(null);
        display.setTextColor(G.pageInk(this, 0xFFFFFFFF));
        // A number is written left to right even on an Arabic page: the plus belongs in front.
        display.setTextDirection(View.TEXT_DIRECTION_LTR);
        display.setTextSize(34);
        display.setGravity(Gravity.CENTER);
        display.setSingleLine(true);
        display.setInputType(InputType.TYPE_CLASS_PHONE);
        display.setShowSoftInputOnFocus(false);              // no system keyboard: tap to place the cursor, use our keys
        display.setCursorVisible(false);                     // the field draws its own caret instead
        display.setHighlightColor(T.selectionColor(this));   // a wash that shows on the white pill too
        display.setPadding(dp(20), 0, dp(20), 0);
        df.setCaret(T.lighten(T.accent(this), 0.35f), dp(3));
        final View[] clearRef = new View[1];
        display.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
            public void onTextChanged(CharSequence s, int a, int b2, int c) {}
            public void afterTextChanged(Editable e) {
                display.setTextSize(e.length() > 17 ? 24 : e.length() > 12 ? 28 : 34);
                // Glass keeps the third button in the row whether or not there is a number yet, so the
                // row never has a gap in it.
                if (addBtn != null) addBtn.setVisibility(e.length() > 0 || T.mode(DialerActivity.this) == 0 ? View.VISIBLE : View.INVISIBLE);
                if (glassFieldPill != null) glassFieldPill.setVisibility(e.length() > 0 ? View.VISIBLE : View.GONE);
                if (clearRef[0] != null) clearRef[0].setVisibility(e.length() > 0 ? View.VISIBLE : View.GONE);
                updateSmart();
            }
        });
        FrameLayout fieldBox = new FrameLayout(this);
        fieldBox.addView(display, new FrameLayout.LayoutParams(-1, dp(glass ? 52 : 60)));
        // One tap wipes the whole number, instead of deleting it digit by digit.
        View clearX = T.badge(this, R.drawable.ic_close, 34, 16, G.round(this, 17, 0x33FFFFFF), ink(0xFFFFFFFF));
        FrameLayout.LayoutParams xl = new FrameLayout.LayoutParams(dp(34), dp(34), Gravity.CENTER_VERTICAL | Gravity.END);
        xl.rightMargin = dp(12);
        fireOnDown(clearX, () -> { display.setText(""); display.setSelection(0); });
        clearX.setVisibility(View.GONE);
        clearRef[0] = clearX;
        fieldBox.addView(clearX, xl);
        if (!glass) k.addView(fieldBox, new LinearLayout.LayoutParams(-1, dp(60)));
        smartRow = new LinearLayout(this);
        smartRow.setGravity(Gravity.CENTER);
        HorizontalScrollView smartScroll = new HorizontalScrollView(this);
        smartScroll.setHorizontalScrollBarEnabled(false);
        smartScroll.setVisibility(glass ? View.GONE : View.VISIBLE);
        smartScroll.addView(smartRow);
        smartScrollRef = smartScroll;
        if (!glass) k.addView(smartScroll, new LinearLayout.LayoutParams(-1, dp(54)));

        String[][] rows = {{"1", "2", "3"}, {"4", "5", "6"}, {"7", "8", "9"}, {"*", "0", "#"}};
        String[][] subs = {{"", com.r3.common.Loc.t("ABC"), com.r3.common.Loc.t("DEF")}, {com.r3.common.Loc.t("GHI"), com.r3.common.Loc.t("JKL"), com.r3.common.Loc.t("MNO")}, {com.r3.common.Loc.t("PQRS"), com.r3.common.Loc.t("TUV"), com.r3.common.Loc.t("WXYZ")}, {"", "+", ""}};
        // Glass spreads the three columns across the full sheet width, the way the reference lays them
        // out: each key owns a third of the row, so the columns sit far apart instead of huddling in
        // the middle. Side padding is what keeps the outer columns off the sheet edge.
        final int rowSide = glass ? dp(15) : 0;
        for (int r = 0; r < 4; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER);
            // 1-2-3 left to right, the way every phone keypad reads, even in an Arabic screen.
            row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            if (glass) row.setPadding(rowSide, 0, rowSide, 0);
            for (int c = 0; c < 3; c++) {
                final String key = rows[r][c];
                SpannableStringBuilder sb = new SpannableStringBuilder(key);
                sb.setSpan(new AbsoluteSizeSpan(glass ? 34 : 28, true), 0, key.length(), 0);
                if (!subs[r][c].isEmpty()) {
                    int st = sb.length();
                    sb.append(com.r3.common.Loc.t("\n")).append(subs[r][c]);
                    sb.setSpan(new AbsoluteSizeSpan(glass ? 10 : 9, true), st, sb.length(), 0);
                    sb.setSpan(new ForegroundColorSpan(ink(0xCCFFFFFF)), st, sb.length(), 0);
                }
                TextView t = G.tv(this, "", 12, ink(0xFFFFFFFF));
                t.setText(sb);
                t.setGravity(Gravity.CENTER);
                t.setBackground(glass ? null : T.card(this, 40));
                if (glass) t.setLineSpacing(dp(4), 1f);   // air between the digit and its letters
                t.setOnClickListener(v -> { v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); beep(key.charAt(0)); typeKey(key); });
                if (key.equals("0")) t.setOnLongClickListener(v -> { typeKey("+"); return true; });
                else if (key.charAt(0) >= '1' && key.charAt(0) <= '9') t.setOnLongClickListener(v -> speedDial(key.charAt(0) - '0'));
                if (glass) {
                    LinearLayout.LayoutParams cell = new LinearLayout.LayoutParams(0, dp(keyCell()), 1f);
                    cell.setMargins(0, dp(5), 0, dp(5));
                    row.addView(t, cell);
                } else {
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(78), dp(78));
                    lp.setMargins(dp(9), dp(6), dp(9), dp(6));
                    row.addView(t, lp);
                }
            }
            k.addView(row);
        }
        LinearLayout last = new LinearLayout(this);
        last.setGravity(Gravity.CENTER);
        last.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        if (glass) last.setPadding(rowSide, 0, rowSide, 0);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(glass ? 64 : 78), dp(glass ? 64 : 78));
        lp.setMargins(dp(glass ? 5 : 9), dp(glass ? 5 : 6), dp(glass ? 5 : 9), dp(glass ? 5 : 6));
        final int keyBox = glass ? 64 : 78;
        addBtn = T.badge(this, R.drawable.ic_person_add, keyBox, 30, T.card(this, 40), ink(0xFFFFFFFF));
        addBtn.setVisibility(glass ? View.VISIBLE : View.INVISIBLE);
        addBtn.setOnClickListener(v -> {
            String n = number();
            if (n.isEmpty()) startActivity(new Intent(this, ContactEditActivity.class));
            else startActivity(new Intent(this, SaveContactActivity.class).putExtra("number", n));
        });
        addButton(last, addBtn, glass);
        View call = T.onAccent(T.badge(this, R.drawable.ic_call, keyBox, 34, G.green(this, 40), 0xFFFFFFFF));
        fireOnDown(call, this::placeFromKeypad);
        addButton(last, call, glass);
        View del = T.badge(this, R.drawable.ic_backspace, keyBox, 26, T.card(this, 40), 0xFF1C1C1E);
        del.setOnClickListener(v -> backspace());
        del.setOnLongClickListener(v -> { display.setText(""); return true; });
        addButton(last, del, glass);
        k.addView(last);
        if (glass) {
            // The pad as a sheet over the list: keys only, hanging off the bottom of the page, top
            // corners rounded. What shows through it is the frost of the list right behind it.
            SheetFit fit = new SheetFit(this);
            fit.addView(k, new FrameLayout.LayoutParams(-1, -2));
            GlassSheet sheet = new GlassSheet(this);
            sheet.setTag("tour:keypad-sheet");
            sheet.setBackground(sheetBg());
            sheet.setRadius(dp(28));
            frost = sheet;
            sheet.addView(fit, new FrameLayout.LayoutParams(-1, -2));
            sheetView = sheet;

            // The number and its suggestions float above the sheet, on their own frosted pill, so
            // they never eat into the sheet and push the list out of sight.
            FrameLayout pill = new FrameLayout(this);
            // Nearly solid: the number is the thing being typed, it must read over whatever is behind it.
            GradientDrawable pillBg = new GradientDrawable();
            pillBg.setColor(0xFFFFFFFF);
            pillBg.setCornerRadius(dp(24));
            pillBg.setStroke(Math.max(1, dp(1)), 0xFFE7EAEF);
            pill.setBackground(pillBg);
            pill.addView(fieldBox, new FrameLayout.LayoutParams(-1, dp(52)));
            pill.setVisibility(View.GONE);   // the pad opens on the keys, as in the reference
            glassFieldPill = pill;
            LinearLayout above = new LinearLayout(this);
            above.setOrientation(LinearLayout.VERTICAL);
            above.setPadding(dp(16), 0, dp(16), dp(8));
            above.addView(pill, new LinearLayout.LayoutParams(-1, dp(52)));
            above.addView(smartScroll, new LinearLayout.LayoutParams(-1, dp(46)));

            LinearLayout holder = new LinearLayout(this);
            holder.setOrientation(LinearLayout.VERTICAL);
            holder.setGravity(Gravity.BOTTOM);
            holder.addView(above, new LinearLayout.LayoutParams(-1, -2));
            holder.addView(sheet, new LinearLayout.LayoutParams(-1, -2));
            // The frost needs the sheet's real height, which only exists after the first layout.
            holder.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, orr, ob) -> {
                if (sheetView == null || sheetView.getHeight() <= 0) return;
                if (sheetView.getHeight() == frostHeight) return;
                frostHeight = sheetView.getHeight();
                ui.post(this::frostSnapshot);
            });
            return holder;
        }
        // Same guard as the call screen: on a short phone the keypad fits instead of losing the call button.
        CallFit fit = new CallFit(this);
        fit.addView(k, new FrameLayout.LayoutParams(-1, -1));
        return fit;
    }

    /**
     * One button of the bottom row. In glass each button sits in its own third of the row, centred, so
     * the three stay evenly spread under the three columns of digits; elsewhere they keep the old boxes.
     */
    private void addButton(LinearLayout row, View button, boolean glass) {
        if (!glass) {
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(78), dp(78));
            lp.setMargins(dp(9), dp(6), dp(9), dp(6));
            row.addView(button, lp);
            return;
        }
        FrameLayout cell = new FrameLayout(this);
        LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(0, dp(keyCell()), 1f);
        cellLp.setMargins(0, dp(5), 0, dp(5));
        cell.addView(button, new FrameLayout.LayoutParams(dp(64), dp(keyCell()), Gravity.CENTER));
        row.addView(cell, cellLp);
    }

    /** What the glass look's round grid button opens: the screens that are not one of the three tabs. */
    private void openExtras() {
        String[] items = {
                com.r3.common.Loc.t("Settings"),
                com.r3.common.Loc.t("Blocked numbers"),
                com.r3.common.Loc.t("Private contacts"),
                com.r3.common.Loc.t("Supporters")};
        new AlertDialog.Builder(this)
                .setItems(items, (d, w) -> {
                    if (w == 0) startActivity(new Intent(this, PhoneSettingsActivity.class));
                    else if (w == 1) startActivity(new Intent(this, BlockedActivity.class));
                    else if (w == 2) openPrivate();
                    else startActivity(new Intent(this, SupportersActivity.class));
                })
                .show();
    }

    private boolean speedDial(int digit) {
        String n = sp.getString("speed_" + digit, "");
        if (!n.isEmpty()) { Dial.call(this, n); return true; }
        new AlertDialog.Builder(this).setTitle(com.r3.common.Loc.t("Speed dial ") + digit).setMessage(com.r3.common.Loc.t("Assign a contact to key ") + digit + "?")
                .setPositiveButton(com.r3.common.Loc.t("Choose contact"), (d, w) -> {
                    pendingSpeed = digit;
                    try { startActivityForResult(new Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI), 7); }
                    catch (Exception ignored) {}
                }).setNegativeButton(com.r3.common.Loc.t("Cancel"), null).show();
        return true;
    }

    private void placeFromKeypad() {
        if (number().isEmpty()) {
            try {
                String last = CallLog.Calls.getLastOutgoingCall(this);
                if (last != null && !last.isEmpty()) { display.setText(last); display.setSelection(display.length()); }
            } catch (Exception ignored) {}
            return;
        }
        Dial.call(this, number());
    }

    private void beep(char ch) {
        try {
            if (tone == null) tone = new ToneGenerator(AudioManager.STREAM_DTMF, 70);   // made on the first key, not at boot
            int t = ch == '*' ? ToneGenerator.TONE_DTMF_S : ch == '#' ? ToneGenerator.TONE_DTMF_P : ToneGenerator.TONE_DTMF_0 + (ch - '0');
            tone.startTone(t, 80);
        } catch (Exception ignored) {}
    }

    /** Latest call per number, newest first: the keypad suggestions are matched against this. */
    private void rebuildHistory() {
        java.util.LinkedHashMap<String, Rec> by = new java.util.LinkedHashMap<>();
        for (Rec r : ra.all) {
            if (r.digits == null) r.digits = ContactsCache.digits(r.number);   // computed once, not on every keypress
            if (r.key == null) r.key = G.key(r.number);
            String k = r.key;
            if (k.isEmpty()) k = r.number;
            if (!by.containsKey(k)) by.put(k, r);          // ra.all is newest first
        }
        histByKey.clear();
        histByKey.putAll(by);
        histOrder = new ArrayList<>(by.values());
        updateSmart();
    }

    private String kindOf(Rec r) {
        return r.type == CallLog.Calls.OUTGOING_TYPE ? com.r3.common.Loc.t("Outgoing")
                : (r.type == CallLog.Calls.MISSED_TYPE || r.type == CallLog.Calls.REJECTED_TYPE || r.type == CallLog.Calls.BLOCKED_TYPE)
                ? com.r3.common.Loc.t("Missed") : com.r3.common.Loc.t("Incoming");
    }

    /** One suggestion: a name (or the number), a line saying where it comes from, and the number it fills in. */
    private View smartChip(String title, String sub, final String fill) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(5), dp(14), dp(5));
        // Solid in glass: a washed-out card let the list behind it read through, and the same card
        // looked solid in Arabic and see-through in English.
        box.setBackground(solidPill(18));
        TextView t = G.tv(this, title, 13, ink(0xFFFFFFFF));
        t.setTypeface(com.r3.common.Loc.bold());
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setMaxWidth(dp(160));
        box.addView(t);
        TextView s = G.tv(this, sub, 10, ink(0xCCFFFFFF));
        s.setSingleLine(true);
        s.setEllipsize(TextUtils.TruncateAt.END);
        s.setMaxWidth(dp(160));
        box.addView(s);
        box.setOnClickListener(v -> { display.setText(fill); display.setSelection(display.length()); });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMargins(dp(4), 0, dp(4), 0);
        box.setLayoutParams(lp);
        return box;
    }

    /**
     * Suggestions while he is still typing: saved contacts and numbers he has called before, matched
     * on part of the number, refreshed on every keypress.
     */
    private void updateSmart() {
        if (smartRow == null) return;
        if (smartScrollRef != null && T.mode(this) == 0) smartScrollRef.setVisibility(View.GONE);
        String typed = ContactsCache.digits(number());
        if (typed.length() < 2) { if (smartRow.getChildCount() > 0) { smartRow.removeAllViews(); smartKey = null; } return; }
        String want = typed + "|" + (ContactsCache.loaded ? ContactsCache.all.size() : -1) + "|" + histOrder.size();
        if (want.equals(smartKey)) return;   // the same people would come back: leave the row alone
        smartKey = want;
        smartRow.removeAllViews();
        java.util.Set<String> seen = new java.util.HashSet<>();
        int hist = 0;
        if (has(Manifest.permission.READ_CALL_LOG)) {
            for (Rec r : histOrder) {
                if (r.digits == null || r.digits.isEmpty() || !r.digits.contains(typed)) continue;
                if (!seen.add(r.key)) continue;
                ContactsCache.C ct = ContactsCache.find(r.number);
                // A chip is a person, not a number: the address book first, then the name the call
                // log kept for that call, and only then the number itself.
                String who = ct != null ? ct.name
                        : (r.name != null && !r.name.trim().isEmpty() ? r.name : r.number);
                String sub = com.r3.common.Loc.t("Called before") + "  \u2022  " + kindOf(r) + "  \u2022  " + whenFull(r.date);
                smartRow.addView(smartChip(who, sub, r.number));
                if (++hist >= 3) break;
            }
        }
        if (ContactsCache.loaded) {
            for (ContactsCache.C c : ContactsCache.smart(typed, 6)) {
                if (!seen.add(G.key(c.number))) continue;
                smartRow.addView(smartChip(c.name, c.number, c.number));
                if (smartRow.getChildCount() >= 6) break;
            }
        }
        if (smartScrollRef != null && T.mode(this) == 0)
            smartScrollRef.setVisibility(smartRow.getChildCount() > 0 ? View.VISIBLE : View.GONE);
    }

    // ---------------- recents: filters + one row per number per day ----------------
    private TextView chip(String text, Runnable r) {
        TextView t = G.tv(this, text, 13, ink(0xFFFFFFFF));
        t.setPadding(dp(14), dp(8), dp(14), dp(8));
        t.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.rightMargin = dp(8);
        t.setLayoutParams(lp);
        return t;
    }

    /** The call log page: built once, either straight away or one frame after the pad is up. */
    private void buildRecentsPage() {
        if (pageRecents != null) return;
        final boolean glassPage = T.mode(this) == 0;
        pageRecents = buildRecents();
        if (ra.all.isEmpty()) {
            // The rows from the last time the app read the log: on screen in the first frame.
            List<Rec> kept = LogSnapshot.load(this);
            if (!kept.isEmpty()) ra.all = kept;
        }
        body.addView(pageRecents, glassPage ? 0 : body.getChildCount());
        if (glassPage) {
            blurScrim = new View(this);
            blurScrim.setBackgroundColor(0x00000000);   // no dim: the list above the pad stays sharp
            blurScrim.setClickable(false);   // the list above the sheet keeps its own touches: it has to scroll
            blurScrim.setVisibility(View.GONE);
            body.addView(blurScrim, 1);
        }
        ra.filter();
        watchRecentsScroll();
        // Whatever the tab asked for while the page did not exist yet now applies to a page that does.
        if (pageRecents != null) pageRecents.setVisibility(tab == 1 || (glassPage && tab == 0) ? View.VISIBLE : View.GONE);
        if (blurScrim != null) blurScrim.setVisibility(glassPage && tab == 0 ? View.VISIBLE : View.GONE);
        barOnTop();
        applyBarPad();
    }

    private View buildRecents() {
        // The search box and the filters are the recents tab's own header. When the pad is up they
        // step aside, so what shows above the pad is the people, not a second search box.
        LinearLayout recHeader = new LinearLayout(this);
        recHeader.setOrientation(LinearLayout.VERTICAL);
        recHeaderBox = recHeader;
        recSearch = Loc.edit(this);
        recSearch.setHint(com.r3.common.Loc.t("Search calls and contacts"));
        recSearch.setHintTextColor(G.pageInk(this, 0x99FFFFFF));
        recSearch.setTextColor(G.pageInk(this, 0xFFFFFFFF));
        recSearch.setSingleLine(true);
        recSearch.setTextSize(15);
        recSearch.setPadding(dp(18), dp(9), dp(46), dp(9));
        recSearch.setBackground(T.card(this, 22));
        recSearch.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence a, int b, int c, int d) {}
            public void onTextChanged(CharSequence a, int b, int c, int d) { setSearch(a.toString()); }
            public void afterTextChanged(Editable e) {}
        });
        LinearLayout.LayoutParams rsl = new LinearLayout.LayoutParams(-1, -2);
        rsl.setMargins(dp(14), dp(2), dp(14), dp(6));
        // Clear the whole search in one tap.
        FrameLayout recBox = new FrameLayout(this);
        recBox.addView(recSearch, new FrameLayout.LayoutParams(-1, -2));
        View recX = T.badge(this, R.drawable.ic_close, 32, 15, G.round(this, 16, 0x33FFFFFF), ink(0xFFFFFFFF));
        FrameLayout.LayoutParams rxl = new FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER_VERTICAL | Gravity.END);
        rxl.rightMargin = dp(8);
        recX.setVisibility(View.GONE);
        recX.setOnClickListener(v -> recSearch.setText(""));
        recSearch.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence a, int b, int c, int d) {}
            public void onTextChanged(CharSequence a, int b, int c, int d) { recX.setVisibility(a.length() > 0 ? View.VISIBLE : View.GONE); }
            public void afterTextChanged(Editable e) {}
        });
        recBox.addView(recX, rxl);
        recHeader.addView(recBox, rsl);
        // The filter labels are measured before the strip is built: the longest set that fits is
        // the one used, and a screen too narrow for "Incoming / Outgoing" gets "In / Out" instead
        // of a word cut in half. Only when even those will not fit does the row become two rows.
        String[] longOpts = {com.r3.common.Loc.t("All"), com.r3.common.Loc.t("Missed"), com.r3.common.Loc.t("Incoming"), com.r3.common.Loc.t("Outgoing")};
        String[] shortOpts = {com.r3.common.Loc.t("All"), com.r3.common.Loc.t("Missed"), com.r3.common.Loc.t("In"), com.r3.common.Loc.t("Out")};
        int budget = getResources().getDisplayMetrics().widthPixels - dp(28) - dp(64);
        String[] segOpts = longOpts;
        int segSize = 12;
        boolean oneRow = true, segIcon = true;
        if (HEAD == 2) {
            int withIcon = budget - dp(28);
            // The longest words he asked for come first; the filter icon is the first thing given up,
            // then the words get shorter, then smaller, and only then does the row become two rows.
            oneRow = T.segWidth(this, segOpts, segSize) <= withIcon;
            if (!oneRow) { segIcon = false; oneRow = T.segWidth(this, segOpts, segSize) <= budget; }
            if (!oneRow) { segOpts = shortOpts; segIcon = true; oneRow = T.segWidth(this, segOpts, segSize) <= withIcon; }
            if (!oneRow) { segIcon = false; oneRow = T.segWidth(this, segOpts, segSize) <= budget; }
            if (!oneRow) { segSize = 11; oneRow = T.segWidth(this, segOpts, segSize) <= budget; }
            if (!oneRow) { segSize = 10; oneRow = T.segWidth(this, segOpts, segSize) <= budget; }
        }
        View seg = T.segment(this, null, segOpts, 0, v -> { typeFilter = v; ra.filter(); }, HEAD == 2 && !OLD_SEG, segSize);
        if (HEAD != 2 || !oneRow) recHeader.addView(seg, new LinearLayout.LayoutParams(-1, -2));

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        chipsScroll = hsv;
        // The row is only measurable once it is laid out, and its width decides how far it scrolls.
        hsv.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, orr, ob) -> ui.post(this::showChosenDate));
        hsv.setHorizontalScrollBarEnabled(false);
        LinearLayout chips = new LinearLayout(this);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        chips.setPadding(dp(14), 0, dp(14), dp(8));
        View chipIcon = T.icon(this, R.drawable.ic_filter, 20, ink(0xCCFFFFFF));
        chips.addView(chipIcon);
        ((LinearLayout.LayoutParams) chips.getChildAt(0).getLayoutParams()).rightMargin = dp(8);
        String[] labels = {com.r3.common.Loc.t("Any day"), com.r3.common.Loc.t("Today"), com.r3.common.Loc.t("Yesterday"), com.r3.common.Loc.t("7 days")};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            dateChips[i] = chip(labels[i], () -> { dateMode = idx; refreshChips(); ra.filter(); });
            chips.addView(dateChips[i]);
        }
        pickChip = chip(com.r3.common.Loc.t("Pick a date"), this::pickDate);
        hsv.addView(chips);
        if (HEAD == 2 && oneRow) {
            // One row: the call filters are pinned at the start and never move, so the chosen
            // filter is always on screen. Only the dates scroll, in the space that is left, and
            // the row is scrolled to whichever date is chosen. The date chips are a size down so a
            // whole one is always in view beside the filters, never a chip cut at the edge.
            for (TextView ch : dateChips) { ch.setTextSize(11); ch.setPadding(dp(10), dp(7), dp(10), dp(7)); }
            pickChip.setTextSize(11);
            pickChip.setPadding(dp(10), dp(7), dp(10), dp(7));
            seg.setPadding(dp(6), dp(2), dp(6), dp(2));
            chips.removeAllViews();
            chips.setPadding(dp(14), 0, dp(10), dp(8));
            // The dates in the order he asked for: Any day first, then the days, and the calendar
            // last. They sit on their own row under the call filters, so every one of them is
            // whole: nothing is cut at the edge of the screen any more.
            chips.addView(dateChips[0]);
            chips.addView(dateChips[1]);
            chips.addView(dateChips[2]);
            chips.addView(dateChips[3]);
            chips.addView(pickChip);
            // The call filters take the whole line, the way the dates do: the four pills share the
            // width equally and the filter icon sits at the end of the same line.
            if (!OLD_SEG && seg instanceof LinearLayout) {
                LinearLayout sbox = (LinearLayout) seg;
                for (int i = 0; i < sbox.getChildCount(); i++) {
                    View child = sbox.getChildAt(i);
                    if (!(child instanceof LinearLayout)) continue;
                    LinearLayout pills = (LinearLayout) child;
                    for (int k = 0; k < pills.getChildCount(); k++)
                        pills.getChildAt(k).setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
                }
            }
            LinearLayout fixed = new LinearLayout(this);
            fixed.setGravity(Gravity.CENTER_VERTICAL);
            fixed.addView(seg, new LinearLayout.LayoutParams(OLD_SEG ? dp(188) : 0, -2, OLD_SEG ? 0f : 1f));
            if (segIcon) fixed.addView(chipIcon);
            LinearLayout outer = new LinearLayout(this);
            outer.setGravity(Gravity.CENTER_VERTICAL);
            outer.setPadding(dp(14), 0, dp(14), 0);
            outer.addView(fixed, new LinearLayout.LayoutParams(-1, -2));
            recHeader.addView(outer, new LinearLayout.LayoutParams(-1, -2));
            recHeader.addView(hsv, new LinearLayout.LayoutParams(-1, -2));
        } else {
            recHeader.addView(hsv, new LinearLayout.LayoutParams(-1, -2));
        }

        // The date picker gets its own row: a long label never clips at the screen edge.
        LinearLayout chipRow2 = new LinearLayout(this);
        chipRow2.setGravity(Gravity.CENTER_VERTICAL);
        chipRow2.setPadding(dp(14), 0, dp(14), dp(8));
        if (HEAD != 2 || !oneRow) {
            chipRow2.addView(pickChip);
            recHeader.addView(chipRow2, new LinearLayout.LayoutParams(-1, -2));
        }

        FrameLayout f = new FrameLayout(this);
        recentsList = new ListView(this);
        recentsList.setOnScrollListener(new android.widget.AbsListView.OnScrollListener() {
            @Override public void onScrollStateChanged(android.widget.AbsListView v, int state) {
                listState = state;
                listBusy = state != android.widget.AbsListView.OnScrollListener.SCROLL_STATE_IDLE;
                if (!listBusy && pendingRecentsRefresh) { pendingRecentsRefresh = false; ra.notifyDataSetChanged(); }
            }
            @Override public void onScroll(android.widget.AbsListView v, int first, int visible, int total) {
                if (first != lastFirst) lastFirst = first;
            }
        });
        recentsList.setDivider(null);
        recentsList.setSelector(android.R.color.transparent);
        recentsList.setVerticalScrollBarEnabled(false);
        recentsList.setClipToPadding(false);
        recentsList.setPadding(dp(14), dp(2), dp(14), dp(10) + barExtraPad());
        recentsList.setAdapter(ra);
        // Scrolling follows the finger with no damping at all, and the fling is quicker than the
        // platform default: the same gesture carries further instead of crawling to a stop.
        recentsList.setVelocityScale(1.6f);
        recentsList.setFriction(0.008f);
        // The frost behind the pad follows the list, but never while the list is moving: taking a
        // picture of the whole page and blurring it three times on every frame of a drag was what
        // made the log stop under the finger. It is redrawn once, after the list settles.
        recentsList.addOnLayoutChangeListener((v, l, tp, r, b, ol, ot, orr, ob) -> {
            if (T.mode(this) != 0 || tab != 0 || listScrolling) return;
            ui.removeCallbacks(frostSoon);
            ui.postDelayed(frostSoon, 200);
        });
        f.addView(recentsList);
        recEmpty = G.tv(this, com.r3.common.Loc.t("No calls"), 15, ink(0xB3FFFFFF));
        recEmpty.setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        // Under the filters, not in the middle of the page: the middle is where the pad sits.
        FrameLayout.LayoutParams relp = new FrameLayout.LayoutParams(-1, -2);
        relp.topMargin = dp(56);
        f.addView(recEmpty, relp);

        // The header keeps its own place in the page in every look: it is never taken away and it
        // never floats over the rows, so the list is always exactly the same size and starts at the
        // same place - the pad moves, nothing else does.
        LinearLayout lin = new LinearLayout(this);
        lin.setOrientation(LinearLayout.VERTICAL);
        lin.addView(recHeader, new LinearLayout.LayoutParams(-1, -2));
        lin.addView(f, new LinearLayout.LayoutParams(-1, 0, 1f));
        refreshChips();
        return lin;
    }

    private boolean matchRecent(Rec r) {
        return PlainSearch.hit(r.name, r.number, searchQ);
    }

    /** Typing in either box fills the other and filters both lists: the search follows him across tabs. */
    private void setSearch(String q) {
        if (mirroring) return;
        if (q.equals(searchQ) && !q.isEmpty()) return;   // same words, nothing to filter again
        searchQ = q;
        mirroring = true;
        if (recSearch != null && !recSearch.getText().toString().equals(q)) recSearch.setText(q);
        if (csearch != null && !csearch.getText().toString().equals(q)) csearch.setText(q);
        mirroring = false;
        // A keystroke no longer walks the whole call log and the whole address book: the filter
        // runs once the typing pauses for 120ms, and clearing the box is immediate.
        if (searchRun != null) ui.removeCallbacks(searchRun);
        final String query = q;
        searchRun = () -> {
            if (ra != null) ra.filter();
            if (ca != null) ca.filter(query);
        };
        if (q.isEmpty()) searchRun.run(); else ui.postDelayed(searchRun, 120);
    }

    /**
     * Address book matches for a query, in the same order the contacts tab uses: names that start
     * with it, then names that contain it, then numbers. A contact he never called is found here.
     */
    private List<ContactsCache.C> contactHits(String q) {
        String lower = q.trim().toLowerCase(Locale.getDefault());
        List<ContactsCache.C> starts = new ArrayList<>(), inside = new ArrayList<>();
        for (ContactsCache.C c : ContactsCache.all) {
            if (!PlainSearch.hit(c.name, c.number, lower)) continue;
            String n = c.name == null ? "" : c.name.toLowerCase(Locale.getDefault());
            if (n.startsWith(lower)) starts.add(c);
            else inside.add(c);
        }
        starts.addAll(inside);
        return starts;
    }

    private void refreshChips() {
        if (dateChips[0] == null || pickChip == null) return;
        for (int k = 0; k < 4; k++) dateChips[k].setBackground(dateMode == k ? T.accentBg(this, 16) : T.card(this, 16));
        pickChip.setBackground(dateMode == 4 ? T.accentBg(this, 16) : T.card(this, 16));
        ui.post(this::showChosenDate);
        pickChip.setText(dateMode == 4 ? new SimpleDateFormat(com.r3.common.Loc.t("EEE d MMM yyyy"), appLocale()).format(new Date(customDay)) : com.r3.common.Loc.t("Pick a date"));
    }

    /**
     * The row of dates is wider than the screen, so it is scrolled to whatever is chosen: the date
     * filter in use is always the one on screen, even when it is the last chip in the row.
     */
    private void showChosenDate() {
        if (HEAD != 2 || chipsScroll == null || chipsScroll.getWidth() == 0) return;
        View chip = dateMode == 4 ? pickChip : dateChips[Math.max(0, Math.min(3, dateMode))];
        View row = chipsScroll.getChildAt(0);
        if (chip == null || row == null || row.getWidth() == 0) return;
        // The row runs right to left, so a chip is brought into view by its own left edge.
        int target = Math.max(0, Math.min(chip.getLeft() - dp(10), row.getWidth() - chipsScroll.getWidth()));
        if (Math.abs(chipsScroll.getScrollX() - target) < 2) return;
        chipsScroll.scrollTo(target, 0);
    }

    private void pickDate() {
        Calendar c = Calendar.getInstance();
        if (dateMode == 4) c.setTimeInMillis(customDay);
        DatePickerDialog d = new DatePickerDialog(this, (v, y, m, day) -> {
            Calendar s = Calendar.getInstance();
            s.set(y, m, day, 0, 0, 0);
            s.set(Calendar.MILLISECOND, 0);
            customDay = s.getTimeInMillis();
            dateMode = 4;
            refreshChips();
            ra.filter();
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        d.setButton(DatePickerDialog.BUTTON_NEUTRAL, com.r3.common.Loc.t("Any day"), (x, w) -> { dateMode = 0; refreshChips(); ra.filter(); });
        d.getDatePicker().setMaxDate(System.currentTimeMillis());
        d.show();
    }

    private static long dayStart(long t) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }

    /** A day heading: the words for today and yesterday, then the weekday with its date. */
    private String dayLabel(long day) {
        long today = dayStart(System.currentTimeMillis());
        if (day >= today) return com.r3.common.Loc.t("Today");
        if (day >= addDays(today, -1)) return com.r3.common.Loc.t("Yesterday");
        if (com.r3.common.Loc.isAr()) {
            String wd = new SimpleDateFormat("EEEE", new Locale("ar")).format(new Date(day));
            String md = latin(new SimpleDateFormat("d MMMM", new Locale("ar")).format(new Date(day)));
            return wd + " " + md;
        }
        return new SimpleDateFormat("EEE d MMM", Locale.US).format(new Date(day));
    }

    /** An Arabic date comes back in Arabic-Indic digits; the log always shows Latin ones. */
    private static String latin(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int k = 0; k < s.length(); k++) {
            char ch = s.charAt(k);
            b.append(ch >= '\u0660' && ch <= '\u0669' ? (char) ('0' + (ch - '\u0660')) : ch);
        }
        return b.toString();
    }

    private static long addDays(long t, int d) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(t);
        c.add(Calendar.DAY_OF_YEAR, d);
        return c.getTimeInMillis();
    }

    private void loadRecents() {
        if (!has(Manifest.permission.READ_CALL_LOG)) {
            logProblem = com.r3.common.Loc.t("The app cannot read the call log: the call-log permission is off");
            ui.post(() -> { ra.all = new ArrayList<>(); ra.filter(); rebuildHistory(); });
            return;
        }
        new Thread(() -> {
            List<Rec> list = new ArrayList<>();
            Cursor c = null;
            String problem = null;
            try {
                Bundle q = new Bundle();
                q.putInt(ContentResolver.QUERY_ARG_LIMIT, 800);
                q.putStringArray(ContentResolver.QUERY_ARG_SORT_COLUMNS, new String[]{CallLog.Calls.DATE});
                q.putInt(ContentResolver.QUERY_ARG_SORT_DIRECTION, ContentResolver.QUERY_SORT_DIRECTION_DESCENDING);
                c = getContentResolver().query(CallLog.Calls.CONTENT_URI,
                        new String[]{CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE, CallLog.Calls.DATE,
                                CallLog.Calls.PHONE_ACCOUNT_ID}, q, null);
                while (c != null && c.moveToNext()) {
                    Rec r = new Rec();
                    r.number = c.getString(0) == null ? "" : c.getString(0);
                    r.name = c.getString(1) == null ? "" : c.getString(1);
                    r.type = c.getInt(2);
                    r.date = c.getLong(3);
                    r.acc = c.getString(4);            // the line this call actually used
                    r.digits = ContactsCache.digits(r.number);   // done here, off the UI thread
                    r.key = G.key(r.number);
                    list.add(r);
                }
            } catch (Exception e) {
                problem = com.r3.common.Loc.t("Could not read the call log");
            } finally { if (c != null) c.close(); }
            final String p = problem;
            ui.post(() -> {
                logProblem = p;
                logLoaded = true;
                if (p == null) LogSnapshot.save(this, list);   // the copy the next open draws from
                computeFrequent(list);
                list.addAll(0, scheduledRecs());   // what is booked comes first, before the calls made
                ra.all = list;
                ra.filter();
                rebuildHistory();
            });
        }).start();
    }

    /**
     * Who is called on four days or more in the last two weeks. Read once for the whole list, so the
     * rows themselves only look the answer up.
     */
    private void computeFrequent(List<Rec> list) {
        long cutoff = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000;
        java.util.Map<String, java.util.Set<Integer>> days = new java.util.HashMap<>();
        for (Rec r : list) {
            if (r == null || r.number == null || r.date < cutoff) continue;
            String k = G.key(r.number);
            if (k.isEmpty()) continue;
            java.util.Calendar c = java.util.Calendar.getInstance();
            c.setTimeInMillis(r.date);
            int day = c.get(java.util.Calendar.YEAR) * 1000 + c.get(java.util.Calendar.DAY_OF_YEAR);
            java.util.Set<Integer> set = days.get(k);
            if (set == null) { set = new java.util.HashSet<>(); days.put(k, set); }
            set.add(day);
        }
        frequentKeys.clear();
        for (java.util.Map.Entry<String, java.util.Set<Integer>> e : days.entrySet()) {
            if (e.getValue().size() >= 4) frequentKeys.add(e.getKey());
        }
    }

    /** The calls booked for later, soonest first: they sit at the top of the log until they ring. */
    private List<Rec> scheduledRecs() {
        List<Rec> out = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (java.util.Map.Entry<String, ?> e : sp.getAll().entrySet()) {
            String key = e.getKey();
            if (!key.startsWith("schedAt_") || !(e.getValue() instanceof Long)) continue;
            long at = (Long) e.getValue();
            if (at <= now) continue;
            Rec r = new Rec();
            r.number = key.substring("schedAt_".length());
            r.key = r.number;
            r.type = TYPE_SCHEDULED;
            r.date = at;
            r.count = 1;
            ContactsCache.C cc = ContactsCache.find(r.number);
            if (cc != null) { r.name = cc.name; r.photo = cc.photo; r.id = cc.id; }
            out.add(r);
        }
        java.util.Collections.sort(out, (a, b) -> Long.compare(a.date, b.date));
        return out;
    }

    /**
     * The locale the app itself is in: an English screen on an Arabic phone must not borrow the
     * phone's "\u0635" or its month names. Latin digits everywhere, as he asked.
     */
    private java.util.Locale appLocale() {
        return com.r3.common.Loc.isAr() ? new java.util.Locale("ar", "EG") : java.util.Locale.US;
    }

    /**
     * The hour of a call, always in Latin digits: the day is already said by the heading above the
     * row, so the row itself carries the time and nothing else.
     */
    private java.text.DateFormat whenFmt;
    private final java.util.Map<Long, String> whenMemo = new java.util.HashMap<>();

    /**
     * The time under a row. A scroll asks for it again and again for the same minute, so the
     * formatter is made once and the answer is remembered: building one per row was allocation
     * on every frame of every drag.
     */
    private String when(long t) {
        long minute = t / 60_000L;
        String seen = whenMemo.get(minute);
        if (seen != null) return seen;
        if (whenFmt == null) whenFmt = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT, appLocale());
        String out = latin(whenFmt.format(new Date(t)));
        if (whenMemo.size() > 512) whenMemo.clear();
        whenMemo.put(minute, out);
        return out;
    }

    /** The day and the hour together, for the lines that are not under a day heading. */
    private String whenFull(long t) {
        return latin(new SimpleDateFormat(com.r3.common.Loc.t("d MMM"), appLocale()).format(new Date(t)))
                + "  " + when(t);
    }

    private RowH newRow(boolean withTime) {
        RowH h = new RowH();
        final boolean glass = T.mode(this) == 0;
        // The card is the whole row: the line you always see, and under it the part that opens on a tap.
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        // Glass rows are flat: no card round each one, just a hairline between them.
        card.setBackground(glass ? null : T.card(this, 20));
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(12), dp(9), dp(12), dp(9));
        h.av = new AvatarView(this, 46);
        row.addView(h.av);
        LinearLayout mid = new LinearLayout(this);
        mid.setOrientation(LinearLayout.VERTICAL);
        mid.setPadding(dp(12), 0, dp(6), 0);
        h.nm = G.tv(this, "", 16, ink(0xFFFFFFFF));
        h.nm.setTypeface(com.r3.common.Loc.bold());
        h.nm.setSingleLine(true);
        h.nm.setEllipsize(TextUtils.TruncateAt.END);
        // The name and the line under it start at the row's leading edge: an Arabic name in an
        // English screen must not jump to the far end of the row.
        h.nm.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        h.sub = G.tv(this, "", 12, ink(0xCCFFFFFF));
        h.sub.setSingleLine(true);
        h.sub.setEllipsize(TextUtils.TruncateAt.END);
        h.sub.setTextAlignment(View.TEXT_ALIGNMENT_VIEW_START);
        // The name sits on its own line with the repeat mark right after it, so the mark reads as
        // part of the name and not as another column of the row.
        LinearLayout nameLine = new LinearLayout(this);
        nameLine.setOrientation(LinearLayout.HORIZONTAL);
        nameLine.setGravity(Gravity.CENTER_VERTICAL);
        h.nm.setMaxWidth(dp(152));
        nameLine.addView(h.nm, new LinearLayout.LayoutParams(-2, -2));
        mid.addView(nameLine);
        mid.addView(h.sub);
        row.addView(mid, new LinearLayout.LayoutParams(0, -2, 1f));
        h.star = T.icon(this, R.drawable.ic_star, 16, 0xFFFFD60A);
        h.star.setVisibility(View.GONE);
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(dp(16), dp(16));
        sl.rightMargin = dp(8);
        row.addView(h.star, sl);
        // A missed call carries one more thing: a small WhatsApp button beside the name, so the
        // person can be reached in the app they write in without opening anything else first.
        h.wa = T.onAccent(T.badge(this, R.drawable.ic_whatsapp, 26, 15, G.circle(0xFF25D366), 0xFFFFFFFF));
        h.wa.setVisibility(View.GONE);
        LinearLayout.LayoutParams wal = new LinearLayout.LayoutParams(dp(26), dp(26));
        wal.rightMargin = dp(8);
        row.addView(h.wa, wal);
        // The mark of someone called every day: a small repeat sign beside the name, in the page's
        // own ink so it never shouts, and only on the rows that earned it.
        h.rep = T.icon(this, R.drawable.ic_repeat, 15, G.pageInk(this, 0xB3FFFFFF));
        h.rep.setVisibility(View.GONE);
        LinearLayout.LayoutParams rpl = new LinearLayout.LayoutParams(dp(15), dp(15));
        rpl.leftMargin = dp(6);
        nameLine.addView(h.rep, rpl);
        h.sim = G.tv(this, "", 10, ink(0xB3FFFFFF));
        h.sim.setTypeface(com.r3.common.Loc.bold());
        h.sim.setGravity(Gravity.CENTER);
        h.sim.setPadding(dp(5), dp(2), dp(5), dp(2));
        h.sim.setVisibility(View.GONE);
        LinearLayout.LayoutParams siml = new LinearLayout.LayoutParams(-2, -2);
        siml.rightMargin = dp(6);
        row.addView(h.sim, siml);
        h.when = G.tv(this, "", 11, ink(0xB3FFFFFF));
        // One line, and air on both sides: the time sits beside the call badge, never under it.
        h.when.setSingleLine(true);
        h.when.setGravity(Gravity.CENTER_VERTICAL);
        h.when.setPadding(dp(10), 0, dp(10), 0);
        if (withTime) row.addView(h.when);
        if (glass) {
            // Flat row: the round info button at the trailing edge, as the reference shows it. The
            // row itself is what places the call.
            // A grey mark with no backing sank into the wallpaper: on a dark picture it read 1.5:1.
            // It wears the same solid white disc as the actions, so it holds on any picture.
            h.call = ACTIONS_FIXED
                    ? T.badge(this, R.drawable.ic_info_outline, 34, 22,
                        Vip.lightSurface(this) ? T.whitePill(this, 17) : G.round(this, dp(17), T.cardSurface(this)),
                        Vip.lightSurface(this) ? 0xFF1B1B1B : 0xFFFFFFFF)
                    : T.badge(this, R.drawable.ic_info_outline, 34, 22, null, 0xFF6B7280);
        } else {
            h.call = T.onAccent(T.badge(this, R.drawable.ic_call, 36, 18, G.circle(G.callGreen(this)), 0xFFFFFFFF));
        }
        row.addView(h.call);
        card.addView(row);
        h.panel = new LinearLayout(this);
        h.panel.setOrientation(LinearLayout.VERTICAL);
        h.panel.setVisibility(View.GONE);
        h.panel.setOnClickListener(v -> { });   // a tap inside the open part is not a tap on the row
        card.addView(h.panel);
        if (glass) {
            // A hairline between rows instead of a card round each one, inset past the avatar.
            View rule = new View(this);
            rule.setTag("row:rule");   // hidden while the pad frosts the list behind it
            rule.setBackgroundColor(0xFFE7EAEF);
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, Math.max(1, dp(1)));
            rlp.setMarginStart(dp(70));   // starts after the avatar, whichever way the page reads
            rlp.setMarginEnd(dp(12));
            card.addView(rule, rlp);
        }
        h.row = card;
        h.sw = new SwipeRow(this, card);
        h.sw.setTag(h);
        return h;
    }

    /** The open part of a recents row: when you last spoke, and the five things you can do with the person. */
    /** Render-only: the action buttons as they were, so the before state can be drawn from one build. */
    static boolean ACTIONS_FIXED = true;

    private void fillExpand(LinearLayout panel, Rec r, boolean vip, boolean missed) {
        panel.removeAllViews();
        int ink = RowSkin.tinted(vip, missed) ? RowSkin.nameInk(this, vip, missed) : G.pageInk(this, ink(0xCCFFFFFF));
        View rule = new View(this);
        rule.setBackgroundColor(vip ? 0x33B98C2E : missed ? 0x33C0392B
                : (Vip.lightSurface(this) ? 0x0F000000 : 0x1FFFFFFF));
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, 1);
        rl.leftMargin = dp(14);
        rl.rightMargin = dp(14);
        panel.addView(rule, rl);

        TextView hist = G.tv(this, historyLine(r.number), 12, ink);
        hist.setTextColor(ink);
        hist.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_history, 0, 0, 0);
        hist.setCompoundDrawablePadding(dp(7));
        android.graphics.drawable.Drawable[] ds = hist.getCompoundDrawablesRelative();
        if (ds[0] != null) {
            ds[0].setBounds(0, 0, dp(14), dp(14));
            ds[0].setTint(ink);
        }
        hist.setPadding(dp(16), dp(10), dp(16), dp(2));
        panel.addView(hist);

        LinearLayout acts = new LinearLayout(this);
        acts.setGravity(Gravity.CENTER);
        acts.setPadding(dp(6), dp(6), dp(6), dp(12));
        String[] labels = {com.r3.common.Loc.t("Open profile"), com.r3.common.Loc.t("Share"),
                com.r3.common.Loc.t("Copy number"), com.r3.common.Loc.t("Call"), com.r3.common.Loc.t("WhatsApp")};
        int[] icons = {R.drawable.ic_person, R.drawable.ic_share, R.drawable.ic_copy, R.drawable.ic_call, R.drawable.ic_sms};
        // Glass has no iOS blue in it anywhere, and the open row is part of the page: the actions
        // are sage and grey there, with WhatsApp left in its own green so it still reads as itself.
        // Over a picture those pale marks sank into the wallpaper, so now every one of them is a dark
        // mark on one solid white disc, the same disc in every look and on any picture behind it.
        // On a light page the disc is solid white with a dark glyph; on the dark looks it is the
        // app's own dark card with a light glyph, so it reads as part of the theme and not as a
        // bright chip dropped on it.
        boolean lightPage = Vip.lightSurface(this);
        int darkInk = lightPage ? 0xFF1B1B1B : 0xFFFFFFFF;
        int waInk = lightPage ? 0xFF0B7A3B : 0xFF25D366;
        int[] cols = ACTIONS_FIXED
                ? new int[]{darkInk, darkInk, darkInk, darkInk, waInk}
                : (T.mode(this) == 0
                ? new int[]{G.callGreen(this), G.callGreen(this), 0xFF8A8A85, G.callGreen(this), 0xFF25D366}
                : new int[]{0xFF5E5CE6, 0xFF3B82F6, 0xFF8A8A85, G.callGreen(this), 0xFF25D366});
        Runnable[] runs = {
                () -> openProfile(r.number, r.name, r.id, r.photo),
                () -> shareNumber(r.number, r.name),
                () -> copyNumber(r.number),
                () -> Dial.call(this, r.number),
                () -> openWhatsApp(r.number)
        };
        for (int k = 0; k < labels.length; k++) {
            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            // A tinted disc with a strong icon: on a light wallpaper a pale wash read as nothing, so
            // the wash is heavier and the icon a little larger there.
            boolean light = Vip.lightSurface(this);
            int wash = ((light ? 0x40 : 0x33) << 24) | (cols[k] & 0x00FFFFFF);
            android.graphics.drawable.Drawable discBg = ACTIONS_FIXED
                    ? (lightPage ? T.whitePill(this, 18) : G.round(this, dp(18), T.cardSurface(this)))
                    : G.round(this, dp(18), wash);
            View disc = T.badge(this, icons[k], 36, light ? 20 : 18, discBg, cols[k]);
            cell.addView(disc);
            TextView lb = G.tv(this, labels[k], 10, RowSkin.labelInk(this, vip, missed));
            lb.setGravity(Gravity.CENTER);
            lb.setPadding(0, dp(5), 0, 0);
            cell.addView(lb);
            final Runnable run = runs[k];
            cell.setOnClickListener(v -> run.run());
            acts.addView(cell, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        panel.addView(acts);
    }

    /**
     * How often this number and I spoke, and when we last did. Read from the whole log, not from the
     * row in front of him: a filtered list still tells the truth about the person.
     */
    /** The line chip: "SIM 1" beside the call, the same on every screen, and never hidden. */
    private void showSim(TextView v, String line) {
        v.setText(line == null ? "" : line);
        if (line == null || line.isEmpty()) { v.setVisibility(View.GONE); return; }
        boolean two = SimInfo.activeLines(this) > 1;
        boolean light = Vip.lightSurface(this);
        // On a light page a white wash on a white row is no chip at all: the fill goes dark there.
        v.setTextColor(two ? 0xFFFFFFFF : ink(light ? 0x99000000 : 0x99FFFFFF));
        v.setBackground(G.round(this, 7, two ? T.accent(this) : (light ? 0x14000000 : 0x1FFFFFFF)));
        v.setVisibility(View.VISIBLE);
    }

    /** The line the last call with this number used, for a row that carries no call of its own. */
    private String lastSim(String number) {
        if (number == null || ra == null || ra.all == null) return "";
        String k = G.key(number);
        Rec best = null;
        for (Rec x : ra.all) {
            if (x == null || x.number == null) continue;
            boolean same = k.isEmpty() ? number.equals(x.number) : k.equals(G.key(x.number));
            if (!same) continue;
            if (best == null || x.date > best.date) best = x;
        }
        return best == null ? "" : SimLines.line(this, best.acc);
    }

    private String historyLine(String number) {
        String k = G.key(number);
        int n = 0;
        long last = 0;
        for (Rec x : ra.all) {
            if (x == null || x.number == null) continue;
            boolean same = k.isEmpty() ? number.equals(x.number) : k.equals(G.key(x.number));
            if (!same) continue;
            n++;
            if (x.date > last) last = x.date;
        }
        String line;
        if (n == 1) line = com.r3.common.Loc.t("You spoke") + " " + com.r3.common.Loc.t("once");
        else if (n == 2) line = com.r3.common.Loc.t("You spoke") + " " + com.r3.common.Loc.t("twice");
        else {
            // Arabic takes the singular after eleven; English keeps "times" for every number above two.
            boolean singular = com.r3.common.Loc.isAr() && n > 10;
            line = com.r3.common.Loc.t("You spoke") + " " + n + " " + com.r3.common.Loc.t(singular ? "time" : "times");
        }
        if (last > 0) line += "  \u00b7  " + com.r3.common.Loc.t("Last time") + " " + ago(last);
        // The line the newest call with this number went through, said first: it is the one fact
        // about the call that the row above no longer has room to explain.
        String sim = lastSim(number);
        if (!sim.isEmpty()) line = sim + "  \u00b7  " + line;
        return line;
    }

    /** A past moment the way a person says it: the hour today, the hour yesterday, then the date. */
    private String ago(long t) {
        long today = dayStart(System.currentTimeMillis());
        String clock = latin(java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT, appLocale()).format(new Date(t)));
        if (t >= today) return com.r3.common.Loc.t("Today") + " " + clock;
        if (t >= addDays(today, -1)) return com.r3.common.Loc.t("Yesterday") + " " + clock;
        return latin(new SimpleDateFormat(com.r3.common.Loc.t("d MMM"), appLocale()).format(new Date(t))) + " " + clock;
    }

    private void shareNumber(String number, String name) {
        String who = name == null ? "" : name.trim();
        String clean = com.r3.common.Numbers.copy(number);
        String body = who.isEmpty() || who.equals(number) ? clean : who + "\n" + clean;
        Intent i = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, body);
        try { startActivity(Intent.createChooser(i, com.r3.common.Loc.t("Share"))); }
        catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("Unavailable"), Toast.LENGTH_SHORT).show(); }
    }

    private void copyNumber(String number) {
        ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("number", com.r3.common.Numbers.copy(number)));
        Toast.makeText(this, com.r3.common.Loc.t("Copied"), Toast.LENGTH_SHORT).show();
    }

    /**
     * The digits WhatsApp wants: the full international number, no plus, no leading zero. A local
     * Egyptian number can reach us in more than one shape (010…, 10…, 0020…, ٠١٠…), and every shape
     * ends up as 20… Nothing is asked of any server, and no number is checked against WhatsApp's lists.
     */
    static String intl(String number) {
        String raw = number == null ? "" : number.trim();
        boolean international = raw.startsWith("+") || raw.startsWith("00");
        String d = latin(raw).replaceAll("[^0-9]", "");   // Arabic-Indic digits first, then the rest goes
        if (d.isEmpty()) return "";
        if (d.startsWith("00")) d = d.substring(2);
        if (international) return d;
        if (d.startsWith("0")) return "20" + d.substring(1);
        // The country code was already written out.
        if (d.startsWith("20") && d.length() >= 11) return d;
        // A mobile written without its zero: 10 digits starting with 1 (10, 11, 12, 15).
        if (d.length() == 10 && d.startsWith("1")) return "20" + d;
        // A landline written without its zero: 8 or 9 digits, area code first (2, 3, 4, 5, 6, 8, 9).
        if ((d.length() == 8 || d.length() == 9) && "2345689".indexOf(d.charAt(0)) >= 0) return "20" + d;
        return d;
    }

    /**
     * Opens the chat in the app itself, so nothing depends on a browser answering a link. WhatsApp
     * and WhatsApp Business are both tried; the link is the last resort.
     */
    private void openWhatsApp(String number) {
        String to = intl(number);
        if (to.isEmpty()) {
            Toast.makeText(this, com.r3.common.Loc.t("Unavailable"), Toast.LENGTH_SHORT).show();
            return;
        }
        for (String pkg : new String[]{"com.whatsapp", "com.whatsapp.w4b"}) {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("whatsapp://send?phone=" + to)).setPackage(pkg));
                return;
            } catch (Exception ignored) { }
        }
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/" + to))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            return;
        } catch (Exception ignored) { }
        Toast.makeText(this, com.r3.common.Loc.t("No WhatsApp on this phone"), Toast.LENGTH_SHORT).show();
    }

    /** Swipe a name right / left: one direction calls, the other writes a message (swap in settings). */
    // One drawable per look, reused by every row: a fresh background for each row on each frame of
    // a scroll was the most expensive thing on the drag.
    private android.graphics.drawable.Drawable bgPlain, bgVip, bgMissed;

    private android.graphics.drawable.Drawable rowBg(boolean vip, boolean missed) {
        boolean glass = T.mode(this) == 0;
        if (glass) {
            if (!vip && !missed) return null;
            if (vip) return bgVip != null ? bgVip : (bgVip = RowSkin.wash(this, true, false));
            return bgMissed != null ? bgMissed : (bgMissed = RowSkin.wash(this, false, true));
        }
        if (vip) return bgVip != null ? bgVip : (bgVip = RowSkin.card(this, true, false, 20));
        if (missed) return bgMissed != null ? bgMissed : (bgMissed = RowSkin.card(this, false, true, 20));
        return bgPlain != null ? bgPlain : (bgPlain = RowSkin.card(this, false, false, 20));
    }

    private void configSwipe(RowH h, final String number) {
        final boolean rightCall = sp.getInt("swipeRight", 0) == 0;
        // Two actions that read as two: the call green for calling, a calm blue for messaging.
        // In the calm theme the accent is the same sage as the call green, which made them one block.
        int callCol = G.callGreen(this);
        int smsCol = G.calm(this) ? 0xFF6B8CAE : T.accent(this);
        if (rightCall) h.sw.setActions(R.drawable.ic_call, callCol, R.drawable.ic_sms, smsCol);
        else h.sw.setActions(R.drawable.ic_sms, smsCol, R.drawable.ic_call, callCol);
        h.sw.setListener(right -> { if (right == rightCall) Dial.call(this, number); else Dial.sms(this, number); });
    }

    private class RecAdapter extends BaseAdapter {
        List<Rec> all = new ArrayList<>();
        List<Rec> data = new ArrayList<>();

        private Rec copy(Rec r) {
            Rec c = new Rec();
            c.number = r.number; c.name = r.name; c.type = r.type; c.date = r.date; c.count = 1; c.acc = r.acc;
            return c;
        }

        private boolean typeOk(Rec r) {
            boolean missed = r.type == CallLog.Calls.MISSED_TYPE || r.type == CallLog.Calls.REJECTED_TYPE || r.type == CallLog.Calls.BLOCKED_TYPE;
            switch (typeFilter) {
                case 1: return missed;
                case 2: return r.type == CallLog.Calls.INCOMING_TYPE || r.type == CallLog.Calls.ANSWERED_EXTERNALLY_TYPE;
                case 3: return r.type == CallLog.Calls.OUTGOING_TYPE;
                default: return true;
            }
        }

        void filter() {
            boolean merge = sp.getBoolean("mergeLog", true);
            long from = Long.MIN_VALUE, to = Long.MAX_VALUE;
            long today = dayStart(System.currentTimeMillis());
            switch (dateMode) {
                case 1: from = today; to = addDays(today, 1); break;
                case 2: from = addDays(today, -1); to = today; break;
                case 3: from = addDays(today, -6); to = addDays(today, 1); break;
                case 4: from = customDay; to = addDays(customDay, 1); break;
            }
            // A sentence in the search box is read as words: a day, and a person.
            PlainSearch plain = PlainSearch.parse(searchQ);
            if (plain.day != null) { from = plain.day[0]; to = plain.day[1]; }
            openRow = null;   // the rows are rebuilt, so the one that was open is gone with them
            List<Rec> out = new ArrayList<>();
            Map<String, Rec> idx = new HashMap<>();
            Rec prev = null;
            for (Rec r : all) {
                if (r.date < from || r.date >= to || !typeOk(r)) continue;
                if (!plain.narrows() && !matchRecent(r)) continue;
                if (plain.narrows() && !plain.whoOk(r.name, r.number)) continue;
                if (Private.hidden(DialerActivity.this, r.number)) continue;   // kept out of every list
                if (merge) {
                    // same number on the SAME day = one row; other days stay separate
                    String k = G.key(r.number);
                    if (k.isEmpty()) k = "#" + r.number;
                    k += "|" + dayStart(r.date);
                    Rec g = idx.get(k);
                    if (g != null) {
                        // Only a row that really repeats is copied: the other rows are handed to
                        // the list as they are, so a filter pass no longer builds one object per
                        // call in the log.
                        int at = out.indexOf(g);
                        Rec c2 = copy(g);
                        c2.count = g.count + 1;
                        idx.put(k, c2);
                        out.set(at, c2);
                        continue;
                    }
                    idx.put(k, r);
                    out.add(r);
                } else {
                    if (prev != null && prev.number.equals(r.number) && prev.type == r.type) {
                        Rec g = out.get(out.size() - 1);
                        Rec c2 = copy(g);
                        c2.count = g.count + 1;
                        out.set(out.size() - 1, c2);
                        prev = c2;
                        continue;
                    }
                    out.add(r);
                    prev = r;
                }
            }
            // Searching from the log reaches the address book too: a name he never called still
            // shows, so he never has to switch tabs and type it a second time.
            String q = plain.narrows() ? plain.person() : (searchQ == null ? "" : searchQ.trim());
            if (!q.isEmpty() && ContactsCache.loaded) {
                java.util.Set<String> called = new java.util.HashSet<>();
                for (Rec r : all) called.add(G.key(r.number));
                for (ContactsCache.C c : contactHits(q)) {
                    String k = G.key(c.number);
                    if (k.isEmpty() || called.contains(k)) continue;
                    if (Private.hidden(DialerActivity.this, c.number)) continue;
                    Rec r = new Rec();
                    r.number = c.number; r.name = c.name; r.photo = c.photo; r.id = c.id;
                    r.digits = c.digits; r.key = k; r.type = TYPE_CONTACT; r.date = 0;
                    out.add(r);
                }
            }
            // Days are told apart: today, yesterday, then the weekday with its date. A search that
            // names a person keeps a flat list, because there the day is not what he is looking for.
            boolean group = !plain.narrows() && (searchQ == null || searchQ.trim().isEmpty());
            if (group) {
                List<Rec> withHeads = new ArrayList<>();
                long last = Long.MIN_VALUE;
                for (Rec r : out) {
                    if (r.type != TYPE_CONTACT) {
                        long d = dayStart(r.date);
                        if (d != last) {
                            Rec hd = new Rec();
                            hd.type = TYPE_DAY;
                            hd.date = d;
                            hd.name = dayLabel(d);
                            withHeads.add(hd);
                            last = d;
                        }
                    }
                    withHeads.add(r);
                }
                out = withHeads;
            }
            data = out;
            notifyDataSetChanged();

            if (recEmpty != null) {
                boolean problem = logProblem != null && out.isEmpty();
                boolean searching = searchQ != null && !searchQ.trim().isEmpty();
                boolean reading = !logLoaded && out.isEmpty() && (searchQ == null || searchQ.trim().isEmpty());
                recEmpty.setText(problem ? logProblem
                        : searching ? com.r3.common.Loc.t("No results")
                        : dateMode != 0 || typeFilter != 0 ? com.r3.common.Loc.t("No calls match this filter") : com.r3.common.Loc.t("No calls"));
                recEmpty.setVisibility(out.isEmpty() && !reading ? View.VISIBLE : View.GONE);
                recEmpty.setOnClickListener(problem ? v -> openAppPermissions() : null);
            }
        }

        @Override public int getCount() { return data.size(); }
        @Override public Object getItem(int i) { return data.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public int getViewTypeCount() { return 2; }
        @Override public int getItemViewType(int i) { return data.get(i).type == TYPE_DAY ? 1 : 0; }

        @Override public View getView(int i, View cv, ViewGroup p) {
            Rec r = data.get(i);
            if (r.type == TYPE_DAY) {
                TextView t;
                if (cv instanceof TextView) t = (TextView) cv;
                else {
                    t = G.tv(DialerActivity.this, "", 13, G.pageInk(DialerActivity.this, 0xFFFFFFFF));
                    t.setSingleLine(true);
                    t.setPadding(dp(10), dp(14), dp(10), dp(6));
                }
                t.setText(r.name);
                return t;
            }
            RowH h;
            if (cv == null) {
                h = newRow(true);
                cv = h.sw;
                final RowH fh = h;
                h.row.setOnClickListener(v -> {
                    Rec rr = (Rec) fh.row.getTag();
                    if (rr == null) return;
                    // A private row asks for the secret before anything else happens on it.
                    if (Private.masked(DialerActivity.this, rr.number)) {
                        startActivity(new Intent(DialerActivity.this, PrivateActivity.class));
                        return;
                    }
                    // A contact with no call behind it has nothing to open: the tap keeps its old meaning.
                    if (rr.type == TYPE_CONTACT) { tap(rr.number, rr.name, rr.id, rr.photo); return; }
                    // Glass rows have no call button: the row places the call, the info button opens it.
                    if (T.mode(DialerActivity.this) == 0) { Dial.call(DialerActivity.this, rr.number); return; }
                    openRow = openRow == rr ? null : rr;
                    refreshRecents();
                });
                h.row.setOnLongClickListener(v -> { Rec rr = (Rec) fh.row.getTag(); numberMenu(rr.number, rr.name, rr.id, rr.photo, true); return true; });
                h.call.setOnClickListener(v -> {
                    Rec rr = (Rec) fh.row.getTag();
                    if (rr == null) return;
                    if (T.mode(DialerActivity.this) == 0) {   // the info button opens the row
                        openRow = openRow == rr ? null : rr;
                        refreshRecents();
                        return;
                    }
                    Dial.call(DialerActivity.this, rr.number);
                });
                // The photo is the person: a tap on it opens their page instead of opening the row.
                h.av.setOnClickListener(v -> {
                    Rec rr = (Rec) fh.row.getTag();
                    openProfile(rr.number, rr.name, rr.id, rr.photo);
                });
            } else h = (RowH) cv.getTag();
            ContactsCache.C c = ContactsCache.find(r.number);
            if (c != null) { r.name = c.name; r.photo = c.photo; r.id = c.id; }
            h.row.setTag(r);
            // A private number keeps its place and its shape in the log, and says nothing about who
            // called: no name, no number, no photo, and the same colours as every other row.
            final boolean priv = Private.masked(DialerActivity.this, r.number);
            boolean missed = r.type == CallLog.Calls.MISSED_TYPE || r.type == CallLog.Calls.REJECTED_TYPE || r.type == CallLog.Calls.BLOCKED_TYPE;
            final boolean vip = Vip.has(DialerActivity.this, r.number);
            h.av.setVip(vip);
            if (priv) {
                // A neutral coin with a lock on it: no letter, no photo, and not a colour of its own.
                h.av.setCoin(0xFFE9EDF2, R.drawable.ic_shield, 0xFF6B7280);
            } else {
                h.av.bind(r.name, r.photo, r.number);
            }
            if (!priv) h.av.setRelation(Relations.of(DialerActivity.this, r.id, r.number));
            if (r.type == TYPE_SCHEDULED) h.av.setBadge(R.drawable.ic_clock, SCHEDULED_COLOR);
            else if (missed) h.av.setBadge(R.drawable.ic_missed, 0xFFFF453A);
            else if (r.type == CallLog.Calls.OUTGOING_TYPE) h.av.setBadge(R.drawable.ic_out, T.accent(DialerActivity.this));
            else h.av.setBadge(R.drawable.ic_in, G.callGreen(DialerActivity.this));
            // A name that is only spaces is a blank row, not a name: fall back to the number.
            String shown = r.name == null ? "" : r.name.trim();
            if (shown.isEmpty()) shown = r.number == null ? "" : r.number.trim();
            if (shown.isEmpty()) shown = com.r3.common.Loc.t("Unknown");
            if (priv) shown = com.r3.common.Loc.t("Private Number");
            // A VIP row is gold as a whole: the card, the name and the line under it. Glass rows stay
            // flat, so there the colour is a wash behind the row instead of a card.
            h.row.setBackground(rowBg(vip, missed));
            // The hairline that separates flat glass rows sits on the row's last pixels and was
            // covering the bottom of the coloured border. A row with its own border keeps no
            // hairline: the border is the edge.
            if (T.mode(DialerActivity.this) == 0 && h.row instanceof android.view.ViewGroup) {
                // The hairline lives inside the row card. A tinted row does not want one at all: it
                // is given no height, so nothing of it is laid out or drawn - hiding it was not
                // enough, the strip still showed under the border.
                android.view.ViewGroup card = (android.view.ViewGroup) h.row;
                for (int ci = 0; ci < card.getChildCount(); ci++) {
                    View child = card.getChildAt(ci);
                    if (!"row:rule".equals(child.getTag())) continue;
                    android.view.ViewGroup.LayoutParams lp = child.getLayoutParams();
                    lp.height = (vip || missed) ? 0 : Math.max(1, dp(1));
                    child.setLayoutParams(lp);
                    child.setVisibility(View.VISIBLE);
                }
            }
            h.nm.setText(Vip.name(DialerActivity.this, shown + (r.count > 1 ? "  (" + r.count + ")" : ""),
                    r.number, !Vip.lightSurface(DialerActivity.this)));
            // The colour comes from the theme's own ink, never a fixed white: on the calm page a
            // fixed white name was invisible on the white row. Missed keeps a red that reads on both.
            h.nm.setTextColor(RowSkin.nameInk(DialerActivity.this, vip, missed));
            h.panel.setVisibility(r == openRow ? View.VISIBLE : View.GONE);
            if (r == openRow) fillExpand(h.panel, r, vip, missed);
            if (r.type == TYPE_CONTACT) {
                // No call behind this row: the number, no time, no line, no call badge.
                h.av.setBadge(0, 0);
                h.sub.setText(shown.equals(r.number) ? com.r3.common.Loc.t("Contact") : com.r3.common.Numbers.show(r.number));
                h.sub.setTextColor(G.pageInk(DialerActivity.this, 0xCCFFFFFF));
                h.when.setText("");
                // No call of its own, but the line he last reached this person on is still worth
                // saying: the row is otherwise the only one on the page without a line.
                showSim(h.sim, lastSim(r.number));
                configSwipe(h, r.number);
                return cv;
            }
            String kind = r.type == TYPE_SCHEDULED ? com.r3.common.Loc.t("Scheduled")
                    : r.type == CallLog.Calls.OUTGOING_TYPE ? com.r3.common.Loc.t("Outgoing")
                    : missed ? com.r3.common.Loc.t("Missed") : com.r3.common.Loc.t("Incoming");
            String why = DisconnectReasons.recall(DialerActivity.this, r.number, r.date);
            h.sub.setText(priv ? kind : rowSubtitle(shown, r.number, sp.getBoolean("hideNumbers", false), kind,
                    null, why, r.count));
            h.sub.setTextColor(RowSkin.subInk(DialerActivity.this, vip, missed));
            h.when.setText(r.type == TYPE_SCHEDULED ? whenFull(r.date) : when(r.date));
            h.rep.setVisibility(frequentKeys.contains(G.key(r.number)) ? View.VISIBLE : View.GONE);
            // A missed call, or a number that is not in the address book: those are the two cases
            // where writing on WhatsApp is the thing you actually want to do next.
            boolean unknown = !priv && ContactsCache.find(r.number) == null;
            boolean wa = missed || unknown;
            h.wa.setVisibility(wa ? View.VISIBLE : View.GONE);
            if (wa) h.wa.setOnClickListener(v -> Dial.whatsapp(DialerActivity.this, r.number));
            h.when.setTextColor(RowSkin.subInk(DialerActivity.this, vip, missed));
            // Which line the call used, right beside the time: "SIM 1" on a small chip. Every call
            // row carries it, on a phone with a single line as well, so the column is never missing.
            showSim(h.sim, SimLines.line(DialerActivity.this, r.acc));
            h.star.setVisibility(View.GONE);
            configSwipe(h, r.number);
            return cv;
        }
    }

    // ---------------- contacts ----------------
    private View buildContacts() {
        ContactsCache.prefill(this);   // the people from the last read, before the phone is asked
        // (search box is built below)
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        csearch = com.r3.common.Loc.edit(this);
        csearch.setHint(com.r3.common.Loc.t("Search calls and contacts"));
        csearch.setHintTextColor(G.pageInk(this, 0xCCFFFFFF));
        csearch.setTextColor(G.pageInk(this, 0xFFFFFFFF));
        csearch.setSingleLine(true);
        csearch.setTextSize(15);
        csearch.setPadding(dp(44), dp(9), dp(46), dp(9));
        csearch.setBackground(T.card(this, 22));
        csearch.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
            public void onTextChanged(CharSequence s, int a, int b2, int c) { setSearch(s.toString()); }
            public void afterTextChanged(Editable e) {}
        });
        FrameLayout sf = new FrameLayout(this);
        sf.addView(csearch, new FrameLayout.LayoutParams(-1, -2));
        ImageView si = T.icon(this, R.drawable.ic_search, 20, ink(0xCCFFFFFF));
        FrameLayout.LayoutParams sil = new FrameLayout.LayoutParams(dp(20), dp(20), Gravity.CENTER_VERTICAL);
        sil.leftMargin = dp(14);
        sf.addView(si, sil);
        View csX = T.badge(this, R.drawable.ic_close, 32, 15, G.round(this, 16, 0x33FFFFFF), ink(0xFFFFFFFF));
        FrameLayout.LayoutParams cxl = new FrameLayout.LayoutParams(dp(32), dp(32), Gravity.CENTER_VERTICAL | Gravity.END);
        cxl.rightMargin = dp(6);
        csX.setVisibility(View.GONE);
        csX.setOnClickListener(v -> csearch.setText(""));
        csearch.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b2, int c) {}
            public void onTextChanged(CharSequence s, int a, int b2, int c) { csX.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE); }
            public void afterTextChanged(Editable e) {}
        });
        sf.addView(csX, cxl);
        top.addView(sf, new LinearLayout.LayoutParams(0, -2, 1f));
        View add = T.badge(this, R.drawable.ic_person_add, 42, 20, T.card(this, 21), ink(0xFFFFFFFF));
        ((LinearLayout.LayoutParams) add.getLayoutParams()).leftMargin = dp(8);
        add.setOnClickListener(v -> startActivity(new Intent(this, ContactEditActivity.class)));
        top.addView(add);
        LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-1, -2);
        tl.setMargins(dp(16), dp(2), dp(16), dp(6));
        box.addView(top, tl);

        FrameLayout f = new FrameLayout(this);
        contactsList = new ListView(this);
        contactsList.setDivider(null);
        contactsList.setSelector(android.R.color.transparent);
        contactsList.setVerticalScrollBarEnabled(false);
        contactsList.setFastScrollEnabled(true);
        // The rows stop at the bar: the bottom padding is the bar's own room, and letting the list
        // draw into it put a row under the tabs and a sliver of one below them.
        contactsList.setClipToPadding(false);   // the bottom padding is room for the tab bar: clipped, the last row slides under it
        contactsList.setPadding(dp(14), dp(2), dp(14), dp(10) + barExtraPad());
        contactsList.setAdapter(ca);
        f.addView(contactsList);
        contEmpty = G.tv(this, com.r3.common.Loc.t("Loading contacts\u2026"), 15, ink(0xB3FFFFFF));
        contEmpty.setGravity(Gravity.CENTER);
        f.addView(contEmpty, new FrameLayout.LayoutParams(-1, -1));
        // A fresh install has no copy to draw from: grey rows say "people are coming" without
        // saying "loading", and they are gone the moment the real list arrives.
        LinearLayout skel = new LinearLayout(this);
        skel.setOrientation(LinearLayout.VERTICAL);
        skel.setPadding(dp(14), dp(4), dp(14), 0);
        for (int i = 0; i < 7; i++) skel.addView(skeletonRow());
        skel.setVisibility(View.GONE);
        f.addView(skel, new FrameLayout.LayoutParams(-1, -1));
        contSkeleton = skel;
        box.addView(f, new LinearLayout.LayoutParams(-1, 0, 1f));
        return box;
    }

    /** One grey row of the skeleton: a circle and two bars, no words. */
    private View skeletonRow() {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(4), dp(11), dp(4), dp(11));
        View coin = new View(this);
        coin.setBackground(G.round(this, 22, ink(0x1FFFFFFF)));
        r.addView(coin, new LinearLayout.LayoutParams(dp(44), dp(44)));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
        clp.leftMargin = dp(12);
        View bar1 = new View(this);
        bar1.setBackground(G.round(this, 6, ink(0x1FFFFFFF)));
        col.addView(bar1, new LinearLayout.LayoutParams(dp(120), dp(12)));
        View bar2 = new View(this);
        bar2.setBackground(G.round(this, 6, ink(0x14FFFFFF)));
        LinearLayout.LayoutParams b2 = new LinearLayout.LayoutParams(dp(78), dp(10));
        b2.topMargin = dp(7);
        col.addView(bar2, b2);
        r.addView(col, clp);
        return r;
    }

    private class ContAdapter extends BaseAdapter {
        List<ContactsCache.C> data = new ArrayList<>();
        final java.util.Map<Long, Integer> numCount = new java.util.HashMap<>();

        void filter(String q) {
            q = q.trim().toLowerCase();
            boolean letters = false;
            for (char ch : q.toCharArray()) if (Character.isLetter(ch)) { letters = true; break; }
            String dq = ContactsCache.digits(q);
            List<ContactsCache.C> starts = new ArrayList<>(), inside = new ArrayList<>();
            for (ContactsCache.C c : ContactsCache.all) {
                if (Private.hidden(DialerActivity.this, c.number)) continue;
                if (q.isEmpty()) { inside.add(c); continue; }
                if (letters) {
                    String n = c.name.toLowerCase();
                    if (n.startsWith(q)) starts.add(c);
                    else if (n.contains(q)) inside.add(c);
                } else if (!dq.isEmpty() && c.digits.contains(dq)) inside.add(c);
            }
            List<ContactsCache.C> out = new ArrayList<>();
            addFavFirst(out, starts);
            addFavFirst(out, inside);
            // one row per person: the first number is shown, the others are counted
            numCount.clear();
            for (ContactsCache.C c : out) numCount.put(c.id, numCount.containsKey(c.id) ? numCount.get(c.id) + 1 : 1);
            List<ContactsCache.C> once = new ArrayList<>();
            java.util.Set<Long> seen = new java.util.HashSet<>();
            for (ContactsCache.C c : out) if (seen.add(c.id)) once.add(c);
            data = once;
            notifyDataSetChanged();
            if (contactsList != null) contactsList.setSelection(0);
            if (contEmpty != null) {
                boolean firstRead = !ContactsCache.loaded && data.isEmpty();
                if (contSkeleton != null) contSkeleton.setVisibility(firstRead ? View.VISIBLE : View.GONE);
                contEmpty.setText(ContactsCache.loaded ? com.r3.common.Loc.t("No contacts") : com.r3.common.Loc.t("Loading contacts\u2026"));
                contEmpty.setVisibility(data.isEmpty() && !firstRead ? View.VISIBLE : View.GONE);
            }
        }

        private void addFavFirst(List<ContactsCache.C> out, List<ContactsCache.C> src) {
            for (ContactsCache.C c : src) if (c.starred) out.add(c);
            for (ContactsCache.C c : src) if (!c.starred) out.add(c);
        }

        @Override public int getCount() { return data.size(); }
        @Override public Object getItem(int i) { return data.get(i); }
        @Override public long getItemId(int i) { return i; }
        @Override public View getView(int i, View cv, ViewGroup p) {
            RowH h;
            if (cv == null) {
                h = newRow(false);
                cv = h.sw;
                final RowH fh = h;
                h.row.setOnClickListener(v -> { ContactsCache.C c = (ContactsCache.C) fh.row.getTag(); tap(c.number, c.name, c.id, c.photo); });
                h.row.setOnLongClickListener(v -> { ContactsCache.C c = (ContactsCache.C) fh.row.getTag(); numberMenu(c.number, c.name, c.id, c.photo, false); return true; });
                h.call.setOnClickListener(v -> Dial.call(DialerActivity.this, ((ContactsCache.C) fh.row.getTag()).number));
                h.av.setOnClickListener(v -> {
                    ContactsCache.C c = (ContactsCache.C) fh.row.getTag();
                    openProfile(c.number, c.name, c.id, c.photo);
                });
            } else h = (RowH) cv.getTag();
            ContactsCache.C c = data.get(i);
            h.row.setTag(c);
            final boolean cvip = Vip.has(DialerActivity.this, c.number);
            h.av.setVip(cvip);
            h.av.bind(c.name, c.photo, c.number);
            h.av.setRelation(Relations.of(DialerActivity.this, c.id, c.number));
            h.av.setBadge(0, 0);
            h.row.setBackground(RowSkin.card(DialerActivity.this, cvip, false, 20));
            h.nm.setText(Vip.name(DialerActivity.this, c.name, c.number, !Vip.lightSurface(DialerActivity.this)));
            h.nm.setTextColor(RowSkin.nameInk(DialerActivity.this, cvip, false));
            int extra = numCount.containsKey(c.id) ? numCount.get(c.id) - 1 : 0;
            h.sub.setText(com.r3.common.Numbers.show(c.number) + (extra > 0 ? "  \u2022  +" + extra + " " + com.r3.common.Loc.t("more") : ""));
            h.sub.setTextColor(RowSkin.subInk(DialerActivity.this, cvip, false));
            h.star.setVisibility(c.starred ? View.VISIBLE : View.GONE);
            showSim(h.sim, lastSim(c.number));
            configSwipe(h, c.number);
            return cv;
        }
    }

    // ---------------- default dialer / results ----------------
    private void askDefault() {
        try {
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                startActivityForResult(getSystemService(RoleManager.class).createRequestRoleIntent(RoleManager.ROLE_DIALER), 5);
            } else {
                startActivityForResult(new Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                        .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, getPackageName()), 5);
            }
        } catch (Exception e) { Toast.makeText(this, com.r3.common.Loc.t("Unavailable"), Toast.LENGTH_SHORT).show(); }
    }

    @Override protected void onActivityResult(int rc, int res, Intent d) {
        super.onActivityResult(rc, res, d);
        if (AppLock.onResult(this, rc, res)) return;
        if (blockedMode) return;
        showBanner(!isDefault());
        if (rc == Tones.REQUEST) { Tones.onResult(this, pendingTone, res, d); return; }
        if (rc == 7 && res == RESULT_OK && d != null && d.getData() != null && pendingSpeed > 0) {
            Cursor c = null;
            try {
                c = getContentResolver().query(d.getData(), new String[]{ContactsContract.CommonDataKinds.Phone.NUMBER}, null, null, null);
                if (c != null && c.moveToFirst()) {
                    sp.edit().putString("speed_" + pendingSpeed, c.getString(0)).apply();
                    Toast.makeText(this, com.r3.common.Loc.t("Key ") + pendingSpeed + com.r3.common.Loc.t(" assigned"), Toast.LENGTH_SHORT).show();
                }
            } catch (Exception ignored) {
            } finally { if (c != null) c.close(); }
        }
    }

    /** Installed build number, the only thing a release is compared against. */
    private int installedCode() {
        try { return (int) getPackageManager().getPackageInfo(getPackageName(), 0).getLongVersionCode(); }
        catch (Exception e) { return BuildConfig.VERSION_CODE; }
    }

    /** The admin's announcement, shown once per announcement id. Update notices only when a newer build really exists. */
    private boolean announceStillRelevant(com.r3.common.Config c) {
        if (BuildConfig.STORE_BUILD) return c.announceId == null || !c.announceId.startsWith("upd");   // a store build never points at an APK
        if (c.announceId != null && c.announceId.startsWith("upd")) return c.hasRealRelease(installedCode());
        return true;
    }

    private void maybeShowAnnounce() {
        if (isFinishing()) return;
        com.r3.common.Config c = com.r3.common.Config.cached(this);
        if (!c.hasAnnounce()) return;
        if (!announceStillRelevant(c)) return;
        String key = c.announceId == null || c.announceId.isEmpty() ? c.announceTitle : c.announceId;
        if (key.equals(T.sp(this).getString("announceSeen", ""))) return;
        final String k = key;
        android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(this)
                .setTitle(c.announceTitle)
                .setMessage(c.announceBody == null ? "" : c.announceBody)
                .setPositiveButton(com.r3.common.Loc.t("OK"), (d, w) -> T.sp(this).edit().putString("announceSeen", k).apply());
        if (c.announceLink != null && !c.announceLink.isEmpty()) {
            b.setNeutralButton(com.r3.common.Loc.t("Open link"), (d, w) -> {
                T.sp(this).edit().putString("announceSeen", k).apply();
                try { startActivity(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(c.announceLink))); } catch (Exception ignored) {}
            });
        }
        b.show();
    }

    // ---------------------------------------------------------------- startup safety net
    /** Shows the failure on screen and saves it, so a launch crash is diagnosable without a cable. */
    private void showStartupError(Throwable t) {
        String stack = android.util.Log.getStackTraceString(t);
        try {
            java.io.FileOutputStream fos = new java.io.FileOutputStream(new java.io.File(getFilesDir(), "last-crash.txt"));
            fos.write((t.toString() + "\n" + stack).getBytes("UTF-8"));
            fos.close();
        } catch (Throwable ignored) {}
        android.util.Log.e("3R", "startup failed", t);
        try {
            TextView tv = new TextView(this);
            tv.setText("3R Phone could not start\n\n" + stack);
            tv.setTextSize(11);
            tv.setTextColor(0xFF111111);
            tv.setBackgroundColor(0xFFFFFFFF);
            tv.setTextIsSelectable(true);
            tv.setPadding(24, 48, 24, 24);
            android.widget.ScrollView sv = new android.widget.ScrollView(this);
            sv.addView(tv);
            setContentView(sv);
        } catch (Throwable ignored) {}
    }
}
