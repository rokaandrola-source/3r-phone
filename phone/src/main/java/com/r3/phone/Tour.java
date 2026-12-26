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
        // ---- the home screen: tabs, keypad, recents, contacts, settings ----
        STEPS.add(new Step(HOME, "", -1, "Welcome to 3R Phone",
                "A tour of everything in the app, one step at a time. Leave any time with Skip, and run it again from Settings."));
        STEPS.add(new Step(HOME, "tag:tour:tabs", 0, "Three tabs",
                "Keypad to dial, Recents for your history, Contacts for people. The app opens on the tab you pick in Settings."));
        STEPS.add(new Step(HOME, "tag:tour:keypad", 0, "Type a name, not just a number",
                "Letters find people while you type, so 5-2-6 reaches J-A-M. Paste takes a number from anywhere. Hold a key from 1 to 9 to call a favourite you assigned."));
        STEPS.add(new Step(HOME, "tag:tour:body", 1, "Recents, one line per day",
                "Repeated calls with the same person on the same day fold into one line with a count. The filters pick missed, incoming or outgoing, and a day or a date; the box at the top searches every call."));
        STEPS.add(new Step(HOME, "tag:tour:body", 1, "Which SIM made the call",
                "With two SIMs every row says which line the call came through, in or out. Tap a row for the time, the length and the line, and to call back."));
        STEPS.add(new Step(HOME, "firstrow", 1, "Swipe a call in the list",
                "Swipe a row to the right to call the number back, and to the left to send it a message. A short swipe springs back, so nothing happens by accident, and the two directions can be swapped in Settings under Dialing."));
        STEPS.add(new Step(HOME, "tag:tour:body", 2, "Swipe, or tap for the profile",
                "Swipe a name right to call it or to message it. Tap it for the profile: notes, ringtone, block, favourite, and the relation to you."));
        STEPS.add(new Step(HOME, "tag:tour:gear", -1, "Settings",
                "The gear holds the look, the language, the call screen, the numbers and the extras. The gold star opens Top Supporters."));

        // ---- settings: the look, the language, the calls ----
        STEPS.add(new Step(SETTINGS, "text:Appearance", -1, "The look",
                "Four themes: Glass, Dark, Black and Calm. Four backgrounds or your own photo, a blur slider, and the accent colour. Display size and text size make every screen bigger without changing anything else."));
        STEPS.add(new Step(SETTINGS, "text:Language", -1, "Three languages",
                "English, فصحى or مصري. The app changes at once, right to left for Arabic, with the Arabic font. This tour speaks the same language."));
        STEPS.add(new Step(SETTINGS, "text:Hide phone numbers", -1, "Hide the numbers",
                "On: the number is gone from the call screen and from the history, name and photo only. A number that is not saved still shows, so you know who is calling. Off: everything comes back."));
        STEPS.add(new Step(SETTINGS, "text:Incoming call style", -1, "How a call arrives",
                "Auto follows the phone: a pop-up while you are using it, the full screen when it is idle. Pop-up or Full screen pins one style."));
        STEPS.add(new Step(SETTINGS, "text:Floating answer buttons (hold to move them)", -1, "Answer with one finger",
                "Green and red sit where your thumb is. Hold the side you pick and drag it anywhere on the screen; it stays there for the next call."));
        STEPS.add(new Step(SETTINGS, "text:Floating call bubble (tap to return)", -1, "The floating bubble",
                "A call in progress becomes a small circle you can drag anywhere and tap to come back to. Off, and the call stays a normal notification."));
        STEPS.add(new Step(SETTINGS, "text:Let the ringer work when someone calls twice", -1, "The second ring",
                "On a silent phone, a second call from the same person rings out loud, so an emergency is not missed. It needs the Do Not Disturb access on this page."));
        STEPS.add(new Step(SETTINGS, "text:Relations & effects", -1, "Relations and effects",
                "Say who is who once: brother, mother, friend. Each relation has a colour, a shape for the photo and an effect that floats on the call screen."));
        STEPS.add(new Step(SETTINGS, "text:Call screen", -1, "The call screen",
                "The next screen chooses which buttons appear during a call, in what order, and the layout."));
        STEPS.add(new Step(SETTINGS, "text:Top Supporters", -1, "Top Supporters",
                "The people keeping the app free: first name and amount. Copy the InstaPay or Vodafone Cash number and the support goes straight to the developer."));
        STEPS.add(new Step(SETTINGS, "text:Suggestion or complaint", -1, "Suggestion or complaint",
                "A suggestion, a complaint or a question, with a picture if it helps. It goes straight to the developer."));
        STEPS.add(new Step(SETTINGS, "text:Check for updates", -1, "Updates",
                "The app checks by itself and offers a new version with one tap. This row checks now."));

        // ---- relations, the call screen, supporters, feedback, about ----
        STEPS.add(new Step(RELATIONS, "", -1, "A relation, in detail",
                "Pick a relation, then its colour, the effect that floats around the photo during the call, and the photo frame. Reset puts it back to how it shipped. The relation itself is set from the person's profile."));
        STEPS.add(new Step(CALLSCREEN, "first", -1, "The call screen, your way",
                "The picture is exactly what a call will look like. Below it: which buttons appear, their order, one row or two, the frame, and the numbers. The red end button is fixed and is not in the list."));
        STEPS.add(new Step(CALLSCREEN, "text:Edit buttons", -1, "Choosing the buttons",
                "Every button can be on or off: mute, speaker, keypad, hold, merge, add call, notes, message. Drag the handle to reorder. More than four buttons makes two rows, and the last row is centred."));
        STEPS.add(new Step(SUPPORTERS, "", -1, "Supporting the app",
                "Names and amounts, and one tap to copy the number. Nothing is charged inside the app."));
        STEPS.add(new Step(FEEDBACK, "", -1, "Suggestion or complaint, step by step",
                "Pick what it is, write up to 1000 characters, add your number only if you want an answer, and add a picture from the phone's own picker. Send, and the confirmation says what happens next."));
        STEPS.add(new Step(ABOUT, "", -1, "About and the developer",
                "The version, what the app does, one tap to call, WhatsApp, copy or share it, and Check for updates."));
        STEPS.add(new Step(PICTURES, "", -1, "What a real call adds",
                "Six things that only happen inside a call: merge, two calls, hold, a new call, notes and a message, and auto redial. The next screens show each one."));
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
