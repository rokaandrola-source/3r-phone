package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.widget.EditText;
import android.widget.FrameLayout;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** Does the framework paint a text selection at all in this harness, and what makes it paint? */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class SelectionPaintProbe {

    @Test public void probe() {
        probe("plain", false, false);
        probe("focus", true, false);
        probe("focus-selectable", true, true);
    }

    private void probe(String name, boolean focus, boolean selectable) {
        android.content.Context c = RuntimeEnvironment.getApplication();
        FrameLayout root = new FrameLayout(c);
        root.setBackgroundColor(0xFFFFFFFF);
        EditText e = new EditText(c);
        e.setText("0123456789");
        e.setHighlightColor(0xFFFF0000);
        e.setTextColor(0xFF000000);
        e.setTextSize(34);
        e.setBackground(null);
        if (selectable) e.setTextIsSelectable(true);
        root.addView(e, new FrameLayout.LayoutParams(800, 120));
        if (focus) e.requestFocus();
        e.setSelection(0, 10);
        int w = 800, h = 120;
        root.measure(android.view.View.MeasureSpec.makeMeasureSpec(w, android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(h, android.view.View.MeasureSpec.EXACTLY));
        root.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        root.draw(new Canvas(bmp));
        StringBuilder sb = new StringBuilder();
        int y = h / 2;
        for (int x = 20; x < w - 20; x += 80) sb.append(String.format("#%06X ", bmp.getPixel(x, y) & 0xFFFFFF));
        System.out.println("PROBE " + name + " focus=" + e.hasFocus() + " sel=" + e.getSelectionStart() + ".." + e.getSelectionEnd()
                + " band " + sb);
    }
}
