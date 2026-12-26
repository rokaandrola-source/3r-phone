package com.r3.phone;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.ArrayList;
import java.util.List;

/**
 * The first-run tour: the app's own screens, dimmed, with the element being explained lit up, a card
 * that says what it is and how to use it, a step counter, Skip and Next.
 *
 * The steps are one ordered list across screens. A screen shows the steps that belong to it, and Next
 * at the last one opens the next screen, so the tour walks the whole app in the order a person would.
 * The call-only features (merge, two calls, hold, notes) cannot be shown on a screen without a real
 * call, so they end the tour as pictures.
 */
public final class Tour {

    static final String KEY_STEP = "tourStep";     // index of the step to show; -1 not started
    static final String KEY_DONE = "tourDone";     // true once finished or skipped

    static final String HOME = "home", SETTINGS = "settings", RELATIONS = "relations",
            CALLSCREEN = "callscreen", SUPPORTERS = "supporters", FEEDBACK = "feedback",
            ABOUT = "about", PICTURES = "pictures";

    /** One step: the screen it lives on, what to light up, and the words in English (translated by Loc). */
    static final class Step {
        final String screen, target, title, body;
        final int tab;   // which tab to open on the home screen first, -1 leaves it alone

        Step(String screen, String target, int tab, String title, String body) {
            this.screen = screen; this.target = target; this.tab = tab;
            this.title = title; this.body = body;
        }
    }

    static final List<Step> STEPS = new ArrayList<>();

    /** The picture cards that end the tour. The counter runs 1..(steps + pictures) with one total. */
    static final int PICTURE_COUNT = 6;

    static int total() { return STEPS.size() + PICTURE_COUNT; }

