package com.r3.phone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.View;
import android.view.ViewGroup;
import android.widget.ScrollView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowLooper;

import java.lang.reflect.Method;

/** Choosing something in the settings must not throw the page back to the top. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class SettingsScrollTest {

    private static void lay(View v) {
        int w = View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY);
        int h = View.MeasureSpec.makeMeasureSpec(2340, View.MeasureSpec.EXACTLY);
        v.measure(w, h);
        v.layout(0, 0, 1080, 2340);
    }

    private static ScrollView find(View v) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                ScrollView s = find(g.getChildAt(i));
                if (s != null) return s;
            }
        }
        return null;
    }

    @Test public void aChoiceThatRebuildsThePageKeepsTheScroll() throws Exception {
        ActivityController<PhoneSettingsActivity> c = Robolectric.buildActivity(PhoneSettingsActivity.class).setup();
        PhoneSettingsActivity a = c.get();
        View decor = a.getWindow().getDecorView();
        lay(decor);
        ScrollView sv = find(decor);
        assertNotNull(sv);
        sv.scrollTo(0, 500);
        assertEquals("the page should scroll down at all", 500, sv.getScrollY());

        Method build = PhoneSettingsActivity.class.getDeclaredMethod("build");
        build.setAccessible(true);
        build.invoke(a);
        lay(decor);
        ShadowLooper.idleMainLooper();

        assertEquals("the page jumped back to the top after a choice", 500, sv.getScrollY());
    }

    @Test public void aChoiceThatRecreatesThePageKeepsTheScroll() {
        ActivityController<PhoneSettingsActivity> c = Robolectric.buildActivity(PhoneSettingsActivity.class).setup();
        View decor = c.get().getWindow().getDecorView();
        lay(decor);
        ScrollView sv = find(decor);
        assertNotNull(sv);
        sv.scrollTo(0, 700);
        assertEquals(700, sv.getScrollY());

        c.recreate();
        View decor2 = c.get().getWindow().getDecorView();
        lay(decor2);
        ShadowLooper.idleMainLooper();
        ScrollView sv2 = find(decor2);
        assertNotNull(sv2);
        assertTrue("the page jumped back to the top after the appearance change",
                sv2.getScrollY() >= 600);
    }
}
