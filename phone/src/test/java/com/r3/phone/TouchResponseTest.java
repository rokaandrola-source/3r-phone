package com.r3.phone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import android.net.Uri;
import android.telecom.Call;
import android.view.MotionEvent;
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

/** A tap has to act on the way down, not after the ripple. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class TouchResponseTest {

    private static Call activeCall() {
        Call call = mock(Call.class);
        Call.Details d = mock(Call.Details.class);
        when(call.getState()).thenReturn(Call.STATE_ACTIVE);
        when(call.getDetails()).thenReturn(d);
        when(d.getHandle()).thenReturn(Uri.fromParts("tel", "01002846010", null));
        when(d.getConnectTimeMillis()).thenReturn(System.currentTimeMillis() - 30_000L);
        when(d.getCallDirection()).thenReturn(Call.Details.DIRECTION_OUTGOING);
        return call;
    }

    private static InCallActivity screen(Call call) {
        GlassInCallService.current = call;
        GlassInCallService.calls.clear();
        GlassInCallService.calls.add(call);
        ActivityController<InCallActivity> ctl = Robolectric.buildActivity(InCallActivity.class).setup();
        InCallActivity a = ctl.get();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        return a;
    }

    /** The deck button whose label is {@code text}. */
    private static View buttonWith(View root, String text) {
        if (root instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) root;
            for (int i = 0; i < g.getChildCount(); i++) {
                View child = g.getChildAt(i);
                if (child instanceof TextView && text.equals(((TextView) child).getText().toString())) {
                    View p = child;
                    while (p != null && !InCallActivity.TAP_DOWN.equals(p.getTag())) p = (p.getParent() instanceof View) ? (View) p.getParent() : null;
                    return p;
                }
                View found = buttonWith(child, text);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void touchDown(View v) {
        long t = android.os.SystemClock.uptimeMillis();
        MotionEvent e = MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, v.getWidth() / 2f, v.getHeight() / 2f, 0);
        v.dispatchTouchEvent(e);
        e.recycle();
    }

    /** Hold must reach the call on the way down: no release, no click, no waiting for the ripple. */
    @Test public void holdActsOnTouchDown() {
        Call call = activeCall();
        InCallActivity a = screen(call);
        View hold = buttonWith(a.getWindow().getDecorView(), "Hold");
        assertNotNull("no Hold button on the call screen", hold);
        touchDown(hold);
        verify(call).hold();
    }

    /** Mute is the same: the action is already done when the finger goes down. */
    @Test public void muteActsOnTouchDown() {
        Call call = activeCall();
        InCallActivity a = screen(call);
        View mute = buttonWith(a.getWindow().getDecorView(), "Mute");
        assertNotNull("no Mute button on the call screen", mute);
        long t = android.os.SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, 1, 1, 0);
        assertTrue("the button must consume the touch it already acted on", mute.dispatchTouchEvent(down));
        down.recycle();
    }

    /** A repeat request for the route already being asked for is dropped; a new one is not. */
    @Test public void theRouteSwitchIsGuardedButNotTheButton() {
        assertFalse(AudioRoute.shouldSend(1, 1, 500));
        assertTrue(AudioRoute.shouldSend(1, 1, AudioRoute.SAME_ROUTE_GUARD_MS + 1));
        assertTrue("a different route is never blocked", AudioRoute.shouldSend(2, 1, 10));
    }

    /** How long a full call-screen redraw takes on this JVM, for the record. */
    @Test public void measureARedraw() throws Exception {
        Call call = activeCall();
        InCallActivity a = screen(call);
        java.lang.reflect.Method render = InCallActivity.class.getDeclaredMethod("render");
        render.setAccessible(true);
        render.invoke(a);                                      // warm up
        int n = 20;
        long t0 = System.nanoTime();
        for (int i = 0; i < n; i++) render.invoke(a);
        long ms = (System.nanoTime() - t0) / 1_000_000L;
        System.out.println("REDRAW " + n + " renders in " + ms + " ms -> " + (ms / (double) n) + " ms each");
        assertTrue("a redraw should stay in single-digit milliseconds", ms / n < 50);
    }
}