    static {
        STEPS.add(new Step(HOME, "", -1, "Welcome to 3R Phone",
                "Tap Next to walk the app screen by screen, and Skip to leave at any time. Start it again from Settings whenever you want."));
        STEPS.add(new Step(HOME, "tag:tour:tabs", 0, "Three tabs",
                "Tap the tab you need at the bottom: Keypad to dial, Recents for your calls, Contacts for people. Choose in Settings which tab the app opens on."));
        STEPS.add(new Step(HOME, "tag:tour:keypad", 0, "Type a name, not just a number",
                "Type on the keypad to find a name by its letters, not only the number. Tap Paste to drop in a number you copied. Hold a key from 1 to 9 to call the favourite you assigned to it."));
        STEPS.add(new Step(HOME, "tag:tour:body", 1, "Recents, one line per day",
                "Tap a filter to see missed, incoming or outgoing, and tap a day or a date to narrow the list. Type in the search box to find any call. Repeated calls to the same person on the same day sit on one line with a count."));
        STEPS.add(new Step(HOME, "tag:tour:body", 1, "Which SIM made the call",
                "Look beside the time on every row: a small SIM chip carries the number of the line the call used, incoming or outgoing, without opening anything. Tap the row to see the time, the length and the line, then tap the green button to call back. Turn the chip off in Settings under Call."));
        STEPS.add(new Step(HOME, "firstrow", 1, "Swipe a call in the list",
                "Swipe a row to the right to call the number, and to the left to send it a message. A short swipe springs back. To swap the two directions, open Settings then Dialing."));
        STEPS.add(new Step(HOME, "tag:tour:body", 2, "Swipe, or tap for the profile",
                "Swipe a name to call it or to message it, and tap it to open the profile. Use the search box at the top to jump straight to a person."));
        STEPS.add(new Step(HOME, "tag:tour:gear", -1, "Settings",
                "Tap the gear to open the settings, and the gold star to see Top Supporters."));
        STEPS.add(new Step(SETTINGS, "text:Appearance", -1, "The look",
                "Pick a theme, then a background or your own photo, and drag the blur slider to soften it. Tap a colour to change the accent, and use Display size and Text size to make every screen bigger."));
        STEPS.add(new Step(SETTINGS, "text:Language", -1, "Three languages",
                "Tap English, فصحى or مصري: the app switches at once, right to left for Arabic. Pick the one you read best, and this tour follows it."));
        STEPS.add(new Step(SETTINGS, "text:Hide phone numbers", -1, "Hide the numbers",
                "Turn this on to hide numbers from the call screen and from the history: you see the name and the photo only. Turn it off to bring the numbers back. A number that is not saved still shows, so you know who is calling."));
        STEPS.add(new Step(SETTINGS, "text:Incoming call style", -1, "How a call arrives",
                "Choose Auto to let the phone decide, Pop-up to always get the small card, or Full screen to always get the whole screen."));
        STEPS.add(new Step(SETTINGS, "text:Floating answer buttons (hold to move them)", -1, "Answer with one finger",
                "Choose Right or Left to put the green and red buttons under your thumb. Hold the side you picked and drag it anywhere on the screen; it stays there for the next call."));
        STEPS.add(new Step(SETTINGS, "text:Floating call bubble (tap to return)", -1, "The floating circle",
                "Turn this on, then while you are in a call drag the small circle anywhere on the screen and tap it to come back to the call. Turn it off to keep the call as a normal notification."));
        STEPS.add(new Step(SETTINGS, "text:Let the ringer work when someone calls twice", -1, "The second ring",
                "Allow the Do Not Disturb access on this page, then leave this on: when someone calls twice on a silent phone, the second call rings out loud so you do not miss it."));
        STEPS.add(new Step(SETTINGS, "text:Relations & effects", -1, "Relations and effects",
                "Open Relations and effects, pick a relation, and give it a colour, an effect and a photo frame. Then set who is who from each person's profile."));
        STEPS.add(new Step(SETTINGS, "text:Call screen", -1, "The call screen",
                "Tap Call screen to choose the buttons that appear during a call, their order, and the layout."));
        STEPS.add(new Step(SETTINGS, "text:Top Supporters", -1, "Top Supporters",
                "Tap Top Supporters to see who backs the app. Tap Copy next to InstaPay or Vodafone Cash to take the number."));
        STEPS.add(new Step(SETTINGS, "text:Suggestion or complaint", -1, "Suggestion or complaint",
                "Tap Suggestion or complaint, pick the kind, write your message, add your number if you want an answer, and add a picture if it helps."));
        STEPS.add(new Step(SETTINGS, "text:Check for updates", -1, "Updates",
                "Tap Check for updates to look for a new version now. The app also checks by itself and offers the update with one tap."));
        // ---- the appearance and call-screen switches, one by one ----
        STEPS.add(new Step(SETTINGS, "text:Theme", -1, "Theme",
                "Tap Glass, Dark, Black or Calm: the screen changes at once. Glass shows your phone wallpaper behind the cards, Dark covers it with a dark page, and Calm is a quiet off-white page."));
        STEPS.add(new Step(SETTINGS, "text:Display size", -1, "Display size",
                "Tap Small, Default or Large to change how big everything is on every screen."));
        STEPS.add(new Step(SETTINGS, "text:Text size", -1, "Text size",
                "Tap Small, Default, Large or Extra large to change the size of the words only, and the buttons stay as they are."));
        STEPS.add(new Step(SETTINGS, "text:Background", -1, "Background",
                "Tap one of the four backgrounds, or My photo, and the call screen changes behind you."));
        STEPS.add(new Step(SETTINGS, "text:Choose my own background photo", -1, "Choose my own background photo",
                "Tap here, pick a picture from your phone, and it becomes the background of the call screen."));
        STEPS.add(new Step(SETTINGS, "textstart:Background blur", -1, "Background blur",
                "Drag the slider until your picture is soft enough behind the buttons, so the names and the numbers stay easy to read."));
        STEPS.add(new Step(SETTINGS, "text:Accent colour", -1, "Accent colour",
                "Tap a colour to change the accent everywhere: the buttons, the switches and the highlights."));
        STEPS.add(new Step(SETTINGS, "text:Contact photo on incoming calls", -1, "Contact photo on incoming calls",
                "Turn this off if you do not want the photo to appear when someone calls you."));
        STEPS.add(new Step(SETTINGS, "text:Blur the photo", -1, "Blur the photo",
                "Turn this on to soften the photo behind the name during a call."));
        STEPS.add(new Step(SETTINGS, "text:Vibrate when the call connects", -1, "Vibrate when the call connects",
                "Leave this on and the phone gives one short vibration the moment the other side answers."));
        STEPS.add(new Step(SETTINGS, "text:Turn screen off at your ear", -1, "Turn screen off at your ear",
                "Leave this on and the screen goes dark when you hold the phone to your ear during a call."));
        STEPS.add(new Step(SETTINGS, "text:Open the app on", -1, "Open the app on",
                "Choose the tab the app opens on: Recents, Keypad or Contacts."));
        STEPS.add(new Step(SETTINGS, "text:Tapping a person", -1, "Tapping a person",
                "Choose whether tapping a name opens the profile or calls straight away."));
        STEPS.add(new Step(SETTINGS, "text:Swipe a name to the right", -1, "Swipe a name to the right",
                "Choose what a right swipe does: call the person, or open a message to them."));
        STEPS.add(new Step(SETTINGS, "text:Merge repeated numbers (per day)", -1, "Merge repeated numbers (per day)",
                "Leave this on to fold repeated calls with the same person into one line for each day."));
        STEPS.add(new Step(SETTINGS, "text:Ask which SIM for every call", -1, "Ask which SIM for every call",
                "Turn this on and the phone asks which SIM before each new call. Leave it off and the last used SIM is used."));
        STEPS.add(new Step(SETTINGS, "text:Default Phone app", -1, "Default Phone app",
                "Tap here to make 3R Phone the phone app of your device, so calls open in it."));
        STEPS.add(new Step(SETTINGS, "text:Send anonymous usage count", -1, "Send anonymous usage count",
                "Turn this off to stop the anonymous count of how often the app is opened."));
        STEPS.add(new Step(RELATIONS, "", -1, "A relation, in detail",
                "Pick a relation, tap a colour, an effect and a frame to see the result, then tap Save. To set a person's relation, open their profile and tap Relation."));
        STEPS.add(new Step(CALLSCREEN, "first", -1, "The call screen, your way",
                "Look at the picture: it is exactly what a call will look like. Turn buttons on or off below it, drag a row by its handle to reorder, and choose one row or two."));
        STEPS.add(new Step(CALLSCREEN, "text:Edit buttons", -1, "Choosing the buttons",
                "Switch off any button you never use, and drag the handle to put the ones you use first. With more than four buttons the deck becomes two rows."));
        STEPS.add(new Step(SUPPORTERS, "", -1, "Supporting the app",
                "Tap Copy to take the number, then send the support from your own bank app. Nothing is charged inside the app."));
        STEPS.add(new Step(FEEDBACK, "", -1, "Suggestion or complaint, step by step",
                "Pick Suggestion, Complaint or Question, write up to 1000 characters, add your number only if you want a reply, then tap Add a picture to choose one from the phone. Tap Send, and the confirmation says what happens next."));
        STEPS.add(new Step(ABOUT, "", -1, "About and the developer",
                "Tap Call, WhatsApp, Copy or Share to reach the developer or pass the app on, and tap Check for updates to get the newest version."));
        STEPS.add(new Step(PICTURES, "", -1, "What a real call adds",
                "Tap Next to see six things you do inside a real call: merge, two calls, hold, a new call, notes and a message, and auto redial."));
    }

