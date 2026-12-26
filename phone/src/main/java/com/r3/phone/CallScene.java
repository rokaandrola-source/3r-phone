package com.r3.phone;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.ArrayList;
import java.util.List;

/**
 * A call screen built from the app's own pieces for the tour's picture cards: the real deck
 * ({@link CallDeck}, with the user's own buttons, order and frame), the real avatar, the same words
 * and sizes the call screen uses, and the same call cards the strip shows when two calls are up.
 *
 * It is a still picture of a call, not a live one: there is no Call object behind it, so the states
 * are written rather than read. Everything visible is the call screen's own layout and components.
 */
final class CallScene extends LinearLayout {

    /** What the still shows: which calls are up and what extra card sits on top. */
    static final String MERGE = "merge", SWAP = "swap", HOLD = "hold", ADDCALL = "addcall",
            NOTES = "notes", REDIAL = "redial";

    private final float ui;

    CallScene(Context c, String kind) {
        super(c);
        ui = 0.60f;
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        setPadding(dp(8), dp(8), dp(8), dp(8));

        boolean two = MERGE.equals(kind) || SWAP.equals(kind);
        boolean held = HOLD.equals(kind);
        boolean add = ADDCALL.equals(kind);
        boolean notes = NOTES.equals(kind);
        boolean redial = REDIAL.equals(kind);

        if (two || add) {
            LinearLayout strip = new LinearLayout(c);
            strip.setOrientation(HORIZONTAL);
            strip.setGravity(Gravity.CENTER);
            strip.setPadding(dp(6), dp(2), dp(6), dp(2));
            strip.addView(card(c, Loc.t("Mohamed Gamil"), Loc.t("Call in progress"), false, SWAP.equals(kind)));
            // The second call is an unsaved number: no invented name, and no second "Mohamed".
            if (two) strip.addView(card(c, "0100 000 0001", Loc.t("Hold"), true, false));
            addView(strip, new LinearLayout.LayoutParams(-1, -2));
        }

        AvatarView av = new AvatarView(c, Math.round(72 * ui));
        av.bind(Loc.t("Mohamed Gamil"), null, "tour");
        addView(av, new LinearLayout.LayoutParams(dp(72 * ui), dp(72 * ui)));

        TextView name = G.tv(c, Loc.t("Mohamed Gamil"), Math.round(21 * ui), 0xFFFFFFFF);
        name.setTypeface(Loc.bold());
        name.setGravity(Gravity.CENTER);
        name.setSingleLine(true);
        name.setPadding(dp(6), dp(4), dp(6), 0);
        addView(name, new LinearLayout.LayoutParams(-1, -2));

        TextView status = G.tv(c, held ? Loc.t("On hold") : Loc.t("Call in progress") + "  \u00b7  00:42",
                Math.round(11 * ui), held ? 0xFFFFB300 : 0xCCFFFFFF);
        status.setGravity(Gravity.CENTER);
        addView(status, new LinearLayout.LayoutParams(-1, -2));

        // The real deck, in the user's own order and with their own hidden buttons.
        List<View> cells = new ArrayList<>();
        android.content.SharedPreferences sp = T.sp(c);
        for (String id : CallDeck.shown(sp)) {
            cells.add(CallDeck.cell(c, CallDeck.icon(id), CallDeck.label(id), false, CallDeck.boxes(sp), ui, null));
        }
        if (!cells.isEmpty()) {
            LinearLayout deck = CallDeck.panel(c, ui);
            CallDeck.rows(c, deck, cells, ui);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, -2);
            dl.topMargin = dp(6);
            addView(deck, dl);
        }

        if (notes) {
            LinearLayout pad = new LinearLayout(c);
            pad.setOrientation(VERTICAL);
            pad.setPadding(dp(8), dp(6), dp(8), dp(6));
            pad.setBackground(T.card(c, 10));
            for (int i = 0; i < 3; i++) {
                View line = new View(c);
                line.setBackground(G.round(c, 2, T.mode(c) == 3 ? 0x22000000 : 0x33FFFFFF));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(3));
                lp.topMargin = dp(4);
                pad.addView(line, lp);
            }
            LinearLayout.LayoutParams pl = new LinearLayout.LayoutParams(-1, -2);
            pl.topMargin = dp(6);
            addView(pad, pl);
        }

        if (redial) {
            LinearLayout notice = new LinearLayout(c);
            notice.setGravity(Gravity.CENTER_VERTICAL);
            notice.setPadding(dp(8), dp(6), dp(8), dp(6));
            notice.setBackground(T.card(c, 10));
            TextView nt = G.tv(c, Loc.t("Auto redial") + "  \u00b7  " + String.format(Loc.t("Attempt %d"), 2), Math.round(11 * ui), 0xFFFFFFFF);
            nt.setTypeface(Loc.bold());
            notice.addView(nt, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView stop = G.tv(c, Loc.t("Stop"), Math.round(11 * ui), T.accent(c));
            stop.setTypeface(Loc.bold());
            notice.addView(stop);
            LinearLayout.LayoutParams nl = new LinearLayout.LayoutParams(-1, -2);
            nl.topMargin = dp(6);
            addView(notice, nl);
        }

        View end = T.badge(c, R.drawable.ic_call_end, 52, 26, G.red(c, 26), 0xFFFFFFFF);
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(dp(52), dp(52));
        el.topMargin = dp(8);
        el.gravity = Gravity.CENTER_HORIZONTAL;
        addView(end, el);
    }

    /** One call card of the strip, drawn the way the call screen draws them when two calls are up. */
    private View card(Context c, String who, String word, boolean holding, boolean front) {
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(8), dp(5), dp(8), dp(5));
        card.setBackground(front ? T.accentBg(c, 14) : T.card(c, 14));
        TextView nm = G.tv(c, who, 10, 0xFFFFFFFF);
        nm.setTypeface(Loc.bold());
        nm.setSingleLine(true);
        nm.setMaxWidth(dp(160));
        nm.setGravity(Gravity.CENTER);
        card.addView(nm);
        TextView state = G.tv(c, word, 9, holding ? 0xFFFFB300 : 0xFF30D158);
        state.setSingleLine(true);
        state.setGravity(Gravity.CENTER);
        card.addView(state);
        View end = T.badge(c, R.drawable.ic_call_end, 30, 15, G.circle(0xFFFF3B30), 0xFFFFFFFF);
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(dp(30), dp(30));
        el.topMargin = dp(3);
        el.gravity = Gravity.CENTER_HORIZONTAL;
        card.addView(end, el);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.setMarginEnd(dp(5));
        card.setLayoutParams(lp);
        return card;
    }

    private int dp(float v) { return G.dp(getContext(), v); }
}
