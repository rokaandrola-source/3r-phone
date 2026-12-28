package com.r3.phone;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

/**
 * How a ringing call is answered: the two round buttons, or one pill he slides to the right to
 * answer and to the left to decline. Each way is drawn as a small screen, so the choice is made
 * by looking at it, not by reading a name.
 */
final class AnswerPick {

    static final String KEY = "answerStyle";
    /** 0 = two buttons, 1 = slide the pill. */
    static final int BUTTONS = 0, SLIDE = 1;

    private AnswerPick() {}

    static int current(Context c) { return T.sp(c).getInt(KEY, SLIDE); }

    static String currentName(Context c) {
        return Loc.t(current(c) == BUTTONS ? "Two buttons" : "Slide to answer");
    }

    static void picker(final Activity a) {
        final Dialog d = new Dialog(a);
        View card = card(a, () -> {
            try { d.dismiss(); } catch (Exception ignored) {}
            try { a.recreate(); } catch (Exception ignored) {}
        });
        d.setContentView(card);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
        try { d.show(); } catch (Exception ignored) {}
        if (w != null) {
            int width = Math.min(a.getResources().getDisplayMetrics().widthPixels - 48 * (int) G.dp(a, 1), (int) G.dp(a, 400));
            w.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    /** The choice card itself, so the same view can be drawn for a preview. */
    static View card(final Activity a, final Runnable after) {
        final int[] chosen = {current(a)};
        final int dp = (int) G.dp(a, 1);
        final int accent = T.accent(a);

        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(18 * dp, 18 * dp, 18 * dp, 12 * dp);
        card.setBackground(G.round(a, 22 * dp, G.calm(a) ? 0xFFFFFFFF : 0xFF1B1E1C));

        TextView title = G.tv(a, "Answer style", 18, 0xFFFFFFFF);
        title.setTypeface(Loc.bold());
        card.addView(title);
        TextView hint = G.tv(a, "How a ringing call is answered", 13, 0x99FFFFFF);
        hint.setPadding(0, 6 * dp, 0, 0);
        card.addView(hint);

        LinearLayout tiles = new LinearLayout(a);
        tiles.setGravity(Gravity.CENTER);
        tiles.setPadding(0, 16 * dp, 0, 4 * dp);
        final FrameLayout[] rings = new FrameLayout[2];
        String[] names = {Loc.t("Two buttons"), Loc.t("Slide to answer")};
        for (int i = 0; i < 2; i++) {
            final int idx = i;
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);

            FrameLayout ring = new FrameLayout(a);
            ring.setPadding(4 * dp, 4 * dp, 4 * dp, 4 * dp);
            ring.addView(mini(a, idx == SLIDE), new FrameLayout.LayoutParams(124 * dp, 190 * dp));
            col.addView(ring, new LinearLayout.LayoutParams(-2, -2));
            rings[i] = ring;

            TextView label = G.tv(a, names[i], 12, 0xFFFFFFFF);
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, 8 * dp, 0, 0);
            col.addView(label);

            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, -2, 1f);
            tiles.addView(col, clp);
            col.setOnClickListener(v -> {
                chosen[0] = idx;
                paint(rings, chosen[0], accent, dp);
            });
        }
        paint(rings, chosen[0], accent, dp);
        card.addView(tiles);

        LinearLayout buttons = new LinearLayout(a);
        buttons.setGravity(Gravity.CENTER_VERTICAL);
        buttons.setPadding(0, 14 * dp, 0, 0);
        TextView cancel = G.tv(a, "Cancel", 15, 0x99FFFFFF);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(0, 12 * dp, 0, 12 * dp);
        cancel.setOnClickListener(v -> after.run());
        buttons.addView(cancel, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView done = G.tv(a, "Done", 15, 0xFFFFFFFF);
        done.setTextColor(0xFFFFFFFF);
        done.setTypeface(Loc.bold());
        done.setGravity(Gravity.CENTER);
        done.setPadding(0, 12 * dp, 0, 12 * dp);
        done.setBackground(G.round(a, 14 * dp, accent));
        done.setOnClickListener(v -> {
            T.sp(a).edit().putInt(KEY, chosen[0]).apply();
            after.run();
        });
        LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(0, -2, 1f);
        dlp.leftMargin = 10 * dp;
        buttons.addView(done, dlp);
        card.addView(buttons);
        return card;
    }

