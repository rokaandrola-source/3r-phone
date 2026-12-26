package com.r3.phone;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.view.DragEvent;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * «تخصيص شاشة المكالمة»: a live preview of the call screen, the buttons it shows and their order,
 * the frame around them, where the photo sits, and whether the number is shown. Everything here
 * writes the same preferences the call screen reads, so a save is in effect on the next call.
 */
public class CallScreenActivity extends Activity {

    private static final String CONTACT = "Mohamed Gamil";
    private static final String NUMBER = "0100 000 0000";

    private SharedPreferences sp;
    private LinearLayout box;
    private ScrollView sv;

    private final List<String> order = new ArrayList<>();
    private final Set<String> off = new HashSet<>();
    private boolean boxes = true, hideNumbers = false, expanded = false, selected = false, dirty = false;
    private float fx = 0f, fy = 0f;
    /** The photo, its selection ring and its pulse rings: one group, one offset. */
    private final List<View> photoGroup = new ArrayList<>();
    private float groupMaxX = 1f, groupMaxY = 1f;
    private String dragging;
    private int dragTarget = -1;
    private boolean queued;

    private View ring, hint;
    private LinearLayout btnCard;

    private int dp(float v) { return G.dp(this, v); }

    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    @Override protected void onCreate(android.os.Bundle b) {
        super.onCreate(b);
        G.style(this);
        sp = T.sp(this);
        load();

        FrameLayout root = new FrameLayout(this);
        T.root(this, root);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        root.addView(col, new FrameLayout.LayoutParams(-1, -1));
        G.insets(root, col);

        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(14), dp(12), dp(16), dp(4));
        View back = T.badge(this, R.drawable.ic_back, 44, 24, T.card(this, 22), 0xFFFFFFFF);
        back.setOnClickListener(v -> leave());
        head.addView(back);
        TextView t = G.tv(this, "Call screen", 24, 0xFFFFFFFF);
        t.setTypeface(Loc.bold());
        t.setPadding(dp(14), 0, 0, 0);
        head.addView(t);
        col.addView(head);

