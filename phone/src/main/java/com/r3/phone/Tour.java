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

    /** One step: the screen it lives on, the section it lights up, and its numbered points. */
    static final class Step {
        final String screen, target, title;
        final String[] points;   // English; Loc translates each one
        final int tab;           // which tab to open on the home screen first, -1 leaves it alone
        boolean bottom;          // scroll the page to its foot: the button the card names is there

        Step(String screen, String target, int tab, String title, String... points) {
            this.screen = screen; this.target = target; this.tab = tab;
            this.title = title; this.points = points;
        }
    }

    static final List<Step> STEPS = new ArrayList<>();

    /** The picture cards that end the tour. The counter runs 1..(steps + pictures) with one total. */
    static final int PICTURE_COUNT = 6;

    static int total() { return STEPS.size() + PICTURE_COUNT; }

    static {
        STEPS.add(new Step(HOME, "", -1, "Welcome to 3R Phone",
                "Tap Next to walk the app group by group, and Skip to leave at any time.", "Start the tour again from Settings whenever you want."));
        STEPS.add(new Step(HOME, "tag:tour:tabs", 0, "The three tabs",
                "Keypad: type letters to find a name, tap Paste, hold 1-9 for a favourite.", "Recents: filter, pick a day, search, one line per day.", "Contacts: swipe to call or message, tap for the profile.", "Names show only once you allow contacts: the yellow bar at the top of the phone screen asks for it."));
        STEPS.add(new Step(HOME, "tag:tour:body", 1, "Recents, in one place",
                "Tap a filter or a day to narrow the list, and type in the box to search.", "Swipe a row right to call, left to message; a short swipe springs back.", "Read the small SIM chip beside the time: 1 or 2, incoming or outgoing.", "Tap a row to see the time, the length and the line, then call back."));
        STEPS.add(new Step(HOME, "tag:tour:gear", -1, "Settings",
                "Tap the gear to open everything: the look, the language, the call screen and the extras.", "Tap the gold star for Top Supporters."));
        STEPS.add(new Step(SETTINGS, "span:tour:sec:Appearance", -1, "The look",
                "Pick the theme: Glass shows your wallpaper behind the cards, Dark covers it, Black and Calm are flat pages.", "Tap Display size and Text size to make everything bigger or smaller.", "Tap English, فصحى or مصري, and the app changes at once."));
        STEPS.add(new Step(SETTINGS, "text:Background", -1, "Background and accent",
                "Pick one of the four backgrounds, or My photo, to change the call screen behind you.", "Tap Choose my own background photo and pick a picture from your phone.", "Drag the blur slider until the picture is soft behind the buttons.", "Tap a colour to change the accent everywhere."));
        STEPS.add(new Step(SETTINGS, "span:tour:sec:Call screen", -1, "The call screen switches",
                "Turn «Contact photo on incoming calls» or the outgoing photo on or off.", "Turn «Blur the photo» on to soften the picture behind the name.", "Leave «Vibrate when the call connects» on for one short buzz at the answer.", "Leave «Turn screen off at your ear» on, and the screen sleeps during a call."));
        STEPS.add(new Step(SETTINGS, "span:tour:sec:Incoming calls & capsule", -1, "When a call arrives",
                "Choose «Auto», «Pop-up» or «Full screen» in «Incoming call style».", "Pick «Right» or «Left» in «Floating answer buttons» to put them under your thumb, and hold to drag them.", "Turn «Floating call bubble» on: drag it anywhere in a call and tap it to come back.", "Turn on «Let the ringer work when someone calls twice» so a second call rings out loud on a silent phone."));
        STEPS.add(new Step(SETTINGS, "span:tour:sec:Dialing", -1, "Dialing",
                "Choose the tab the app opens on, and what tapping a person does.", "Choose what a right swipe does: call or message.", "Leave Merge repeated numbers on to fold a day's calls into one line.", "Turn Ask which SIM on to pick the line before each new call."));
        STEPS.add(new Step(SETTINGS, "span:tour:sec:Call", -1, "The call itself",
                "Tap «Call screen customisation» to choose the buttons, their order and the layout.", "Turn Hide phone numbers on to keep the number off the call screen and the log.", "Turn Show the SIM on every call off if you do not want the chip in the log."));
        STEPS.add(new Step(SETTINGS, "span:tour:sec:App", -1, "The app and support",
                "Tap Default Phone app to make 3R Phone the phone app of your device.", "Turn Send anonymous usage count off to stop the anonymous count.", "Tap Tour the app again whenever you want this walk-through back.", "Tap Suggestion or complaint to write to the developer."));
        STEPS.add(new Step(RELATIONS, "firstcard", -1, "Relations and effects",
                "Pick a relation from the list, set its colour, an effect and a frame, then tap «Save» in the box that opens.", "Set who is who from the person's profile: open it and tap Relation."));
        STEPS.add(new Step(CALLSCREEN, "first", -1, "The call screen, your way",
                "Look at the picture: it is exactly what a call will look like.", "Turn buttons on or off, and drag a row by its handle to reorder.", "Choose one row or two; more than four buttons makes two rows.", "Turn the frame off for a flat deck, and the red end button stays where it is.", "Tap Save and the next call uses it."));
        STEPS.add(new Step(SUPPORTERS, "screen", -1, "Supporting the app",
                "Your support puts your name in front of everyone who has the app.",
                "See who backs the app: first name and amount.", "Tap Copy next to InstaPay or Vodafone Cash, then send from your bank app."));
        STEPS.add(new Step(FEEDBACK, "screen", -1, "Suggestion or complaint",
                "Pick Suggestion, Complaint or Question, and write up to 1000 characters.", "Add your number only if you want a reply.", "Tap «Add a picture» to pick one from your phone, then tap Send.", "Read the confirmation: it says what happens next."));
        STEPS.add(new Step(ABOUT, "screen", -1, "About and updates",
                "Tap Call, WhatsApp, Copy or Share to reach the developer or pass the app on.", "Tap Check for updates to get the newest version."));
        STEPS.add(new Step(PICTURES, "", -1, "What a real call adds",
                "Tap Next for six things you do inside a real call: merge, two calls, hold, a new call, notes, and auto redial."));

        // The call-screen, supporters and feedback pages keep their button at the foot of a long
        // page, so those three are scrolled down to it: what the card says to tap is on screen.
        // The call screen and the two picture screens name a button that lives at the foot of the
        // page, so those pages are taken to their foot. Relations does not: its Save opens in a window.
        for (int i : new int[]{13, 14, 15}) STEPS.get(i).bottom = true;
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
        decor.post(() -> {
            if (a.isFinishing() || a.isDestroyed()) return;
            View t = target(a, s);
            if (t != null) scrollIntoView(a, t);
            Overlay ov = new Overlay(a, i, s, () -> next(a, i), () -> skip(a));
            ov.setTag(OVERLAY_TAG);
            decor.addView(ov, new ViewGroup.LayoutParams(-1, -1));
            ov.bringToFront();
        });
    }

    /** Brings the element into view on a long page before it is lit up. */
    private static void scrollIntoView(Activity a, View v) {
        ScrollView sv = scrollParent(v);
        if (sv == null || sv.getHeight() <= 0 || sv.getChildCount() == 0) return;
        Rect r = rectIn(v, sv);
        // The element is brought to the top of the page, a little below the edge, so the card at the
        // bottom never sits on the rows the step is talking about.
        int top = Math.max(G.dp(a, 56), (int) (sv.getHeight() * 0.10f));
        int want = Math.max(0, r.top - top);
        int max = Math.max(0, sv.getChildAt(0).getHeight() - sv.getHeight());
        want = Math.min(want, max);
        if (Math.abs(sv.getScrollY() - want) > G.dp(a, 4)) sv.scrollTo(0, want);
    }

    /**
     * The page's scroll view. A step that lights the whole screen has no scroll view above it, so the
     * page's own one is used: the card still needs the foot of the page above it.
     */
    private static ScrollView pageScroll(Activity a, View v) {
        ScrollView sv = scrollParent(v);
        if (sv != null) return sv;
        // The screen itself is the target of some steps, and a decor view carries the theme's context,
        // not the activity, so the activity is handed in rather than read off the view.
        return a == null ? null : firstScroll(a.getWindow().getDecorView());
    }

    private static ScrollView firstScroll(View v) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ScrollView r = firstScroll(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    /** The scroll view a view lives in, or null when the page does not scroll. */
    private static ScrollView scrollParent(View v) {
        View cur = v;
        while (cur != null) {
            if (cur instanceof ScrollView) return (ScrollView) cur;
            cur = cur.getParent() instanceof View ? (View) cur.getParent() : null;
        }
        return null;
    }

    private static void next(Activity a, int i) {
        int n = i + 1;
        if (n >= STEPS.size()) { endTour(a); return; }
        save(a, n);
        Step s = STEPS.get(n);
        if (s.screen.equals(STEPS.get(i).screen)) { show(a, n); return; }
        detach(a);
        Intent intent = intentFor(a, s.screen);
        if (intent == null) { finish(a); return; }
        a.startActivity(intent);
    }

    private static void skip(Activity a) {
        endTour(a);
    }

    /** Done or skipped: the tour is over and the person is put back on the main settings page. */
    static void endTour(Activity a) {
        finish(a);
        detach(a);
        Intent i = new Intent(a, PhoneSettingsActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        a.startActivity(i);
        if (!(a instanceof PhoneSettingsActivity)) a.finish();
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
        if (s.target.startsWith("span:")) return byTag(decor, s.target.substring(5));
        if (s.target.startsWith("tag:")) return byTag(decor, s.target.substring(4));
        if ("first".equals(s.target)) return firstPreview(a);
        if ("firstrow".equals(s.target)) return byType(decor, SwipeRow.class);
        if ("screen".equals(s.target)) return decor;
        if ("firstcard".equals(s.target)) {
            ScrollView sv = (ScrollView) byType(decor, ScrollView.class);
            if (sv == null || sv.getChildCount() == 0) return null;
            ViewGroup page = (ViewGroup) sv.getChildAt(0);
            // the first block big enough to be a section, past the header row
            for (int i = 0; i < page.getChildCount(); i++) {
                View c = page.getChildAt(i);
                if (c.getHeight() > G.dp(a, 60)) return c;
            }
            return page.getChildCount() > 1 ? page.getChildAt(1) : null;
        }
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

    /**
     * The block a step lights up: the element, the section card under a heading when the step is a
     * whole section, and a little air around it. One definition, so the scroll, the card placement
     * and the hole in the dim all agree on where the thing is.
     */
    static Rect litRect(Activity a, int index, View t, View origin) {
        int pad = G.dp(a, 6);
        if (t == a.getWindow().getDecorView() || t.getClass().getSimpleName().equals("DecorView")) {
            return new Rect(G.dp(a, 12), G.dp(a, 12), origin.getWidth() - G.dp(a, 12), origin.getHeight() - G.dp(a, 12));
        }
        Rect r = rectIn(t, origin);
        if (STEPS.get(index).target.startsWith("span:") && t.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) t.getParent();
            int at = parent.indexOfChild(t);
            if (at + 1 < parent.getChildCount()) r.union(rectIn(parent.getChildAt(at + 1), origin));
        }
        Rect lit = new Rect(r.left - pad, r.top - pad, r.right + pad, r.bottom + pad);
        // A block taller than the page is scrolled partly out of view; the light stops at the page's
        // own edge instead of spilling over the header above it.
        ScrollView sv = scrollParent(t);
        if (sv != null) {
            Rect port = screenRect(sv, origin);
            if (Rect.intersects(lit, port)) lit.intersect(port);
        }
        return lit;
    }

    /**
     * Where a view sits inside another one on screen, its own scroll left alone. rectIn follows the
     * content, which is what the scroll wants; the visible page edge is what the light must not pass.
     */
    static Rect screenRect(View v, View origin) {
        int[] p = new int[2], o = new int[2];
        v.getLocationInWindow(p);
        origin.getLocationInWindow(o);
        int l = p[0] - o[0], t = p[1] - o[1];
        return new Rect(l, t, l + v.getWidth(), t + v.getHeight());
    }

    static Rect rectIn(View v, View root) {
        int x = 0, y = 0;
        View cur = v;
        // The root's own offset is not part of the answer: the rect is relative to the root's corner.
        while (cur != null && cur != root) {
            x += cur.getLeft() - cur.getScrollX();
            y += cur.getTop() - cur.getScrollY();
            cur = cur.getParent() instanceof View ? (View) cur.getParent() : null;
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
        private int tries;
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
                return litRect((Activity) getContext(), stepIndex, t, this);
            });
            addView(spot, new LayoutParams(-1, -1));
            card = card(a, index, s, next, skip);
            LayoutParams clp = new LayoutParams(-1, -2);
            clp.gravity = Gravity.BOTTOM;
            clp.setMargins(G.dp(a, 16), 0, G.dp(a, 16), G.dp(a, 20));
            addView(card, clp);
        }

        @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
            super.onLayout(changed, l, t, r, b);
            Activity a = (Activity) getContext();
            int i = step(a);
            if (i < 0 || i >= STEPS.size()) return;
            View targetView = target(a, STEPS.get(i));
            lit = targetView;
            // The page under the card may still be laying itself out on the first pass, so the
            // element is looked for again on the next few frames before the light is drawn.
            if ((targetView == null || targetView.getWidth() == 0) && tries < 4) {
                tries++;
                postDelayed(this::requestLayout, 60);
            }
            // The page may still be laying itself out on the first pass, so the scroll is tried
            // again on every pass until it lands: a scroll taken before the page has a height is
            // clamped back to the top, and a one-shot attempt would leave the element off-screen.
            if (targetView != null && targetView.getWidth() > 0) {
                padPage(a, targetView);
                placeSection(a, targetView, i);
                post(this::invalidate);
            }
            hasTarget = false;
            if (targetView != null && targetView.getWidth() > 0) {
                target.set(litRect(a, i, targetView, this));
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

        /** True once the page was given room at its foot for the card. */
        private boolean padded;

        /**
         * The card sits on the foot of the page, so the page's own last row could never be scrolled
         * above it. While the card is up the page keeps a strip of empty space at its foot, the
         * height of the card, and the last row scrolls clear of it.
         */
        private void padPage(Activity a, View t) {
            if (padded) return;
            ScrollView sv = pageScroll(a, t);
            if (sv == null || sv.getChildCount() == 0) return;
            int cardH = card.getHeight() > 0 ? card.getHeight() : card.getMeasuredHeight();
            if (cardH <= 0) return;
            padded = true;
            View page = sv.getChildAt(0);
            page.setPadding(page.getPaddingLeft(), page.getPaddingTop(), page.getPaddingRight(),
                    page.getPaddingBottom() + cardH + G.dp(a, 30));
            // Giving the page that room lays it out again, and the page scrolls itself once more
            // after that (its own first build puts the scroll back), so the placement is redone over
            // the next few frames, once the page's size and scroll have settled.
            settle(a);
        }

        /** Re-places the page for the next three frames: a page that scrolls itself cannot undo it. */
        private void settle(Activity a) {
            post(() -> { replace(a); post(() -> { replace(a); post(() -> replace(a)); }); });
        }

        private void replace(Activity a) {
            if (!isAttachedToWindow()) return;
            int idx = step(a);
            if (idx < 0 || idx >= STEPS.size()) return;
            View t = target(a, STEPS.get(idx));
            if (t != null && t.getWidth() > 0) placeSection(a, t, idx);
        }

        /** Nudges the page up until the bottom of the lit element clears the card. */
        private void placeSection(Activity a, View t, int index) {
            ScrollView sv = pageScroll(a, t);
            if (sv == null || sv.getHeight() <= 0 || sv.getChildCount() == 0) return;
            Rect rc = litRect(a, index, t, sv);          // in the page's own coordinates
            int margin = G.dp(a, 8);
            int svTop = screenRect(sv, this).top;
            // The card sits at the foot of the screen with a fixed margin, so where it ends can be
            // known before it has been laid out: the placement must not depend on the layout order.
            int cardH = card.getHeight() > 0 ? card.getHeight() : card.getMeasuredHeight();
            if (cardH <= 0) return;
            int cardTop = getHeight() - cardH - G.dp(a, 20);
            int want;
            if (STEPS.get(index).bottom) {
                // The button this step names is the last thing on the page: the page is taken to
                // its foot, and the foot is kept above the card.
                want = Math.max(0, sv.getChildAt(0).getHeight() + margin - (cardTop - svTop));
            } else {
                want = Math.max(0, rc.top - margin);
                int bottomAt = svTop + margin + rc.height();
                // A block that fits above the card is lifted until its last row clears the card. A
                // block taller than that space keeps its top on the page: the rows the card covers
                // are read after the tour, never the heading.
                if (rc.height() <= cardTop - svTop && bottomAt > cardTop) want += bottomAt - cardTop;
            }
            int max = Math.max(0, sv.getChildAt(0).getHeight() - sv.getHeight());
            want = Math.min(want, max);
            if (Math.abs(sv.getScrollY() - want) > G.dp(a, 4)) sv.scrollTo(0, want);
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
        card.setPadding(20 * dp, 14 * dp, 20 * dp, 12 * dp);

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
        t.setPadding(0, 6 * dp, 0, 0);
        card.addView(t);
        if (!Loc.isAr()) {
            TextView te = G.tv(a, s.title, 14, 0x66000000);
            te.setTypeface(Loc.bold());
            te.setPadding(0, 2 * dp, 0, 0);
            card.addView(te);
        }

        // The points, numbered: one card per group, with the steps inside it.
        for (int i = 0; i < s.points.length; i++) {
            LinearLayout line = new LinearLayout(a);
            line.setGravity(Gravity.TOP);
            line.setPadding(0, 5 * dp, 0, 0);

            TextView num = G.tv(a, String.valueOf(i + 1), 11, 0xFFFFFFFF);
            num.setTypeface(Loc.bold());
            num.setGravity(Gravity.CENTER);
            num.setBackground(G.round(a, 9, T.accent(a)));
            line.addView(num, new LinearLayout.LayoutParams(18 * dp, 18 * dp));

            LinearLayout texts = new LinearLayout(a);
            texts.setOrientation(LinearLayout.VERTICAL);
            texts.setPadding(8 * dp, 0, 0, 0);
            TextView p = G.tv(a, Loc.isAr() ? Loc.t(s.points[i]) : Loc.ar(s.points[i]), 13, 0x99000000);
            p.setTypeface(Loc.regular());
            p.setLineSpacing(2 * dp, 1f);
            texts.addView(p);
            if (!Loc.isAr()) {
                TextView pe = G.tv(a, s.points[i], 11, 0x80000000);
                pe.setTypeface(Loc.regular());
                pe.setLineSpacing(2 * dp, 1f);
                pe.setPadding(0, 2 * dp, 0, 0);
                texts.addView(pe);
            }
            line.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));
            card.addView(line);
        }

        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, 12 * dp, 0, 0);
        TextView sk = G.tv(a, Loc.t("Skip"), 15, 0x99000000);
        sk.setTypeface(Loc.bold());
        sk.setGravity(Gravity.CENTER);
        sk.setPadding(18 * dp, 11 * dp, 18 * dp, 11 * dp);
        sk.setBackground(G.round(a, 18, 0x0F000000));
        sk.setTag("tour:skip");
        sk.setOnClickListener(v -> skip.run());
        row.addView(sk, new LinearLayout.LayoutParams(0, -2, 1f));
        boolean last = index == STEPS.size() - 1;
        TextView nx = G.tv(a, Loc.t(last ? "Done" : "Next"), 15, 0xFFFFFFFF);
        nx.setTypeface(Loc.bold());
        nx.setGravity(Gravity.CENTER);
        nx.setPadding(18 * dp, 11 * dp, 18 * dp, 11 * dp);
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