    private Tour() {}

    // ---------------- state ----------------

    static int step(Context c) {
        return c.getSharedPreferences("phone", 0).getInt(KEY_STEP, -1);
    }

    static boolean done(Context c) {
        return c.getSharedPreferences("phone", 0).getBoolean(KEY_DONE, false);
    }

    /** True while a tour is waiting to be shown or is on screen. */
    public static boolean active(Context c) {
        int i = step(c);
        return !done(c) && i >= 0 && i < STEPS.size();
    }

    /** Starts the tour from the beginning. Called on first run, and from Settings to see it again. */
    public static void start(Context c) {
        c.getSharedPreferences("phone", 0).edit().putInt(KEY_STEP, 0).putBoolean(KEY_DONE, false).apply();
    }

    static void save(Context c, int i) {
        c.getSharedPreferences("phone", 0).edit().putInt(KEY_STEP, i).apply();
    }

    static void finish(Context c) {
        c.getSharedPreferences("phone", 0).edit().putInt(KEY_STEP, STEPS.size()).putBoolean(KEY_DONE, true).apply();
    }

    /** The first-run start: only when the tour has never been finished or skipped. */
    public static void startIfNew(Context c) {
        if (done(c)) return;
        if (step(c) < 0) start(c);
    }

    // ---------------- attaching to a screen ----------------

    private static final String OVERLAY_TAG = "tour:overlay";

    /** Shows this screen's step if it is the one waiting. Called from onResume of every screen. */
    public static void attach(Activity a, String screen) {
        ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
        decor.post(() -> {
            if (a.isFinishing()) return;
            int i = step(a);
            if (done(a) || i < 0 || i >= STEPS.size()) return;
            Step s = STEPS.get(i);
            if (!s.screen.equals(screen)) return;
            if (a instanceof DialerActivity && s.tab >= 0) ((DialerActivity) a).tourTab(s.tab);
            show(a, i);
        });
    }

