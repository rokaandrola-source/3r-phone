package com.r3.phone;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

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
import java.lang.reflect.Method;

/** The calm theme's swipe actions, drawn at rest and mid-swipe, so their contrast can be seen. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class CalmContrast {

    private void calm() {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6).putInt("wall", 0).apply();
    }

    private static void shoot(View v, String name) throws Exception {
        int w = 900, h = 220;
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, w, h);
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(0xFFFAFAF8);
        v.draw(c);
        File out = new File("/tmp/contrast/" + name + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath());
    }

    private View row(Context c) {
        FrameLayout card = new FrameLayout(c);
        card.setBackground(G.round(c, 22, 0xFFFFFFFF));
        LinearLayout inner = new LinearLayout(c);
        inner.setGravity(android.view.Gravity.CENTER_VERTICAL);
        inner.setPadding(G.dp(c, 16), G.dp(c, 18), G.dp(c, 16), G.dp(c, 18));
        TextView t = G.tv(c, "Om Rakan", 17, 0xFFFFFFFF);
        inner.addView(t);
        card.addView(inner);
        SwipeRow sw = new SwipeRow(c, card);
        sw.setActions(R.drawable.ic_call, G.callGreen(c), R.drawable.ic_sms, G.calm(c) ? 0xFF6B8CAE : T.accent(c));
        return sw;
    }

    @Test public void swipeActions() throws Exception {
        calm();
        Context c = RuntimeEnvironment.getApplication();
        View atRest = row(c);
        shoot(atRest, "swipe-rest");

        View pulled = row(c);
        Method m = SwipeRow.class.getDeclaredMethod("reveal", float.class);
        m.setAccessible(true);
        m.invoke(pulled, 110f);
        shoot(pulled, "swipe-right");

        View pulled2 = row(c);
        m.invoke(pulled2, -110f);
        shoot(pulled2, "swipe-left");
    }
}
