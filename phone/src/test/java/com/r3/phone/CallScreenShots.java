package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Build;
import android.telecom.Call;
import android.view.View;
import android.view.WindowInsets;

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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Draws the real call screen at several phone sizes and writes the pictures out, so the layout can be
 * looked at instead of guessed. Runs on the JVM through Robolectric's native graphics.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34)
public class CallScreenShots {

    @Test public void small() throws Exception { shot("w360dp-h640dp-xhdpi", "small-360x640", false, false); }
    @Test public void medium() throws Exception { shot("w411dp-h891dp-xhdpi", "medium-411x891", false, false); }
    @Test public void large() throws Exception { shot("w480dp-h1000dp-xxhdpi", "large-480x1000", false, false); }
    @Test public void smallKeypad() throws Exception { shot("w360dp-h640dp-xhdpi", "small-360x640-keypad", true, false); }
    @Test public void smallTwoCalls() throws Exception { shot("w360dp-h640dp-xhdpi", "small-360x640-two-calls", false, true); }

    private void shot(String qualifiers, String name, boolean keypad, boolean twoCalls) throws Exception {
        RuntimeEnvironment.setQualifiers(qualifiers);

        Call call = mock(Call.class);
        Call.Details det = mock(Call.Details.class);
        when(call.getState()).thenReturn(Call.STATE_ACTIVE);
        when(call.getDetails()).thenReturn(det);
        when(det.getHandle()).thenReturn(Uri.fromParts("tel", "01002846010", null));
        when(det.getConnectTimeMillis()).thenReturn(System.currentTimeMillis() - 65000L);
        when(det.getCallDirection()).thenReturn(Call.Details.DIRECTION_OUTGOING);
        GlassInCallService.current = call;
        GlassInCallService.calls.clear();
        GlassInCallService.calls.add(call);
        if (twoCalls) {
            Call held = mock(Call.class);
            Call.Details hd = mock(Call.Details.class);
            when(held.getState()).thenReturn(Call.STATE_HOLDING);
            when(held.getDetails()).thenReturn(hd);
            when(hd.getHandle()).thenReturn(Uri.fromParts("tel", "01122334455", null));
            GlassInCallService.calls.add(held);
        }

        ActivityController<InCallActivity> ctl = Robolectric.buildActivity(InCallActivity.class).setup();
        Activity a = ctl.get();
        View decor = a.getWindow().getDecorView();

        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;

        // The system bars a real phone has: a status bar on top, navigation on the bottom.
        if (Build.VERSION.SDK_INT >= 29) {
            WindowInsets ins = new WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.systemBars(),
                            android.graphics.Insets.of(0, dp(a, 24), 0, dp(a, 48)))
                    .build();
            decor.dispatchApplyWindowInsets(ins);
        }

        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);

        if (keypad) {
            View btn = byText(decor, "Keypad");
            if (btn != null) btn.performClick();
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
        }

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));

        File out = new File("/tmp/shots/" + name + ".png");
        File parent = out.getParentFile();
        if (parent != null) parent.mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath() + " " + w + "x" + h);
    }

    /** Finds the clickable deck button whose label is this text. */
    private static View byText(View v, String text) {
        if (v instanceof android.widget.TextView && text.equals(((android.widget.TextView) v).getText().toString())) {
            View p = v;
            while (p.getParent() instanceof View && !(p instanceof android.view.ViewGroup && p.isClickable())) p = (View) p.getParent();
            return p;
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byText(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }

    private static int dp(Activity a, int v) {
        return Math.round(v * a.getResources().getDisplayMetrics().density);
    }
}