    /** Takes the overlay off, so a screen never shows a stale card after it pauses. */
    public static void detach(Activity a) {
        ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
        View v = decor.findViewWithTag(OVERLAY_TAG);
        if (v != null) decor.removeView(v);
    }

    private static void show(Activity a, int i) {
        ViewGroup decor = (ViewGroup) a.getWindow().getDecorView();
        detach(a);
        Step s = STEPS.get(i);
        // A long page is scrolled to the element first, and the overlay is laid out afterwards, so the
        // hole is cut where the element really is and not where it was before the scroll.
        View t = target(a, s);
        if (t != null) scrollIntoView(a, t);
        decor.post(() -> {
            if (a.isFinishing() || a.isDestroyed()) return;
            Overlay ov = new Overlay(a, i, s, () -> next(a, i), () -> skip(a));
            ov.setTag(OVERLAY_TAG);
            decor.addView(ov, new ViewGroup.LayoutParams(-1, -1));
            ov.bringToFront();
        });
    }

    /** Brings the element into view on a long page before it is lit up. */
    private static void scrollIntoView(Activity a, View v) {
        View cur = v;
        while (cur != null && !(cur instanceof ScrollView)) cur = cur.getParent() instanceof View ? (View) cur.getParent() : null;
        if (cur == null) return;
        ScrollView sv = (ScrollView) cur;
        Rect r = rectIn(v, sv);
        int want = Math.max(0, r.top - Math.max(0, (sv.getHeight() - r.height()) / 2));
        if (Math.abs(sv.getScrollY() - want) > G.dp(a, 8)) sv.scrollTo(0, want);
    }

    private static void next(Activity a, int i) {
        int n = i + 1;
        if (n >= STEPS.size()) { finish(a); detach(a); return; }
        save(a, n);
        Step s = STEPS.get(n);
        if (s.screen.equals(STEPS.get(i).screen)) { show(a, n); return; }
        detach(a);
        Intent intent = intentFor(a, s.screen);
        if (intent == null) { finish(a); return; }
        a.startActivity(intent);
    }

    private static void skip(Activity a) {
        finish(a);
        detach(a);
    }

    private static Intent intentFor(Context c, String screen) {
        switch (screen) {
            case SETTINGS: return new Intent(c, PhoneSettingsActivity.class);
            case RELATIONS: return new Intent(c, RelationsActivity.class);
            case CALLSCREEN: return new Intent(c, CallScreenActivity.class);
            case SUPPORTERS: return new Intent(c, SupportersActivity.class);
            case FEEDBACK: return new Intent(c, FeedbackActivity.class);
            case ABOUT: return new Intent(c, AboutActivity.class);
            case PICTURES: return new Intent(c, TourPicturesActivity.class);
            default: return null;
        }
    }

    // ---------------- finding what to light up ----------------

    /** The view a step points at, or null when the step has no target (a card over the whole screen). */
    static View target(Activity a, Step s) {
        if (s.target == null || s.target.isEmpty()) return null;
        View decor = a.getWindow().getDecorView();
        if (s.target.startsWith("tag:")) return byTag(decor, s.target.substring(4));
        if ("first".equals(s.target)) return firstPreview(a);
        if ("firstrow".equals(s.target)) return byType(decor, SwipeRow.class);
        if (s.target.startsWith("text:")) {
            View label = byText(decor, Loc.t(s.target.substring(5)));
            if (label == null) return null;
            return rowOf(label);
        }
        return null;
    }

    private static View firstPreview(Activity a) {
        ScrollView sv = (ScrollView) byType(a.getWindow().getDecorView(), ScrollView.class);
        if (sv == null || sv.getChildCount() == 0) return null;
        ViewGroup box = (ViewGroup) sv.getChildAt(0);
        return box.getChildCount() == 0 ? null : box.getChildAt(0);
    }

    /** The row a label sits in: the label's parent when the parent is one line of a card. */
    private static View rowOf(View label) {
        if (label.getParent() instanceof View) {
            View p = (View) label.getParent();
            if (p.getParent() instanceof LinearLayout) return p;
        }
        return label;
    }

