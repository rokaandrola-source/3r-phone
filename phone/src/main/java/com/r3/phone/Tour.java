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
                "Keypad: type letters to find a name, tap Paste, hold 1-9 for a favourite.", "Recents: filter, pick a day, search, one line per day.", "Contacts: swipe to call or message, tap for the profile."));
        STEPS.add(new Step(HOME, "tag:tour:body", 1, "Recents, in one place",
                "Tap a filter or a day to narrow the list, and type in the box to search.", "Swipe a row right to call, left to message; a short swipe springs back.", "Read the small SIM chip beside the time: 1 or 2, incoming or outgoing.", "Tap a row to see the time, the length and the line, then call back."));
        STEPS.add(new Step(HOME, "tag:tour:gear", -1, "Settings",
                "Tap the gear to open everything: the look, the language, the call screen and the extras.", "Tap the gold star for Top Supporters."));
        STEPS.add(new Step(SETTINGS, "groupof:Appearance", -1, "The look",
                "Pick the theme: Glass shows your wallpaper behind the cards, Dark covers it, Black and Calm are flat pages.", "Tap Display size and Text size to make everything bigger or smaller.", "Tap English, فصحى or مصري, and the app changes at once."));
        STEPS.add(new Step(SETTINGS, "text:Background", -1, "Background and accent",
                "Pick one of the four backgrounds, or My photo, to change the call screen behind you.", "Tap Choose my own background photo and pick a picture from your phone.", "Drag the blur slider until the picture is soft behind the buttons.", "Tap a colour to change the accent everywhere."));
        STEPS.add(new Step(SETTINGS, "groupof:Call screen", -1, "The call screen switches",
                "Turn the contact photo on or off for incoming and outgoing calls.", "Turn Blur the photo on to soften the picture behind the name.", "Leave Vibrate when the call connects on for one short buzz at the answer.", "Leave Turn screen off at your ear on, and the screen sleeps during a call."));
        STEPS.add(new Step(SETTINGS, "groupof:Incoming calls & capsule", -1, "When a call arrives",
                "Choose Auto, Pop-up or Full screen for how the call appears.", "Pick Right or Left to put the floating answer buttons under your thumb, and hold to drag them.", "Turn the floating circle on: drag it anywhere in a call and tap it to come back.", "Allow the Do Not Disturb access so a second call rings out loud on a silent phone."));
        STEPS.add(new Step(SETTINGS, "groupof:Dialing", -1, "Dialing",
                "Choose the tab the app opens on, and what tapping a person does.", "Choose what a right swipe does: call or message.", "Leave Merge repeated numbers on to fold a day's calls into one line.", "Turn Ask which SIM on to pick the line before each new call.", "Assign a favourite: hold a key from 1 to 9 on the keypad."));
        STEPS.add(new Step(SETTINGS, "groupof:Call", -1, "The call itself",
                "Tap Call screen to choose the buttons, their order and the layout.", "Turn Hide phone numbers on to keep the number off the call screen and the log.", "Turn Show the SIM on every call off if you do not want the chip in the log."));
        STEPS.add(new Step(SETTINGS, "groupof:App", -1, "The app and support",
                "Tap Default Phone app to make 3R Phone the phone app of your device.", "Turn Send anonymous usage count off to stop the anonymous count.", "Tap Tour the app again whenever you want this walk-through back.", "Tap Suggestion or complaint to write to the developer.", "Tap Top Supporters to see who backs the app, and Copy to take the number.", "Tap Check for updates to look for a new version now."));
        STEPS.add(new Step(RELATIONS, "", -1, "Relations and effects",
                "Pick a relation, tap a colour, an effect and a frame, then tap Save.", "Set who is who from the person's profile: open it and tap Relation."));
        STEPS.add(new Step(CALLSCREEN, "first", -1, "The call screen, your way",
                "Look at the picture: it is exactly what a call will look like.", "Turn buttons on or off, and drag a row by its handle to reorder.", "Choose one row or two; more than four buttons makes two rows.", "Turn the frame off for a flat deck, and the red end button stays where it is.", "Tap Save and the next call uses it."));
        STEPS.add(new Step(SUPPORTERS, "", -1, "Supporting the app",
                "See who backs the app: first name and amount.", "Tap Copy next to InstaPay or Vodafone Cash, then send from your bank app."));
        STEPS.add(new Step(FEEDBACK, "", -1, "Suggestion or complaint",
                "Pick Suggestion, Complaint or Question, and write up to 1000 characters.", "Add your number only if you want a reply.", "Tap Add a picture to pick one from your phone, then tap Send.", "Read the confirmation: it says what happens next."));
        STEPS.add(new Step(ABOUT, "", -1, "About and updates",
                "Tap Call, WhatsApp, Copy or Share to reach the developer or pass the app on.", "Tap Check for updates to get the newest version."));
        STEPS.add(new Step(PICTURES, "", -1, "What a real call adds",
                "Tap Next for six things you do inside a real call: merge, two calls, hold, a new call, notes, and auto redial."));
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
        // A section taller than half the page is brought to the top, so the card below it cannot
        // cover the very rows the step is talking about.
        int want = r.height() > sv.getHeight() / 2
                ? Math.max(0, r.top - G.dp(a, 56))
                : Math.max(0, r.top - Math.max(0, (sv.getHeight() - r.height()) / 2));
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

        // The points, numbered: one card per group, with the steps inside it.
        for (int i = 0; i < s.points.length; i++) {
            LinearLayout line = new LinearLayout(a);
            line.setGravity(Gravity.TOP);
            line.setPadding(0, 7 * dp, 0, 0);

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
            p.setLineSpacing(3 * dp, 1f);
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
