package com.r3.phone;

import android.app.Activity;

import com.r3.common.G;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.telecom.Call;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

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
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The ended call screen and both swipe directions, drawn by their real activities. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class CallFixShots {

    private static void prefs(String lang, int theme) {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", lang).putInt("theme", theme).putInt("accent", 6).putInt("wall", 0).apply();
    }

    @Test public void endedCallHasNoSimLine() throws Exception {
        prefs("ar", 3);
        RuntimeEnvironment.setQualifiers("ar-rEG-w411dp-h891dp-xhdpi");
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .grantPermissions(android.Manifest.permission.READ_PHONE_STATE);

        Call call = mock(Call.class);
        Call.Details det = mock(Call.Details.class);
        when(call.getState()).thenReturn(Call.STATE_DISCONNECTED);
        when(call.getDetails()).thenReturn(det);
        when(det.getHandle()).thenReturn(Uri.fromParts("tel", "01002846010", null));
        when(det.getConnectTimeMillis()).thenReturn(System.currentTimeMillis() - 42000L);
        when(det.getCallDirection()).thenReturn(Call.Details.DIRECTION_INCOMING);
        // the label this phone actually hands out for its own account
        android.telecom.PhoneAccountHandle handle = new android.telecom.PhoneAccountHandle(
                new android.content.ComponentName("com.android.server.telecom", "TelecomService"), "Oppo_LocalQuickDisconnected, LOCAL");
        when(det.getAccountHandle()).thenReturn(handle);
        GlassInCallService.current = call;
        GlassInCallService.calls.clear();
        GlassInCallService.calls.add(call);

        Activity a = Robolectric.buildActivity(InCallActivity.class).setup().get();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        lay(decor, w, h);

        List<View> all = new ArrayList<>();
        collect(decor, all);
        StringBuilder seen = new StringBuilder();
        for (View v : all) {
            if (v instanceof TextView) {
                String t = ((TextView) v).getText().toString();
                seen.append(" | ").append(t);
                assertFalse("the SIM account label is on the call screen: " + t,
                        t.contains("Oppo_Local") || t.contains("LOCAL"));
            }
        }
        System.out.println("CALLSCREEN texts:" + seen);
        shot(decor, w, h, "call-ended-no-sim.png");
    }

    @Test public void swipeInkFollowsTheFill() {
        assertEquals(0xFF14201C, SwipeRow.inkOn(0xFF7EA69B));   // calm sage: dark ink
        assertEquals(0xFF14201C, SwipeRow.inkOn(0xFF30D158));   // bright green: dark ink
        assertEquals(0xFFFFFFFF, SwipeRow.inkOn(0xFF1B5E20));   // deep green: white ink
    }

    @Test public void swipeRightAndLeftBothThemes() throws Exception {
        for (int theme : new int[]{3, 0}) {
            for (int dir : new int[]{1, -1}) {
                prefs("ar", theme);
                RuntimeEnvironment.setQualifiers("ar-rEG-w411dp-h891dp-xhdpi");
                Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
                // the real SwipeRow, built with the colours the recents list uses, in the app's theme
                int callCol = G.callGreen(a);
                int smsCol = G.calm(a) ? 0xFF6B8CAE : T.accent(a);
                View fg = G.tv(a, "أبو ركان", 16, G.calm(a) ? 0xFF1B1B1B : 0xFFFFFFFF);
                android.widget.LinearLayout wrap = new android.widget.LinearLayout(a);
                wrap.setPadding(24, 30, 24, 30);
                wrap.addView(fg);
                SwipeRow row = new SwipeRow(a, wrap);
                boolean rightCall = a.getSharedPreferences("phone", 0).getInt("swipeRight", 0) == 0;
                if (rightCall) row.setActions(R.drawable.ic_call, callCol, R.drawable.ic_sms, smsCol);
                else row.setActions(R.drawable.ic_sms, smsCol, R.drawable.ic_call, callCol);
                android.widget.FrameLayout host = new android.widget.FrameLayout(a);
                host.setBackgroundColor(G.calm(a) ? 0xFFFAFAF8 : 0xFF101014);
                host.addView(row, new android.widget.FrameLayout.LayoutParams(-1, -2));
                int w = a.getResources().getDisplayMetrics().widthPixels;
                int h = 240;
                host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                host.layout(0, 0, w, h);
                Method reveal = SwipeRow.class.getDeclaredMethod("reveal", float.class);
                reveal.setAccessible(true);
                reveal.invoke(row, dir * 150f);
                host.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                host.layout(0, 0, w, h);
                shot(host, w, h, "swipe-" + (theme == 3 ? "calm" : "glass") + (dir > 0 ? "-right.png" : "-left.png"));
            }
        }
    }

    private static SwipeRow find(View v) {
        if (v instanceof SwipeRow) return (SwipeRow) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                SwipeRow r = find(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    private static void collect(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }

    private static void lay(View decor, int w, int h) {
        android.view.WindowInsets ins = new android.view.WindowInsets.Builder()
                .setInsets(android.view.WindowInsets.Type.systemBars(),
                        android.graphics.Insets.of(0, Math.round(24 * 2), 0, Math.round(48 * 2)))
                .build();
        decor.dispatchApplyWindowInsets(ins);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
    }

    private static void shot(View decor, int w, int h, String name) throws Exception {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(b));
        File out = new File("/tmp/fix/" + name);
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath());
    }
}
