package com.r3.phone;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.r3.common.G;
import com.r3.common.Loc;

import java.util.Calendar;

/**
 * The sheet that comes up when a call ends, asking «كتبت حاجة؟».
 *
 * <p>It only ever opens from the call screen and only when the switch in Settings is on. The note is
 * saved on the number, and a reminder is one alarm at the time the person tapped - an hour, tomorrow
 * morning, or in a week.</p>
 */
public class NoteSheetActivity extends Activity {

    static void open(Activity from, String number, String name, long seconds) {
        try {
            from.startActivity(new Intent(from, NoteSheetActivity.class)
                    .putExtra("number", number)
                    .putExtra("name", name)
                    .putExtra("seconds", seconds)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_ANIMATION));
        } catch (Exception ignored) {}
    }

    private int dp(float v) { return G.dp(this, v); }

    @Override protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(Loc.wrap(base));
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        G.style(this);
        final String number = getIntent().getStringExtra("number");
        final String name = getIntent().getStringExtra("name");
        final long seconds = getIntent().getLongExtra("seconds", 0);
        if (number == null || number.trim().isEmpty()) { finish(); return; }
        if (!Notes.on(this)) { finish(); return; }   // the switch can go off between the call and this sheet

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0x99000000);
        root.setOnClickListener(v -> finish());
        setContentView(root);

        LinearLayout sheet = new LinearLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(18), dp(16), dp(18), dp(18));
        sheet.setBackground(T.card(this, 26));
        sheet.setOnClickListener(v -> { });

        View grab = new View(this);
        grab.setBackground(G.round(this, 3, 0xFFD8DCD4));
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(dp(40), dp(5));
        gl.gravity = Gravity.CENTER_HORIZONTAL;
        gl.bottomMargin = dp(14);
        sheet.addView(grab, gl);

        TextView title = G.tv(this, "كتبت حاجة؟", 19, G.pageInk(this, 0xFFF2F4F8));
        title.setTypeface(Loc.bold());
        sheet.addView(title);
        String who = name == null || name.trim().isEmpty() ? number : name;
        String sub = who + " · " + number + (seconds > 0 ? " · " + Stats.length(seconds) : "");
        TextView subT = G.tv(this, sub, 12, G.pageInk(this, 0x99F2F4F8));
        subT.setPadding(0, dp(4), 0, dp(12));
        sheet.addView(subT);

        final EditText note = Loc.edit(this);
        note.setHint("اكتب ملاحظة عن المكالمة…");
        note.setHintTextColor(G.fg(this, 0x8A000000));
        note.setTextColor(G.fg(this, 0xFF000000));
        note.setTextSize(14);
        note.setPadding(dp(14), dp(12), dp(14), dp(12));
        note.setBackground(G.round(this, 14, 0xFFF1F2EE));
        note.setMinLines(2);
        String old = Notes.last(this, number);
        if (!old.isEmpty()) note.setText(old);
        sheet.addView(note, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(0, dp(10), 0, dp(14));
        addChip(chips, "فكرني بعد ساعة", note, number, name, 60L * 60_000L);
        addChip(chips, "بكرة الصبح", note, number, name, tomorrowMorning());
        addChip(chips, "بعد أسبوع", note, number, name, 7L * 24 * 60 * 60_000L);
        sheet.addView(chips);

        LinearLayout buttons = new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        TextView later = G.tv(this, "بعدين", 14, G.fg(this, 0xFF000000));
        later.setGravity(Gravity.CENTER);
        later.setTypeface(Loc.bold());
        later.setPadding(0, dp(13), 0, dp(13));
        later.setBackground(G.round(this, 18, 0xFFF1F2EE));
        later.setOnClickListener(v -> finish());
        buttons.addView(later, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView save = G.tv(this, "احفظ الملاحظة", 14, 0xFFFFFFFF);
        save.setGravity(Gravity.CENTER);
        save.setTypeface(Loc.bold());
        save.setPadding(0, dp(13), 0, dp(13));
        save.setBackground(G.round(this, 18, T.accent(this)));
        save.setOnClickListener(v -> {
            String text = note.getText().toString().trim();
            if (!text.isEmpty()) Notes.save(this, number, text);
            Toast.makeText(this, text.isEmpty() ? Loc.t("Nothing written") : Loc.t("The note is saved"),
                    Toast.LENGTH_SHORT).show();
            finish();
        });
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(0, -2, 1f);
        sl.leftMargin = dp(10);
        buttons.addView(save, sl);
        sheet.addView(buttons);

        FrameLayout.LayoutParams shl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        shl.leftMargin = dp(10);
        shl.rightMargin = dp(10);
        shl.bottomMargin = dp(12);
        root.addView(sheet, shl);
    }

    private void addChip(LinearLayout row, String label, final EditText note, final String number,
                         final String name, final long delay) {
        TextView chip = G.tv(this, label, 12, G.fg(this, 0xFF000000));
        chip.setPadding(dp(12), dp(8), dp(12), dp(8));
        chip.setBackground(G.round(this, 16, 0xFFF1F2EE));
        chip.setOnClickListener(v -> {
            String text = note.getText().toString().trim();
            if (!text.isEmpty()) Notes.save(this, number, text);
            long at = System.currentTimeMillis() + delay;
            Notes.remind(this, number, name, at);
            Toast.makeText(this, Loc.t("A reminder at") + " " + Notes.when(at), Toast.LENGTH_LONG).show();
            finish();
        });
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.rightMargin = dp(8);
        row.addView(chip, p);
    }

    private long tomorrowMorning() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_MONTH, 1);
        c.set(Calendar.HOUR_OF_DAY, 9);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        return c.getTimeInMillis() - System.currentTimeMillis();
    }
}
