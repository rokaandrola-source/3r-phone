package com.r3.phone.admin;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** A picture sent with a message, opened on the whole screen: dark, pinch to zoom, a clear way out. */
public class PhotoViewerActivity extends Activity {

    private static final Map<String, Bitmap> CACHE = new HashMap<>();

    private ZoomableImageView image;
    private TextView status, counter;
    private String[] ids = new String[0];
    private String key = "";
    private int index = 0;

    static void show(Context c, String[] pics, int at, String key) {
        Intent i = new Intent(c, PhotoViewerActivity.class);
        i.putExtra("pics", pics);
        i.putExtra("index", at);
        i.putExtra("key", key);
        c.startActivity(i);
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ids = getIntent().getStringArrayExtra("pics");
        if (ids == null) ids = new String[0];
        key = getIntent().getStringExtra("key");
        if (key == null) key = "";
        index = Math.max(0, Math.min(ids.length - 1, getIntent().getIntExtra("index", 0)));
        setContentView(build());
        load();
    }

    private View build() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF0B0B0C);
        // a picture viewer reads the same in every language: fixed order, so "1 / 3" is not flipped
        root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);

        image = new ZoomableImageView(this);
        image.setBackgroundColor(0xFF0B0B0C);
        root.addView(image, new FrameLayout.LayoutParams(-1, -1));

        status = new TextView(this);
        status.setTextColor(0xFFEDEDED);
        status.setTextSize(15);
        status.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams sp = new FrameLayout.LayoutParams(-1, -2);
        sp.gravity = Gravity.CENTER;
        sp.leftMargin = A.dp(this, 70);
        sp.rightMargin = A.dp(this, 70);
        root.addView(status, sp);

        // the way out sits top-left, big enough to hit with a thumb
        TextView close = new TextView(this);
        close.setText("✕");
        close.setTextColor(0xFFFFFFFF);
        close.setTextSize(20);
        close.setGravity(Gravity.CENTER);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(0x66000000);
        circle.setStroke(A.dp(this, 1), 0x66FFFFFF);
        close.setBackground(circle);
        FrameLayout.LayoutParams cp = new FrameLayout.LayoutParams(A.dp(this, 48), A.dp(this, 48));
        cp.gravity = Gravity.TOP | Gravity.START;
        cp.leftMargin = A.dp(this, 14);
        cp.topMargin = A.dp(this, 14);
        close.setOnClickListener(v -> finish());
        root.addView(close, cp);

        counter = new TextView(this);
        counter.setTextColor(0xFFEDEDED);
        counter.setTextSize(13);
        counter.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams np = new FrameLayout.LayoutParams(-2, -2);
        np.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        np.topMargin = A.dp(this, 26);
        root.addView(counter, np);

        TextView hint = new TextView(this);
        hint.setText("اقرص بإصبعين للتكبير · دوس مرتين للتكبير والتصغير");
        hint.setTextColor(0x99FFFFFF);
        hint.setTextSize(12);
        hint.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams hp = new FrameLayout.LayoutParams(-1, -2);
        hp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        hp.bottomMargin = A.dp(this, 28);
        root.addView(hint, hp);

        if (ids.length > 1) {
            root.addView(arrow("‹", false), sideParams(Gravity.START));
            root.addView(arrow("›", true), sideParams(Gravity.END));
        }
        return root;
    }

    private FrameLayout.LayoutParams sideParams(int gravity) {
        FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(A.dp(this, 52), A.dp(this, 52));
        p.gravity = gravity | Gravity.CENTER_VERTICAL;
        p.leftMargin = A.dp(this, 8);
        p.rightMargin = A.dp(this, 8);
        return p;
    }

    private View arrow(String glyph, boolean forward) {
        TextView t = new TextView(this);
        t.setText(glyph);
        t.setTextColor(0xFFFFFFFF);
        t.setTextSize(26);
        t.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(0x59000000);
        t.setBackground(g);
        t.setOnClickListener(v -> {
            if (ids.length < 2) return;
            index = (index + (forward ? 1 : ids.length - 1)) % ids.length;
            load();
        });
        return t;
    }

    private void load() {
        counter.setText(ids.length > 1 ? (index + 1) + " / " + ids.length : "");
        image.setImageBitmap(null);
        if (ids.length == 0 || ids[index].isEmpty()) {
            status.setText("مفيش صورة في الرسالة دي");
            return;
        }
        Bitmap hit = CACHE.get(ids[index]);
        if (hit != null) {
            image.setImageBitmap(hit);
            status.setText("");
            return;
        }
        status.setText("بيحمّل الصورة…");
        final String id = ids[index];
        new Thread(() -> {
            Bitmap bmp = null;
            try {
                String r = Api.get("?fbpic=" + enc(id) + "&key=" + enc(key));
                JSONObject o = new JSONObject(r);
                String data = o.optString("data", "");
                if (!data.isEmpty()) {
                    byte[] by = Base64.decode(data, Base64.DEFAULT);
                    bmp = BitmapFactory.decodeByteArray(by, 0, by.length);
                }
            } catch (Exception ignored) {}
            final Bitmap got = bmp;
            runOnUiThread(() -> {
                if (got == null) {
                    status.setText("مش قادر أجيب الصورة دي. جرّب تفتحها تاني.");
                    return;
                }
                CACHE.put(id, got);
                if (!id.equals(ids[index])) return; // the person moved on while it was loading
                image.setImageBitmap(got);
                status.setText("");
            });
        }).start();
    }

    /** Test hook: draws a picture without a network call. */
    void showForTest(Bitmap b) {
        status.setText("");
        image.setImageBitmap(b);
    }

    /** Test hook: the error line, drawn the way a failed fetch draws it. */
    void showErrorForTest() {
        status.setText("مش قادر أجيب الصورة دي. جرّب تفتحها تاني.");
    }

    private static String enc(String v) {
        try { return java.net.URLEncoder.encode(v, "UTF-8"); } catch (Exception e) { return ""; }
    }
}
