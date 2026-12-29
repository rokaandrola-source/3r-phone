package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.WindowInsets;

import com.r3.common.G;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/**
 * The buttons editor on the call-screen page, drawn in every theme with the same rows on and off
 * as the phone showed: the switch has to read as a switch in both states, the knob has to sit
 * inside the pill, and the grip has to be visible on every row.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class CallSwitchShots {

    private static final String ALL = "mute,speaker,keypad,hold,merge,addcall,notes,bt";
    private static final String OFF = "merge,addcall,notes";

    private void prefs(int theme) {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "en").putInt("theme", theme).putInt("accent", 0).putInt("wall", 0)
                .putString("inCallBtns", ALL).putString("inCallBtnOff", OFF)
                .putBoolean("inCallBoxes", true).putBoolean("hideNumbers", false)
                .apply();
    }

    @Test public void glass() throws Exception { shot(0); }
    @Test public void dark() throws Exception { shot(1); }
    @Test public void black() throws Exception { shot(2); }
    @Test public void calm() throws Exception { shot(3); }

    private void shot(int theme) throws Exception {
        prefs(theme);
        ActivityController<CallScreenActivity> ctl = Robolectric.buildActivity(CallScreenActivity.class).setup();
        CallScreenActivity a = ctl.get();
        a.expand();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        WindowInsets ins = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(),
                        android.graphics.Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48)))
                .build();
        decor.dispatchApplyWindowInsets(ins);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int h = Math.max(decor.getMeasuredHeight(), G.dp(a, 400));
        decor.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(T.opaquePage(a));
        decor.draw(c);
        File out = new File("/tmp/study/callswitch-t" + theme + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath() + " " + w + "x" + h);
    }
}
