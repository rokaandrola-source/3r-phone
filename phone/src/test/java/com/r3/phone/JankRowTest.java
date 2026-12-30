package com.r3.phone;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import static org.junit.Assert.assertTrue;

/** The frame-timing switch has to show the numbers it measured, under itself. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class JankRowTest {

    @Test public void theNumbersAppearUnderTheSwitch() throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        String line = "avg 17ms · worst 88ms · 3 of 240 frames over 33ms";
        app.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", "en").putInt("theme", 1).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE)
                .putBoolean(Jank.KEY, true).putString("jankLast", line).apply();
        Loc.setMode(app, "en");
        android.content.Intent it = new android.content.Intent(app, PhoneSettingsActivity.class).putExtra("group", "look");
        ActivityController<PhoneSettingsActivity> ctl = Robolectric.buildActivity(PhoneSettingsActivity.class, it).setup();
        for (int i = 0; i < 10; i++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        View decor = ctl.get().getWindow().getDecorView();
        int w = decor.getResources().getDisplayMetrics().widthPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        decor.layout(0, 0, w, decor.getMeasuredHeight());
        StringBuilder all = new StringBuilder();
        collect(decor, all);
        System.out.println("JANKROW found=" + all.toString().contains(line) + " switch=" + all.toString().contains("Frame timing"));
        assertTrue(all.toString().contains(line));
        ctl.close();
    }

    private void collect(View v, StringBuilder sb) {
        if (v instanceof TextView && ((TextView) v).getText() != null) sb.append(((TextView) v).getText()).append('\n');
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), sb);
        }
    }
}
