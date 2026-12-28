package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import com.r3.common.G;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** The answer-style card, drawn in each look, so the name and the hint can be judged on it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class AnswerShots {

    private void shot(String name, int theme, String lang) throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit()
                .putString("lang", lang).putInt("theme", theme).putInt("accent", 0).putInt("wall", 0).apply();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), lang);
        Activity a = Robolectric.buildActivity(Activity.class).setup().get();
        View card = AnswerPick.card(a, () -> {});
        int w = G.dp(a, 360), h = G.dp(a, 420);
        card.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
        card.layout(0, 0, w, card.getMeasuredHeight());
        Bitmap bmp = Bitmap.createBitmap(w, Math.max(h, card.getMeasuredHeight()), Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        cv.drawColor(theme == 3 ? 0xFFEDEDED : 0xFF2A2A2A);
        card.draw(cv);
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, "ans-" + name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT ans-" + name);
    }

    @Test public void bothLooks() throws Exception {
        shot("calm-ar", 3, "ar");
        shot("dark-ar", 1, "ar");
        shot("glass-ar", 0, "ar");
        shot("dark-en", 1, "en");
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }
}
