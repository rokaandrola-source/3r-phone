package com.r3.phone;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * The end of the tour: the things that only happen inside a real call, so they cannot be pointed at
 * on a screen without one. One picture and one line each, merge, two calls, hold, a new call, notes
 * and a message, and auto redial. The pictures are drawn from the app's own shapes and icons.
 */
public class TourPicturesActivity extends Activity {

    /** The six call-only features, in order. */
    static final String[][] CARDS = {
            {"merge", "Merging two calls",
                    "While a call is running, tap Add call, dial the second person, then tap Merge: the two become one call and everyone hears everyone."},
            {"swap", "Moving between two calls",
                    "With two calls up, tap a card in the strip to move to that call, and the other one goes on hold. Tap its card to come back."},
            {"hold", "Hold",
                    "Tap Hold to pause the call so the other side hears nothing, and tap it again to carry on. The card shows a hold badge while it is on."},
            {"addcall", "A new call during a call",
                    "Tap Add call to start a second call without dropping the first. The first waits on hold until you merge them or tap back to it."},
            {"notes", "Notes and a message during a call",
                    "Tap Notes during a call to write on the pad, and Message to send an SMS to the person you are talking to, without leaving the call."},
            {"redial", "Auto redial",
                    "After a call that did not connect, tap Auto redial: it keeps trying on the same SIM. Tap Stop in the notice to end it, and it clears itself when the call is answered."},
    };

    private int index = 0;
    private LinearLayout host;

    private int dp(float v) { return G.dp(this, v); }

    /** Ink that reads on this theme's page: dark on the calm page, light on the dark ones. */
    private int ink() { return G.fg(this, 0xFFFFFFFF); }
    private int muted() { return T.mode(this) == 3 ? 0x99000000 : 0xB3FFFFFF; }

    @Override protected void attachBaseContext(Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    @Override protected void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        G.style(this);
        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        ScrollView sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        sv.setBackgroundColor(T.opaquePage(this));
        G.insets(root, sv);
        sv.setFillViewport(true);
        host = new LinearLayout(this);
        host.setOrientation(LinearLayout.VERTICAL);
        host.setGravity(Gravity.CENTER_VERTICAL);
        host.setPadding(dp(16), dp(8), dp(16), dp(30));
        sv.addView(host);
        root.addView(sv, new FrameLayout.LayoutParams(-1, -1));
        setContentView(root);
        show();
    }

    /** Opens a card by index. Package-private for the tests, which render the last step too. */
    void goTo(int i) { index = Math.max(0, Math.min(CARDS.length - 1, i)); show(); }

    private void show() {
        host.removeAllViews();
        String[] card = CARDS[index];

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(0, dp(6), 0, dp(6));
        TextView skip = G.tv(this, Loc.t("Skip"), 14, T.accent(this));
        skip.setTypeface(Loc.bold());
        skip.setPadding(dp(10), dp(10), dp(10), dp(10));
        skip.setOnClickListener(v -> finish());
        head.addView(skip);
        TextView n = G.tv(this, Loc.t("Step") + " " + (Tour.STEPS.size() + index + 1) + " " + Loc.t("of") + " "
                + Tour.total(), 12, muted());
        n.setGravity(Gravity.CENTER);
        head.addView(n, new LinearLayout.LayoutParams(0, -2, 1f));
        head.addView(new View(this), new LinearLayout.LayoutParams(dp(40), dp(1)));
        host.addView(head);

        FrameLayout art = new FrameLayout(this);
        art.setBackground(T.card(this, 26));
        art.addView(new CallScene(this, card[0]), new FrameLayout.LayoutParams(-1, -1));
        host.addView(art, new LinearLayout.LayoutParams(-1, dp(352)));

        TextView t = G.tv(this, Loc.isAr() ? Loc.t(card[1]) : Loc.ar(card[1]), 20, ink());
        t.setTypeface(Loc.bold());
        t.setPadding(0, dp(16), 0, 0);
        host.addView(t);
        if (!Loc.isAr()) {
            TextView te = G.tv(this, card[1], 14, muted());
            te.setTypeface(Loc.bold());
            te.setPadding(0, dp(2), 0, 0);
            host.addView(te);
        }

        TextView body = G.tv(this, Loc.isAr() ? Loc.t(card[2]) : Loc.ar(card[2]), 14, muted());
        body.setTypeface(Loc.regular());
        body.setLineSpacing(dp(4), 1f);
        body.setPadding(0, dp(8), 0, 0);
        host.addView(body);
        if (!Loc.isAr()) {
            TextView be = G.tv(this, card[2], 12, muted());
            be.setTypeface(Loc.regular());
            be.setLineSpacing(dp(3), 1f);
            be.setPadding(0, dp(6), 0, 0);
            host.addView(be);
        }

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(20), 0, 0);
        if (index > 0) {
            TextView back = G.tv(this, Loc.t("Back"), 15, muted());
            back.setTypeface(Loc.bold());
            back.setGravity(Gravity.CENTER);
            back.setPadding(dp(18), dp(13), dp(18), dp(13));
            back.setBackground(G.round(this, 18, 0x0F000000));
            back.setOnClickListener(v -> { index--; show(); });
            row.addView(back, new LinearLayout.LayoutParams(0, -2, 1f));
        }
        boolean last = index == CARDS.length - 1;
        TextView next = G.tv(this, Loc.t(last ? "Done" : "Next"), 15, 0xFFFFFFFF);
        next.setTypeface(Loc.bold());
        next.setGravity(Gravity.CENTER);
        next.setPadding(dp(18), dp(13), dp(18), dp(13));
        next.setBackground(G.round(this, 18, T.accent(this)));
        next.setOnClickListener(v -> {
            if (last) { Tour.finish(this); finish(); return; }
            index++;
            show();
        });
        LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(0, -2, index > 0 ? 1.4f : 1f);
        if (index > 0) nl.setMarginStart(dp(10));
        row.addView(next, nl);
        host.addView(row);
    }

}