    /** One small incoming screen: a face, a name, and the way it is answered. */
    private static View mini(Activity a, boolean slide) {
        int dp = (int) G.dp(a, 1);
        // This is a small copy of the call screen, so it takes the call screen's own colours: white
        // type on a dark screen, dark type on the calm one. Hardcoded ink made the name vanish.
        boolean light = G.calm(a);
        int ink = light ? 0xFF1B1B1B : 0xFFFFFFFF;
        int dim = light ? 0x991B1B1B : 0xB3FFFFFF;

        FrameLayout screen = new FrameLayout(a);
        View base = new View(a);
        base.setBackground(G.round(a, 16 * dp, light ? 0xFFFAFAF8 : 0xFF11150F));
        screen.addView(base, new FrameLayout.LayoutParams(-1, -1));
        if (slide) {
            // Both ends of the drag in one still: red on the decline side, green on the answer side.
            android.graphics.drawable.GradientDrawable wash = new android.graphics.drawable.GradientDrawable(
                    android.graphics.drawable.GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{0x33B3261E, 0x14B3261E, 0x00000000, 0x142E7D4F, 0x332E7D4F});
            wash.setCornerRadius(16 * dp);
            View w = new View(a);
            w.setBackground(wash);
            screen.addView(w, new FrameLayout.LayoutParams(-1, -1));
        }

        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(10 * dp, 14 * dp, 10 * dp, 18 * dp);

        FrameLayout face = new FrameLayout(a);
        face.setBackground(G.circle(light ? 0xFFE3EDE3 : 0xFF26332A));
        // The real screen shows a person, not a letter, when there is no photo: so does the copy.
        android.widget.ImageView person = new android.widget.ImageView(a);
        person.setImageResource(R.drawable.ic_person);
        person.setColorFilter(light ? 0xFF3F6B4A : 0xFFCFE9D6);
        face.addView(person, new FrameLayout.LayoutParams(22 * dp, 22 * dp, Gravity.CENTER));
        col.addView(face, new LinearLayout.LayoutParams(40 * dp, 40 * dp));

        TextView name = G.tv(a, "أبو ركان", 11, ink);
        name.setTextColor(ink);
        name.setTypeface(Loc.bold());
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, 8 * dp, 0, 0);
        col.addView(name);
        col.addView(new View(a), new LinearLayout.LayoutParams(1, 0, 1f));

        if (slide) {
            // the pill, with the knob on the right and arrows saying which way it moves
            LinearLayout pill = new LinearLayout(a);
            pill.setGravity(Gravity.CENTER_VERTICAL);
            pill.setPadding(4 * dp, 4 * dp, 4 * dp, 4 * dp);
            pill.setBackground(G.round(a, 20 * dp, light ? 0xFFE8F0E6 : 0xFF2B3A2F));
            TextView left = G.tv(a, "\u2039", 13, light ? 0x993F6B4A : 0xCCCFE9D6);
            left.setGravity(Gravity.CENTER);
            pill.addView(left, new LinearLayout.LayoutParams(0, -2, 1f));
            View knob = new View(a);
            knob.setBackground(G.circle(0xFF4E9E6A));
            pill.addView(knob, new LinearLayout.LayoutParams(26 * dp, 26 * dp));
            TextView right = G.tv(a, "\u203a", 13, light ? 0x993F6B4A : 0xCCCFE9D6);
            right.setGravity(Gravity.CENTER);
            pill.addView(right, new LinearLayout.LayoutParams(0, -2, 1f));
            col.addView(pill, new LinearLayout.LayoutParams(-1, 34 * dp));
            TextView both = G.tv(a, "يمين أخضر \u00b7 شمال أحمر", 9, dim);
            both.setTextColor(dim);
            both.setGravity(Gravity.CENTER);
            both.setPadding(0, 7 * dp, 0, 0);
            col.addView(both);
        } else {
            LinearLayout pair = new LinearLayout(a);
            pair.setGravity(Gravity.CENTER);
            View yes = T.badge(a, R.drawable.ic_call, 34, 15, G.circle(0xFF4E9E6A), 0xFFFFFFFF);
            View no = T.badge(a, R.drawable.ic_call_end, 34, 15, G.circle(0xFFD05A4E), 0xFFFFFFFF);
            LinearLayout.LayoutParams ylp = new LinearLayout.LayoutParams(34 * dp, 34 * dp);
            ylp.leftMargin = 4 * dp;
            pair.addView(yes, ylp);
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(34 * dp, 34 * dp);
            nlp.leftMargin = 10 * dp;
            pair.addView(no, nlp);
            col.addView(pair);
            TextView lab = G.tv(a, "رد ورفض", 9, dim);
            lab.setTextColor(dim);
            lab.setGravity(Gravity.CENTER);
            lab.setPadding(0, 7 * dp, 0, 0);
            col.addView(lab);
        }

        screen.addView(col, new FrameLayout.LayoutParams(-1, -1));
        return screen;
    }

    private static void paint(FrameLayout[] rings, int chosen, int accent, int dp) {
        for (int i = 0; i < rings.length; i++) {
            android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
            g.setShape(android.graphics.drawable.GradientDrawable.RECTANGLE);
            g.setColor(Color.TRANSPARENT);
            g.setCornerRadius(dp * 20);
            if (i == chosen) g.setStroke(dp * 3, accent);
            else g.setStroke(Math.max(1, dp / 2), 0x22000000);
            rings[i].setBackground(g);
        }
    }
}