    private static View byTag(View v, String tag) {
        if (tag.equals(String.valueOf(v.getTag()))) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byTag(g.getChildAt(i), tag);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static View byText(View v, String text) {
        if (v instanceof TextView && text != null && text.contentEquals(((TextView) v).getText())) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byText(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static View byType(View v, Class<?> type) {
        if (type.isInstance(v)) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byType(g.getChildAt(i), type);
                if (r != null) return r;
            }
        }
        return null;
    }

    static Rect rectIn(View v, View root) {
        int x = 0, y = 0;
        View cur = v;
        while (cur != null) {
            x += cur.getLeft() - cur.getScrollX();
            y += cur.getTop() - cur.getScrollY();
            if (cur == root || !(cur.getParent() instanceof View)) break;
            cur = (View) cur.getParent();
        }
        return new Rect(x, y, x + v.getWidth(), y + v.getHeight());
    }

    // ---------------- the overlay ----------------

    /** The dimmed page, the lit element and the card. One instance per shown step. */
    static class Overlay extends FrameLayout {
        private final Spot spot;
        private final View card;
        private final Rect target = new Rect();
        private boolean hasTarget;
        private View lit;

        Overlay(Activity a, int index, Step s, Runnable next, Runnable skip) {
            super(a);
            setClickable(true);          // nothing behind the card is tapped by accident
            setBackgroundColor(0x00000000);
            spot = new Spot(a);
            final int stepIndex = index;
            spot.setSource(() -> {
                View t = target((Activity) getContext(), STEPS.get(stepIndex));
                if (t == null || t.getWidth() == 0) return null;
                Rect r = rectIn(t, this);
                int pad = G.dp(getContext(), 6);
                return new Rect(r.left - pad, r.top - pad, r.right + pad, r.bottom + pad);
            });
            addView(spot, new LayoutParams(-1, -1));
            card = card(a, index, s, next, skip);
            LayoutParams clp = new LayoutParams(-1, -2);
            clp.gravity = Gravity.BOTTOM;
            clp.setMargins(G.dp(a, 16), 0, G.dp(a, 16), G.dp(a, 26));
            addView(card, clp);
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b);
            Activity a = (Activity) getContext();
            int i = step(a);
            if (i < 0 || i >= STEPS.size()) return;
            View targetView = target(a, STEPS.get(i));
            lit = targetView;
            hasTarget = false;
            if (targetView != null && targetView.getWidth() > 0) {
                Rect rr = rectIn(targetView, this);
                target.set(rr.left - G.dp(a, 6), rr.top - G.dp(a, 6), rr.right + G.dp(a, 6), rr.bottom + G.dp(a, 6));
                hasTarget = true;
                // A card that would cover the lit element goes above it instead.
                boolean tallTarget = target.height() > getHeight() * 0.45f;
                if (!tallTarget && target.bottom + G.dp(a, 12) > getHeight() - card.getHeight() - G.dp(a, 26)) {
                    LayoutParams lp = (LayoutParams) card.getLayoutParams();
                    lp.gravity = Gravity.TOP;
                    lp.topMargin = G.dp(a, 26);
                    card.setLayoutParams(lp);
                }
            }
            spot.invalidate();
        }

        /** The element the card is pointing at, for the tests. */
        View litForTest() { return lit; }

    }

    /** Where the hole goes: read at draw time, so it follows a scroll that happened after layout. */
    interface RectSource { Rect get(); }

    /** The dim with a hole where the element is, and a ring around the hole. */
    static class Spot extends View {
        private final Paint dim = new Paint();
        private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path = new Path();
        private Rect spot;
        private RectSource source;

        Spot(Context c) {
            super(c);
            dim.setColor(0xD9000000);
            ring.setStyle(Paint.Style.STROKE);
            ring.setStrokeWidth(G.dp(c, 2.5f));
            ring.setColor(T.accent(c));
        }

        void setSpot(Rect r) { spot = r; }

        void setSource(RectSource s) { source = s; }

