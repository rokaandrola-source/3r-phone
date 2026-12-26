package com.r3.phone;

import android.app.Activity;
import android.app.Application;
import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.ScrollView;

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

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class DebugTourTest {

    private static String chain(View v) {
        StringBuilder b = new StringBuilder();
        View c = v;
        int guard = 0;
        while (c != null && guard++ < 40) {
            b.append(c.getClass().getSimpleName()).append('[').append(c.getLeft()).append(',').append(c.getTop())
                    .append(' ').append(c.getWidth()).append('x').append(c.getHeight()).append(" sy=").append(c.getScrollY()).append("] <- ");
            c = c.getParent() instanceof View ? (View) c.getParent() : null;
        }
        return b.toString();
    }

    private static View byTag(View v, String tag) {
        if (tag.equals(String.valueOf(v.getTag()))) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = byTag(g.getChildAt(i), tag);
                if (r != null) return r;
            }
        }
        return null;
    }

    @Test public void diagCallScreen() throws Exception {
        Application app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().putString("lang", "ar").putInt("theme", 3)
                .putInt("accent", 6).putInt("wall", 0).putBoolean(Tour.KEY_DONE, false).putInt(Tour.KEY_STEP, 12).apply();
        Loc.setMode(app, "ar");
        Activity a = Robolectric.buildActivity(CallScreenActivity.class).setup().get();
        ShadowLooper.idleMainLooper();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        StringBuilder sb = new StringBuilder();
        for (int pass = 0; pass < 4; pass++) {
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
            ShadowLooper.idleMainLooper();
            View ov = decor.findViewWithTag("tour:overlay");
            ScrollView sv = (ScrollView) findType(decor, ScrollView.class);
            View page = sv == null ? null : sv.getChildAt(0);
            View card = ov == null ? null : ((ViewGroup) ov).getChildAt(1);
            sb.append("pass ").append(pass)
              .append(" sv=").append(sv == null ? "null" : sv.getHeight() + " sy=" + sv.getScrollY())
              .append(" pageH=").append(page == null ? -1 : page.getHeight())
              .append(" padB=").append(page == null ? -1 : page.getPaddingBottom())
              .append(" card=").append(card == null ? "null" : (card.getTop() + " h=" + card.getHeight() + " mh=" + card.getMeasuredHeight()))
              .append('\n');
        }
        File out = new File("/tmp/tour/debug13.txt");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        fos.write(sb.toString().getBytes("UTF-8"));
        fos.close();
    }

    @Test public void diag() throws Exception {
        Application app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().putString("lang", "ar").putInt("theme", 3)
                .putInt("accent", 6).putInt("wall", 0).putBoolean(Tour.KEY_DONE, false).putInt(Tour.KEY_STEP, 6).apply();
        Loc.setMode(app, "ar");
        Activity a = Robolectric.buildActivity(PhoneSettingsActivity.class).setup().get();
        ShadowLooper.idleMainLooper();

        StringBuilder sb = new StringBuilder();
        View decor = a.getWindow().getDecorView();
        sb.append("step=").append(Tour.step(app)).append(" total=").append(Tour.total()).append('\n');
        sb.append("decor children=").append(((ViewGroup) decor).getChildCount()).append('\n');
        View ov0 = decor.findViewWithTag("tour:overlay");
        sb.append("overlay after setup+idle=").append(ov0 == null ? "null" : chain(ov0)).append('\n');

        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        sb.append("screen=").append(w).append('x').append(h).append('\n');
        WindowInsets ins = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(), android.graphics.Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48)))
                .build();
        decor.dispatchApplyWindowInsets(ins);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        ShadowLooper.idleMainLooper();

        for (String tag : new String[]{"tour:sec:Appearance", "tour:sec:Incoming calls & capsule",
                "tour:sec:Dialing", "tour:sec:Call", "tour:sec:App"}) {
            View v = byTag(decor, tag);
            sb.append(tag).append(" -> ").append(v == null ? "NOT FOUND"
                    : (v.getWidth() + "x" + v.getHeight() + " " + chain(v))).append('\n');
        }

        View t = Tour.target(a, Tour.STEPS.get(6));
        sb.append("Tour.target(step6)=").append(t == null ? "null" : chain(t)).append('\n');
        if (t != null) {
            ScrollView sv = (ScrollView) findType(decor, ScrollView.class);
            sb.append("sv=").append(sv == null ? "null" : (sv.getWidth() + "x" + sv.getHeight() + " sy=" + sv.getScrollY())).append('\n');
            if (sv != null && sv.getChildCount() > 0) {
                View child = sv.getChildAt(0);
                sb.append("sv child=").append(child.getWidth()).append('x').append(child.getHeight()).append('\n');
                Rect r = Tour.rectIn(t, sv);
                sb.append("rectIn(target,sv)=").append(r).append('\n');
            }
        }

        View ov = decor.findViewWithTag("tour:overlay");
        sb.append("overlay after layout=").append(ov == null ? "null" : chain(ov)).append('\n');
        if (ov instanceof Tour.Overlay) {
            View lit = ((Tour.Overlay) ov).litForTest();
            sb.append("lit=").append(lit == null ? "null" : chain(lit)).append('\n');
            if (lit != null) sb.append("rectIn(lit,overlay)=").append(Tour.rectIn(lit, ov)).append('\n');
            ViewGroup ovg = (ViewGroup) ov;
            if (ovg.getChildCount() > 1) {
                View card = ovg.getChildAt(1);
                sb.append("card=").append(card.getTop()).append(" h=").append(card.getHeight()).append('\n');
            }
            sb.append("overlay children=").append(((ViewGroup) ov).getChildCount()).append('\n');
        }

        // one more layout pass, like a real frame
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        ShadowLooper.idleMainLooper();
        View ov2 = decor.findViewWithTag("tour:overlay");
        if (ov2 instanceof Tour.Overlay) {
            View lit = ((Tour.Overlay) ov2).litForTest();
            sb.append("SECOND PASS lit=").append(lit == null ? "null" : chain(lit)).append('\n');
            if (lit != null) sb.append("SECOND PASS rectIn(lit,overlay)=").append(Tour.rectIn(lit, ov2)).append('\n');
        }
        ScrollView sv2 = (ScrollView) findType(decor, ScrollView.class);
        sb.append("SECOND PASS sv sy=").append(sv2 == null ? "null" : sv2.getScrollY()).append('\n');

        ScrollView sv3 = (ScrollView) findType(decor, ScrollView.class);
        if (sv3 != null) {
            sb.append("manual scroll before=").append(sv3.getScrollY()).append(" laidOut=").append(sv3.isLaidOut()).append('\n');
            sv3.scrollTo(0, 2239);
            sb.append("manual scroll after=").append(sv3.getScrollY()).append('\n');
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
            sb.append("manual scroll after layout=").append(sv3.getScrollY()).append('\n');
            ShadowLooper.idleMainLooper();
            sb.append("manual scroll after idle=").append(sv3.getScrollY()).append('\n');
        }

        File out = new File("/tmp/tour/debug.txt");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        fos.write(sb.toString().getBytes("UTF-8"));
        fos.close();
        System.out.println(sb);
    }

    private static View findType(View v, Class<?> type) {
        if (type.isInstance(v)) return v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View r = findType(g.getChildAt(i), type);
                if (r != null) return r;
            }
        }
        return null;
    }
}
