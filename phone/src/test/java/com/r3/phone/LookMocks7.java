package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;

import com.r3.common.G;
import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** The answer-style choice, drawn as two small screens instead of two words. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class LookMocks7 {

    @Test public void theAnswerChoice() throws Exception {
        Activity a = Robolectric.buildActivity(Activity.class).setup().get();
        a.getSharedPreferences("phone", 0).edit().clear().apply();
        a.getSharedPreferences("phone", 0).edit()
                .putString("lang", "ar").putInt("theme", 3).putInt("accent", 6).apply();
        Loc.setMode(a, "ar");

        FrameLayout root = new FrameLayout(a);
        root.setBackgroundColor(0xFF101010);
        View card = AnswerPick.card(a, () -> {});
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(G.dp(a, 400), -2);
        lp.gravity = Gravity.CENTER;
        root.addView(card, lp);

        int w = G.dp(a, 411), h = G.dp(a, 470);
        root.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(b));
        File f = new File("/tmp/study/49-answer-choice.png");
        f.getParentFile().mkdirs();
        FileOutputStream o = new FileOutputStream(f);
        b.compress(Bitmap.CompressFormat.PNG, 100, o);
        o.close();
    }
}
