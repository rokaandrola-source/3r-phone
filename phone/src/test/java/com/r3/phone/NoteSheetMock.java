package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.io.File;
import java.io.FileOutputStream;

/**
 * A design still, not app code: the little sheet that would come up when a call ends, asking
 * «كتبت حاجة؟» over the log, in the calm theme. Drawn here so it can be shown before it is built.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class NoteSheetMock {

    private static int dp(Activity a, float v) { return G.dp(a, v); }

    @Test public void theSheetOverTheLog() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6)
                .putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), "ar");

        Activity a = Robolectric.buildActivity(Activity.class).setup().get();
        a.setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        ShadowLooper.idleMainLooper();

        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(0xFFFAFAF8);

        // ---- what is behind: four log rows, dimmed ----
        LinearLayout page = new LinearLayout(a);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(a, 16), dp(a, 70), dp(a, 16), 0);
        String[][] rows = {
                {"أبو ركان", "01002846010", "2:14", "النهاردة 4:32 م"},
                {"منى", "01001112222", "0:41", "النهاردة 2:05 م"},
                {"محمود النجار", "01234567890", "5:02", "امبارح 7:18 م"},
                {"شركة النور", "0223456789", "1:20", "امبارح 11:40 ص"},
        };
        for (String[] r : rows) {
            LinearLayout card = new LinearLayout(a);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 12));
            card.setBackground(T.card(a, 18));
            View av = new View(a);
            av.setBackground(G.round(a, 24, 0xFFE7EAE4));
            card.addView(av, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));
            LinearLayout col = new LinearLayout(a);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(dp(a, 12), 0, 0, 0);
            TextView nm = G.tv(a, r[0], 16, 0xFF1B1B1B);
            nm.setTypeface(Loc.bold());
            col.addView(nm);
            TextView sub = G.tv(a, r[1], 12, 0x991B1B1B);
            col.addView(sub);
            card.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
            TextView when = G.tv(a, r[2] + "\n" + r[3], 11, 0x991B1B1B);
            when.setGravity(Gravity.END);
            card.addView(when);
            LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
            cl.bottomMargin = dp(a, 10);
            page.addView(card, cl);
        }
        root.addView(page, new FrameLayout.LayoutParams(-1, -1));

        View scrim = new View(a);
        scrim.setBackgroundColor(0x66000000);
        root.addView(scrim, new FrameLayout.LayoutParams(-1, -1));

        // ---- the sheet itself ----
        LinearLayout sheet = new LinearLayout(a);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setPadding(dp(a, 18), dp(a, 16), dp(a, 18), dp(a, 18));
        sheet.setBackground(T.card(a, 26));

        View grab = new View(a);
        grab.setBackground(G.round(a, 3, 0xFFD8DCD4));
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(dp(a, 40), dp(a, 5));
        gl.gravity = Gravity.CENTER_HORIZONTAL;
        gl.bottomMargin = dp(a, 14);
        sheet.addView(grab, gl);

        TextView title = G.tv(a, "كتبت حاجة؟", 19, 0xFF1B1B1B);
        title.setTypeface(Loc.bold());
        sheet.addView(title);
        TextView sub = G.tv(a, "أبو ركان · 01002846010 · مكالمة 2:14", 12, 0x991B1B1B);
        sub.setPadding(0, dp(a, 4), 0, dp(a, 12));
        sheet.addView(sub);

        EditText note = Loc.edit(a);
        note.setHint("اكتب ملاحظة عن المكالمة…");
        note.setHintTextColor(0x8A1B1B1B);
        note.setTextColor(0xFF1B1B1B);
        note.setTextSize(14);
        note.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 12));
        note.setBackground(G.round(a, 14, 0xFFF1F2EE));
        note.setMinLines(2);
        sheet.addView(note, new LinearLayout.LayoutParams(-1, -2));

        // the reminder option, as a chip row under the box
        LinearLayout chips = new LinearLayout(a);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(0, dp(a, 10), 0, dp(a, 14));
        String[] chipText = {"فكرني بعد ساعة", "بكرة الصبح", "بعد أسبوع"};
        for (String c : chipText) {
            TextView chip = G.tv(a, c, 12, 0xFF1B1B1B);
            chip.setPadding(dp(a, 12), dp(a, 8), dp(a, 12), dp(a, 8));
            chip.setBackground(G.round(a, 16, 0xFFF1F2EE));
            LinearLayout.LayoutParams cpl = new LinearLayout.LayoutParams(-2, -2);
            cpl.rightMargin = dp(a, 8);
            chips.addView(chip, cpl);
        }
        sheet.addView(chips);

        LinearLayout buttons = new LinearLayout(a);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        TextView later = G.tv(a, "فكرني بعدين", 14, 0xFF1B1B1B);
        later.setGravity(Gravity.CENTER);
        later.setTypeface(Loc.bold());
        later.setPadding(0, dp(a, 13), 0, dp(a, 13));
        later.setBackground(G.round(a, 18, 0xFFF1F2EE));
        buttons.addView(later, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView save = G.tv(a, "احفظ الملاحظة", 14, 0xFFFFFFFF);
        save.setGravity(Gravity.CENTER);
        save.setTypeface(Loc.bold());
        save.setPadding(0, dp(a, 13), 0, dp(a, 13));
        save.setBackground(G.round(a, 18, T.accent(a)));
        LinearLayout.LayoutParams sl = new LinearLayout.LayoutParams(0, -2, 1f);
        sl.leftMargin = dp(a, 10);
        buttons.addView(save, sl);
        sheet.addView(buttons);

        FrameLayout.LayoutParams shl = new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM);
        shl.leftMargin = dp(a, 10);
        shl.rightMargin = dp(a, 10);
        shl.bottomMargin = dp(a, 12);
        root.addView(sheet, shl);

        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        ShadowLooper.idleMainLooper();

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fo = new FileOutputStream(new File(dir, "post-call-note.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fo);
        fo.close();
    }
}
