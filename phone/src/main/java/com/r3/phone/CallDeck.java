package com.r3.phone;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.ArrayList;
import java.util.List;

/**
 * The in-call deck in one place: which buttons show, in what order, how the rows lay out, and how a
 * single button looks. The call screen and the customiser's preview both build from here, so the
 * picture in Settings is the picture you get on a call.
 */
public final class CallDeck {

    /** Every button the deck can hold, and the order it starts in. */
    public static final String[] IDS = {"mute", "speaker", "keypad", "hold", "merge", "addcall", "notes", "bt"};
    public static final String DEFAULT = "mute,speaker,keypad,hold,merge,addcall,notes,bt";
    private static final String[] EN = {"Mute", "Speaker", "Keypad", "Hold", "Merge", "Add call", "Notes", "Message"};

    static final String KEY_ORDER = "inCallBtns", KEY_OFF = "inCallBtnOff", KEY_BOXES = "inCallBoxes";

    private CallDeck() {}

    /** The label for a button id in the current language, or null when the id is unknown. */
    public static String label(String id) {
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) return Loc.t(EN[i]);
        return null;
    }

    public static int icon(String id) {
        switch (id) {
            case "speaker": return R.drawable.ic_volume;
            case "keypad": return R.drawable.ic_dialpad;
            case "hold": return R.drawable.ic_pause;
            case "merge": return R.drawable.ic_people;
            case "addcall": return R.drawable.ic_person_add;
            case "notes": return R.drawable.ic_edit;
            case "bt": return R.drawable.ic_sms;
            default: return R.drawable.ic_mic;
        }
    }

    /** The buttons the call screen shows, in the user's order: hidden ones are dropped. */
    public static List<String> shown(SharedPreferences sp) {
        String hidden = "," + sp.getString(KEY_OFF, "") + ",";
        List<String> out = new ArrayList<>();
        for (String id : sp.getString(KEY_ORDER, DEFAULT).split(",")) {
            id = id.trim();
            if (label(id) == null || out.contains(id) || hidden.contains("," + id + ",")) continue;
            out.add(id);
        }
        return out;
    }

    /** Every button in the user's order, hidden ones included, so the editor can list them all. */
    public static List<String> all(SharedPreferences sp) {
        List<String> out = new ArrayList<>();
        for (String id : sp.getString(KEY_ORDER, DEFAULT).split(",")) {
            id = id.trim();
            if (label(id) == null || out.contains(id)) continue;
            out.add(id);
        }
        for (String id : IDS) if (!out.contains(id)) out.add(id);
        return out;
    }

    public static boolean boxes(SharedPreferences sp) { return sp.getBoolean(KEY_BOXES, true); }

    /**
     * Where the photo sits, as a fraction of how far it can travel from the centre: -1 is one edge,
     * 0 the middle, +1 the other. Free, not a grid, so it can be put anywhere inside its area.
     * The old three-position setting is read as -1 / 0 / +1 so an upgrade keeps the picture where it was.
     */
    public static float photoFx(SharedPreferences sp) {
        if (sp.contains("photoFx")) return frac(sp.getFloat("photoFx", 0f));
        return sp.getInt("photoGx", 1) - 1;
    }

    public static float photoFy(SharedPreferences sp) {
        if (sp.contains("photoFy")) return frac(sp.getFloat("photoFy", 0f));
        return sp.getInt("photoGy", 1) - 1;
    }

    public static float frac(float v) { return v < -1f ? -1f : (v > 1f ? 1f : v); }

    /** The panel the buttons sit on. */
    public static LinearLayout panel(Context c, float ui) {
        LinearLayout d = new LinearLayout(c);
        d.setOrientation(LinearLayout.VERTICAL);
        d.setPadding(G.dp(c, 8), G.dp(c, 10 * ui), G.dp(c, 8), G.dp(c, 10 * ui));
        d.setBackground(T.mode(c) == 3 ? T.card(c, 34) : G.grad(c, 34, new int[]{0x40FFFFFF, 0x18FFFFFF}, 0x55FFFFFF));
        return d;
    }

    /**
     * One deck button: a badge with the app's own icon and the label under it. With the frame
     * switched off the badge goes see-through, but a button that is on keeps its accent fill so the
     * state is still readable.
     */
    public static LinearLayout cell(Context c, int icon, String label, boolean on, boolean boxes, float ui, Runnable action) {
        LinearLayout cell = new LinearLayout(c);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        Drawable bgd = on ? T.accentBg(c, 30)
                : boxes ? G.round(c, 30, 0x22FFFFFF) : G.round(c, 30, 0x00000000);
        cell.addView(T.badge(c, icon, Math.round(58 * ui), Math.round(26 * ui), bgd, 0xFFFFFFFF));
        TextView l = G.tv(c, label, Math.round(11 * ui), 0xFFFFFFFF);
        l.setGravity(Gravity.CENTER);
        // Two lines, not one: a weighted cell is first measured at zero width, and a single-line
        // label keeps that zero-width layout, so the words never reach the screen.
        l.setMaxLines(2);
        l.setEllipsize(android.text.TextUtils.TruncateAt.END);
        l.setPadding(0, G.dp(c, 5), 0, 0);
        l.setTag("label");
        cell.addView(l, new LinearLayout.LayoutParams(-1, -2));
        if (action != null) tap(cell, action);
        return cell;
    }

    /**
     * Lays the buttons out four to a row. A full row spreads evenly; a short last row keeps the same
     * button size and centres itself, so any count from one to eight sits right instead of being
     * crushed against one edge.
     */
    public static void rows(Context c, LinearLayout deck, List<View> cells, float ui) {
        for (int i = 0; i < cells.size(); i += 4) {
            LinearLayout row = new LinearLayout(c);
            row.setPadding(0, G.dp(c, 6 * ui), 0, G.dp(c, 6 * ui));
            int n = Math.min(4, cells.size() - i);
            if (n < 4) {
                float side = (4 - n) / 2f;
                View left = new View(c);
                row.addView(left, new LinearLayout.LayoutParams(0, 1, side));
            }
            for (int k = 0; k < n; k++) row.addView(cells.get(i + k), new LinearLayout.LayoutParams(0, -2, 1f));
            if (n < 4) {
                float side = (4 - n) / 2f;
                View right = new View(c);
                row.addView(right, new LinearLayout.LayoutParams(0, 1, side));
            }
            deck.addView(row);
        }
    }

    /**
     * Runs the action on touch down, not on release: the finger has already said what it wants, so
     * the work starts at once and the pressed state and the redraw are the feedback that follows it.
     * Consumes the gesture so the same button cannot also fire its click listener.
     */
    static final String TAP_DOWN = "tap-down";

    public static void tap(View v, Runnable action) {
        v.setTag(TAP_DOWN);
        v.setOnTouchListener((view, e) -> {
            switch (e.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.setPressed(true);
                    view.performHapticFeedback(android.view.HapticFeedbackConstants.CONTEXT_CLICK);
                    action.run();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.setPressed(false);
                    return true;
                default:
                    return true;
            }
        });
    }

    /** Joins ids back into the comma string the preferences store. */
    public static String join(List<String> ids) {
        StringBuilder sb = new StringBuilder();
        for (String id : ids) {
            if (id == null || id.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append(',');
            sb.append(id.trim());
        }
        return sb.toString();
    }
}