        @Override protected void onDraw(Canvas c) {
            if (source != null) spot = source.get();
            path.reset();
            path.setFillType(Path.FillType.EVEN_ODD);
            path.addRect(0, 0, getWidth(), getHeight(), Path.Direction.CW);
            if (spot != null) {
                path.addRoundRect(new RectF(spot), G.dp(getContext(), 20), G.dp(getContext(), 20), Path.Direction.CW);
            }
            c.drawPath(path, dim);
            if (spot != null) {
                // A halo: a soft glow, then a white edge, then the accent ring. It has to read on a
                // white card, on a black page and over a photo, without anyone reading the words.
                Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);
                glow.setStyle(Paint.Style.STROKE);
                glow.setColor(T.accent(getContext()));
                for (int i = 3; i >= 1; i--) {
                    glow.setAlpha(0x22);
                    glow.setStrokeWidth(G.dp(getContext(), 2.5f) + G.dp(getContext(), i * 3f));
                    RectF g = new RectF(spot);
                    g.inset(-G.dp(getContext(), i * 2f), -G.dp(getContext(), i * 2f));
                    Path gp = new Path();
                    gp.addRoundRect(g, G.dp(getContext(), 20 + i * 2f), G.dp(getContext(), 20 + i * 2f), Path.Direction.CW);
                    c.drawPath(gp, glow);
                }
                Paint white = new Paint(Paint.ANTI_ALIAS_FLAG);
                white.setStyle(Paint.Style.STROKE);
                white.setStrokeWidth(G.dp(getContext(), 6f));
                white.setColor(0xCCFFFFFF);
                Path wp = new Path();
                wp.addRoundRect(new RectF(spot), G.dp(getContext(), 20), G.dp(getContext(), 20), Path.Direction.CW);
                c.drawPath(wp, white);
                ring.setStrokeWidth(G.dp(getContext(), 3f));
                c.drawPath(wp, ring);
            }
        }
    }

    private static View card(Activity a, int index, Step s, Runnable next, Runnable skip) {
        int dp = G.dp(a, 1);
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(G.round(a, 26, 0xFFFFFFFF));
        card.setPadding(20 * dp, 18 * dp, 20 * dp, 16 * dp);

        LinearLayout top = new LinearLayout(a);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView n = G.tv(a, Loc.t("Step") + " " + (index + 1) + " " + Loc.t("of") + " " + total(), 12, T.accent(a));
        n.setTypeface(Loc.bold());
        top.addView(n, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout dots = new LinearLayout(a);
        for (int i = 0; i < 5; i++) {
            View d = new View(a);
            d.setBackground(G.round(a, 3, i == index % 5 ? T.accent(a) : 0x22000000));
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(6 * dp, 6 * dp);
            dl.setMarginStart(4 * dp);
            dots.addView(d, dl);
        }
        top.addView(dots);
        card.addView(top);

        // Arabic first, then the English under it: he reads both, and the app he uses is in English.
        TextView t = G.tv(a, Loc.isAr() ? Loc.t(s.title) : Loc.ar(s.title), 19, 0xFF11150F);
        t.setTypeface(Loc.bold());
        t.setPadding(0, 8 * dp, 0, 0);
        card.addView(t);
        if (!Loc.isAr()) {
            TextView te = G.tv(a, s.title, 14, 0x66000000);
            te.setTypeface(Loc.bold());
            te.setPadding(0, 2 * dp, 0, 0);
            card.addView(te);
        }

        TextView b = G.tv(a, Loc.isAr() ? Loc.t(s.body) : Loc.ar(s.body), 14, 0x99000000);
        b.setTypeface(Loc.regular());
        b.setLineSpacing(4 * dp, 1f);
        b.setPadding(0, 6 * dp, 0, 0);
        card.addView(b);
        if (!Loc.isAr()) {
            TextView be = G.tv(a, s.body, 12, 0x80000000);
            be.setTypeface(Loc.regular());
            be.setLineSpacing(3 * dp, 1f);
            be.setPadding(0, 5 * dp, 0, 0);
            card.addView(be);
        }

        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 16 * dp, 0, 0);
        TextView sk = G.tv(a, Loc.t("Skip"), 15, 0x99000000);
        sk.setTypeface(Loc.bold());
        sk.setGravity(Gravity.CENTER);
        sk.setPadding(18 * dp, 13 * dp, 18 * dp, 13 * dp);
        sk.setBackground(G.round(a, 18, 0x0F000000));
        sk.setTag("tour:skip");
        sk.setOnClickListener(v -> skip.run());
        row.addView(sk, new LinearLayout.LayoutParams(0, -2, 1f));
        boolean last = index == STEPS.size() - 1;
        TextView nx = G.tv(a, Loc.t(last ? "Done" : "Next"), 15, 0xFFFFFFFF);
        nx.setTypeface(Loc.bold());
        nx.setGravity(Gravity.CENTER);
        nx.setPadding(18 * dp, 13 * dp, 18 * dp, 13 * dp);
        nx.setBackground(G.round(a, 18, T.accent(a)));
        nx.setTag("tour:next");
        nx.setOnClickListener(v -> next.run());
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, -2, 1.4f);
        nl.setMarginStart(10 * dp);
        row.addView(nx, nl);
        card.addView(row);
        return card;
    }
}