        sv = new ScrollView(this);
        sv.setVerticalScrollBarEnabled(false);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), 0, dp(16), dp(30));
        sv.addView(box);
        col.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);
        build();
    }

    private void load() {
        order.clear();
        order.addAll(CallDeck.all(sp));
        off.clear();
        for (String s : sp.getString(CallDeck.KEY_OFF, "").split(",")) {
            s = s.trim();
            if (!s.isEmpty()) off.add(s);
        }
        boxes = CallDeck.boxes(sp);
        hideNumbers = sp.getBoolean("hideNumbers", false);
        fx = CallDeck.photoFx(sp);
        fy = CallDeck.photoFy(sp);
    }

    /**
     * Rebuilds on the next turn of the main thread, never inside the touch, drag or layout pass that
     * asked for it. Tearing views out of a ViewGroup while it is dispatching or drawing is what puts
     * a null in its child list, and the framework then crashes on it while drawing (hasChildWithZ).
     */
    private void refresh() {
        if (queued) return;
        queued = true;
        View anchor = box == null ? null : box;
        Runnable r = () -> {
            queued = false;
            if (isFinishing() || isDestroyed()) return;
            build();
        };
        if (anchor != null) anchor.post(r); else new android.os.Handler(getMainLooper()).post(r);
    }

    private void build() {
        if (isFinishing() || isDestroyed()) return;
        int keep = sv == null ? 0 : sv.getScrollY();
        box.removeAllViews();
        box.addView(previewCard());
        box.addView(T.section(this, "Buttons shown"));
        box.addView(buttonsCard());
        box.addView(T.section(this, "Look"));
        box.addView(lookCard());
        box.addView(T.section(this, "Numbers"));
        box.addView(numbersCard());
        box.addView(actions());
        if (sv != null) sv.post(() -> sv.scrollTo(0, keep));
    }

    // ---- live preview ----

    private View previewCard() {
        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        screen.setGravity(Gravity.CENTER_HORIZONTAL);
        screen.setBackground(T.card(this, 26));
        screen.setPadding(dp(12), dp(16), dp(12), dp(16));

        final int av = dp(76);
        final int outer = dp(150);
        FrameLayout area = new FrameLayout(this);
        screen.addView(area, new LinearLayout.LayoutParams(-1, dp(176)));

        photoGroup.clear();
        // The two rings are the call screen's pulse, drawn still here so the preview shows the whole
        // group moving: photo, selection box and rings travel together.
        for (int i = 0; i < 2; i++) {
            int size = i == 0 ? dp(118) : outer;
            View r = new View(this);
            GradientDrawable g = new GradientDrawable();
            g.setShape(GradientDrawable.OVAL);
            g.setColor(0x00000000);
            g.setStroke(dp(2), i == 0 ? 0x2E5E8574 : 0x1F5E8574);
            r.setBackground(g);
            area.addView(r, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
            photoGroup.add(r);
        }

        final TextView photo = G.tv(this, initials(Loc.t(CONTACT)), 22, 0xFFFFFFFF);
        photo.setTypeface(Loc.bold());
        photo.setGravity(Gravity.CENTER);
        photo.setBackground(G.round(this, 38, T.accent(this)));
        photo.setTextColor(0xFFFFFFFF);
        area.addView(photo, new FrameLayout.LayoutParams(av, av, Gravity.CENTER));
        photoGroup.add(photo);

        ring = selectionRing();
        area.addView(ring, new FrameLayout.LayoutParams(dp(92), dp(92), Gravity.CENTER));
        ring.setVisibility(selected ? View.VISIBLE : View.GONE);
        photoGroup.add(ring);

        area.addOnLayoutChangeListener((v, l, t, r, bo, ol, ot, or, ob) -> {
            groupMaxX = Math.max(0, (r - l - outer) / 2f);
            groupMaxY = Math.max(0, (bo - t - outer) / 2f);
            movePhoto(fx * groupMaxX, fy * groupMaxY);
        });
        dragPhoto(area, photo);

        TextView name = G.tv(this, Loc.t(CONTACT), 21, 0xFFFFFFFF);
        name.setTypeface(Loc.bold());
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, dp(6), 0, 0);
        screen.addView(name);

        if (!hideNumbers) {
            TextView num = G.tv(this, "\u202A" + NUMBER + "\u202C", 14, 0x99FFFFFF);
            num.setGravity(Gravity.CENTER);
            num.setPadding(0, dp(4), 0, 0);
            screen.addView(num);
        }
        TextView st = G.tv(this, Loc.t("Call in progress") + "  \u00B7  00:42", 12, 0x99FFFFFF);
        st.setGravity(Gravity.CENTER);
        st.setPadding(0, dp(4), 0, 0);
        screen.addView(st);

        LinearLayout deck = CallDeck.panel(this, 1f);
        List<View> cells = new ArrayList<>();
        for (String id : order) {
            if (off.contains(id)) continue;
            cells.add(CallDeck.cell(this, CallDeck.icon(id), CallDeck.label(id), false, boxes, 1f, null));
        }
        // Every button can be switched off; an empty deck is a blank bar, so it is not drawn at all.
        if (!cells.isEmpty()) {
            CallDeck.rows(this, deck, cells, 1f);
            LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-1, -2);
            dl.topMargin = dp(12);
            screen.addView(deck, dl);
        }

        View end = T.badge(this, R.drawable.ic_call_end, 66, 30, G.red(this, 33), 0xFFFFFFFF);
        LinearLayout.LayoutParams el = new LinearLayout.LayoutParams(dp(66), dp(66));
        el.topMargin = dp(14);
        el.gravity = Gravity.CENTER_HORIZONTAL;
        screen.addView(end, el);

        hint = G.tv(this, "Tap the photo to select it, then drag it anywhere. It snaps to the nearest spot.", 12, T.accent(this));
        hint.setPadding(dp(4), dp(10), dp(4), 0);
        hint.setVisibility(selected ? View.VISIBLE : View.GONE);
        screen.addView(hint);
        return screen;
    }

    /** The dashed box and four corner handles that say the photo can be moved. */
    private View selectionRing() {
        FrameLayout sel = new FrameLayout(this);
        GradientDrawable dash = new GradientDrawable();
        dash.setColor(0x00000000);
        dash.setStroke(dp(2), T.accent(this), dp(5), dp(4));
        dash.setCornerRadius(dp(42));
        sel.setBackground(dash);
        for (int i = 0; i < 4; i++) {
            View h = new View(this);
            h.setBackground(G.round(this, 3, T.accent(this)));
            FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(dp(9), dp(9));
            hp.gravity = (i < 2 ? Gravity.TOP : Gravity.BOTTOM) | ((i % 2 == 0) ? Gravity.START : Gravity.END);
            hp.setMargins(dp(-2), dp(-2), dp(-2), dp(-2));
            sel.addView(h, hp);
        }
        return sel;
    }

    /** Moves the whole group by one offset, so the rings can never drift away from the photo. */
    private void movePhoto(float dx, float dy) {
        for (View v : photoGroup) {
            v.setTranslationX(dx);
            v.setTranslationY(dy);
        }
    }

    /**
     * Free drag inside the photo's area: no grid, no snapping. The offset is kept as a fraction of
     * how far the group can travel, which is what the call screen reads, so wherever it is dropped
     * is where it sits on a real call.
     */
    private void dragPhoto(FrameLayout area, TextView photo) {
        photo.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY, startX, startY;
            public boolean onTouch(View v, MotionEvent e) {
                switch (e.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        downX = e.getRawX();
                        downY = e.getRawY();
                        startX = fx * groupMaxX;
                        startY = fy * groupMaxY;
                        if (!selected) {
                            selected = true;
                            ring.setVisibility(View.VISIBLE);
                            hint.setVisibility(View.VISIBLE);
                        }
                        v.setPressed(true);
                        return true;
                    case MotionEvent.ACTION_MOVE: {
                        float x = startX + (e.getRawX() - downX);
                        float y = startY + (e.getRawY() - downY);
                        x = Math.max(-groupMaxX, Math.min(groupMaxX, x));
                        y = Math.max(-groupMaxY, Math.min(groupMaxY, y));
                        movePhoto(x, y);
                        return true;
                    }
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL: {
                        v.setPressed(false);
                        float x = Math.max(-groupMaxX, Math.min(groupMaxX, startX + (e.getRawX() - downX)));
                        float y = Math.max(-groupMaxY, Math.min(groupMaxY, startY + (e.getRawY() - downY)));
                        fx = CallDeck.frac(x / groupMaxX);
                        fy = CallDeck.frac(y / groupMaxY);
                        dirty = true;
                        movePhoto(fx * groupMaxX, fy * groupMaxY);
                        return true;
                    }
                }
                return false;
            }
        });
    }

    private String initials(String name) {
        String[] w = name.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < w.length && i < 2; i++) if (!w[i].isEmpty()) sb.append(w[i].charAt(0));
        return sb.toString();
    }

    // ---- buttons ----

    private View buttonsCard() {
        LinearLayout card = T.group(this);
        btnCard = card;
        fillButtons(card);
        return card;
    }

    private void fillButtons(LinearLayout card) {
        card.removeAllViews();
        if (!expanded) {
            LinearLayout entry = new LinearLayout(this);
            entry.setGravity(Gravity.CENTER_VERTICAL);
            entry.setPadding(dp(14), dp(12), dp(14), dp(12));
            TextView t = G.tv(this, "Edit buttons", 16, 0xFFFFFFFF);
            entry.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView v = G.tv(this, countLabel(), 14, 0x99FFFFFF);
            entry.addView(v);
            entry.addView(T.icon(this, R.drawable.ic_chevron, 20, 0x99FFFFFF));
            entry.setTag("edit-buttons");
            entry.setOnClickListener(x -> { expanded = true; refresh(); });
            card.addView(entry);
        } else {
            for (String id : order) T.add(this, card, buttonRow(id));
            card.addView(note("Drag a row by its handle. A button you switch off leaves the screen and the deck re-flows on its own. The red one is fixed."));
            card.addView(doneRow());
            card.setOnDragListener(this::onDrag);
        }
        T.add(this, card, fixedRow());
    }

    private String countLabel() {
        int n = 0;
        for (String id : order) if (!off.contains(id)) n++;
        return n + " " + Loc.t("buttons");
    }

    private View buttonRow(String id) {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(10), dp(8), dp(14), dp(8));
        r.setTag("btn:" + id);
        LinearLayout grip = grip();
        r.addView(grip);
        TextView t = G.tv(this, CallDeck.label(id), 16, 0xFFFFFFFF);
        t.setPadding(dp(12), 0, dp(6), 0);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(pill(!off.contains(id), on -> {
            if (on) off.remove(id); else off.add(id);
            dirty = true;
            refresh();
        }));
        grip.setOnTouchListener((v, e) -> {
            if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                dragging = id;
                v.startDragAndDrop(ClipData.newPlainText("button", id), new View.DragShadowBuilder(v), id, 0);
                return true;
            }
            return false;
        });
        return r;
    }

    /**
     * Reordering happens when the finger lifts, not while it moves: pulling a row out of the tree
     * mid-drag detaches the very view the drag is running on, which is what confuses the framework.
     * The target is only remembered here.
     */
    private boolean onDrag(View v, DragEvent e) {
        switch (e.getAction()) {
            case DragEvent.ACTION_DRAG_STARTED:
                dragTarget = -1;
                return true;
            case DragEvent.ACTION_DRAG_LOCATION: {
                if (dragging == null) return true;
                LinearLayout card = (LinearLayout) v;
                for (int i = 0; i < card.getChildCount(); i++) {
                    View c = card.getChildAt(i);
                    Object tag = c.getTag();
                    if (tag == null || !String.valueOf(tag).startsWith("btn:")) continue;
                    if (e.getY() < c.getBottom()) { dragTarget = order.indexOf(String.valueOf(tag).substring(4)); break; }
                }
                return true;
            }
            case DragEvent.ACTION_DROP:
                return true;
            case DragEvent.ACTION_DRAG_ENDED: {
                String id = dragging;
                int to = dragTarget;
                dragging = null;
                dragTarget = -1;
                if (id != null && to >= 0) move(id, to);
                return true;
            }
        }
        return true;
    }

    /** Moves a button to a new place in the order. Package-private so a test can drive it. */
    void move(String id, int to) {
        int from = order.indexOf(id);
        if (from < 0 || to < 0 || to >= order.size() || to == from) return;
        order.add(to, order.remove(from));
        dirty = true;
        refresh();
    }

    private View doneRow() {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.END);
        r.setPadding(dp(14), dp(4), dp(14), dp(10));
        TextView t = G.tv(this, "Done", 14, T.accent(this));
        t.setTypeface(Loc.bold());
        t.setPadding(dp(8), dp(6), dp(8), dp(6));
        r.addView(t);
        r.setTag("done");
        r.setOnClickListener(v -> { expanded = false; refresh(); });
        return r;
    }

    /** End call: it is not a choice, so it has no switch, only a "fixed" chip. */
    private View fixedRow() {
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(14), dp(10), dp(14), dp(10));
        TextView t = G.tv(this, "End call", 16, 0xFFFFFFFF);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        LinearLayout chip = new LinearLayout(this);
        chip.setGravity(Gravity.CENTER);
        chip.setBackground(G.round(this, 12, 0xFFFBEEEC));
        chip.setPadding(dp(10), dp(4), dp(10), dp(4));
        TextView f = G.tv(this, "Fixed", 12, 0xFFB4574F);
        f.setTypeface(Loc.bold());
        chip.addView(f);
        r.addView(chip);
        return r;
    }

    private LinearLayout grip() {
        LinearLayout g = new LinearLayout(this);
        g.setOrientation(LinearLayout.VERTICAL);
        g.setPadding(0, 0, dp(12), 0);
        for (int i = 0; i < 3; i++) {
            View line = new View(this);
            line.setBackground(G.round(this, 1, G.calm(this) ? 0xFFC9C9C3 : 0x66FFFFFF));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(16), dp(2));
            lp.topMargin = i == 0 ? 0 : dp(3);
            g.addView(line, lp);
        }
        return g;
    }

    // ---- look and numbers ----

    private View lookCard() {
        LinearLayout card = T.group(this);
        card.addView(settingRow("Frame around the buttons", boxes, on -> { boxes = on; dirty = true; refresh(); }));
        return card;
    }

    private View numbersCard() {
        LinearLayout card = T.group(this);
        card.addView(settingRow("Hide numbers", hideNumbers, on -> { hideNumbers = on; dirty = true; refresh(); }));
        card.addView(note("The name and the photo stay, only the number goes."));
        return card;
    }

    private View settingRow(String label, boolean on, Bool onOff) {
        LinearLayout r = new LinearLayout(this);
        r.setTag("set:" + label);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setPadding(dp(14), dp(10), dp(14), dp(10));
        TextView t = G.tv(this, label, 16, 0xFFFFFFFF);
        t.setPadding(0, 0, dp(12), 0);
        r.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        r.addView(pill(on, onOff));
        return r;
    }

    private View note(String s) {
        TextView t = G.tv(this, s, 12, 0x99FFFFFF);
        t.setPadding(dp(14), dp(2), dp(14), dp(12));
        return t;
    }

    interface Bool { void on(boolean on); }

    /** The switch: the knob travels to the other side, so on and off cannot be confused. */
    private View pill(boolean on, Bool cb) {
        FrameLayout f = new FrameLayout(this);
        f.setBackground(G.round(this, 14, on ? T.accent(this) : (G.calm(this) ? 0xFFD9D9D3 : 0x66FFFFFF)));
        View knob = new View(this);
        knob.setBackground(G.round(this, 12, 0xFFFFFFFF));
        FrameLayout.LayoutParams kp = new FrameLayout.LayoutParams(dp(20), dp(20));
        kp.gravity = (on ? Gravity.END : Gravity.START) | Gravity.CENTER_VERTICAL;
        kp.setMargins(dp(2), 0, dp(2), 0);
        f.addView(knob, kp);
        f.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(24)));
        f.setOnClickListener(v -> cb.on(!on));
        return f;
    }

    // ---- save, reset, back ----

    private View actions() {
        LinearLayout row = new LinearLayout(this);
        row.setPadding(0, dp(18), 0, 0);
        TextView save = button("Save", true);
        save.setTag("save");
        save.setOnClickListener(v -> save());
        TextView reset = button("Back to default", false);
        reset.setTag("reset");
        reset.setOnClickListener(v -> reset());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.setMarginEnd(dp(8));
        row.addView(save, lp);
        row.addView(reset, new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    private TextView button(String s, boolean primary) {
        TextView b = G.tv(this, s, 15, primary ? 0xFFFFFFFF : G.fg(this, 0xFFFFFFFF));
        b.setTypeface(Loc.bold());
        if (primary) b.setTextColor(0xFFFFFFFF);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(10), dp(12), dp(10), dp(12));
        b.setBackground(G.round(this, 18, primary ? T.accent(this) : (G.calm(this) ? 0xFFEFF5F1 : 0x33FFFFFF)));
        return b;
    }

    /** Opens the button list, the way tapping the row does. Package-private for the tests. */
    void expand() { expanded = true; build(); }

    /** The order as it stands on the page, before any save. Package-private for the tests. */
    String orderCsv() { return CallDeck.join(order); }

    private void save() {
        sp.edit()
                .putString(CallDeck.KEY_ORDER, CallDeck.join(order))
                .putString(CallDeck.KEY_OFF, CallDeck.join(new ArrayList<>(off)))
                .putBoolean(CallDeck.KEY_BOXES, boxes)
                .putBoolean("hideNumbers", hideNumbers)
                .putFloat("photoFx", fx)
                .putFloat("photoFy", fy)
                .apply();
        dirty = false;
        Toast.makeText(this, Loc.t("Saved"), Toast.LENGTH_SHORT).show();
        finish();
    }

    private void reset() {
        order.clear();
        for (String id : CallDeck.DEFAULT.split(",")) order.add(id.trim());
        off.clear();
        boxes = true;
        hideNumbers = false;
        fx = fy = 0f;
        dirty = true;
        refresh();
    }

    private void leave() {
        if (!dirty) { finish(); return; }
        new AlertDialog.Builder(this)
                .setTitle(Loc.t("You have unsaved changes"))
                .setPositiveButton(Loc.t("Save"), (d, w) -> save())
                .setNegativeButton(Loc.t("Discard"), (d, w) -> finish())
                .show();
    }

    @Override public void onBackPressed() { leave(); }
}
