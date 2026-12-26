package com.r3.phone;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.GradientDrawable;
import android.telecom.Call;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.r3.common.G;
import com.r3.common.Loc;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

/** A design still only: the small incoming-call window, drawn over the app's own home screen. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class IncomingWindowDesign {

    private static int dp(Context c, float v) { return G.dp(c, v); }

    @Test public void theWindow() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 1).putInt("accent", 6).putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .grantPermissions(android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_CALL_LOG);
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);

        // ---- the window ----
        LinearLayout card = new LinearLayout(a);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(dp(a, 10), dp(a, 10), dp(a, 10), dp(a, 10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFFFAFAF8);
        bg.setCornerRadius(dp(a, 22));
        bg.setStroke(dp(a, 1), 0x14000000);
        card.setBackground(bg);
        card.setElevation(dp(a, 10));

        TextView av = G.tv(a, "M", 17, 0xFFFFFFFF);
        av.setTypeface(Loc.bold());
        av.setGravity(Gravity.CENTER);
        av.setBackground(G.round(a, 22, T.accent(a)));
        card.addView(av, new LinearLayout.LayoutParams(dp(a, 44), dp(a, 44)));

        LinearLayout texts = new LinearLayout(a);
        texts.setOrientation(LinearLayout.VERTICAL);
        texts.setPadding(dp(a, 10), 0, dp(a, 10), 0);
        TextView name = G.tv(a, "Mohamed Gamil", 15, 0xFF16181C);
        name.setText("Mohamed Gamil");          // the saved name, not a translation of it
        name.setTypeface(Loc.bold());
        name.setMaxWidth(dp(a, 160));
        texts.addView(name);
        TextView sub = G.tv(a, Loc.t("Incoming call") + "\u2026", 12, 0x99000000);
        texts.addView(sub);
        card.addView(texts, new LinearLayout.LayoutParams(0, -2, 1f));

        View ans = T.badge(a, R.drawable.ic_call, 46, 23, G.circle(G.callGreen(a)), 0xFFFFFFFF);
        card.addView(ans);
        View dec = T.badge(a, R.drawable.ic_call_end, 46, 23, G.circle(0xFFFF3B30), 0xFFFFFFFF);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(-2, -2);
        dl.leftMargin = dp(a, 10);
        card.addView(dec, dl);

        int cw = w - dp(a, 24);
        int fixed = dp(a, 20 + 44 + 150 + 46 + 10 + 46);   // padding + picture + words + two buttons
        int mw = Math.min(cw, fixed);
        card.measure(View.MeasureSpec.makeMeasureSpec(mw, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        card.layout(0, 0, mw, card.getMeasuredHeight());

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        decor.draw(cv);
        cv.save();
        cv.translate(w - dp(a, 12) - mw, dp(a, 44));   // pinned to the right edge, like a heads-up
        card.draw(cv);
        cv.restore();

        File out = new File("/tmp/study/18-incoming-window.png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT window " + mw + "x" + card.getMeasuredHeight());
    }

    /** Only the floating column, over a phone home screen: a call is ringing and nothing else shows. */
    @Test public void theColumnOnTheHomeScreen() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 1).putBoolean(Tour.KEY_DONE, true).apply();
        Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;

        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);

        // ---- a phone home screen: wallpaper, clock, a grid of icons, a dock ----
        android.graphics.Paint p = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        p.setColor(0xFF23303A);
        cv.drawRect(0, 0, w, h, p);
        p.setColor(0x14FFFFFF);
        cv.drawCircle(w * 0.15f, h * 0.18f, w * 0.55f, p);
        cv.drawCircle(w * 0.95f, h * 0.72f, w * 0.5f, p);
        p.setColor(0x0FFFFFFF);
        cv.drawCircle(w * 0.5f, h * 0.55f, w * 0.7f, p);

        LinearLayout home = new LinearLayout(a);
        home.setOrientation(LinearLayout.VERTICAL);
        home.setGravity(Gravity.CENTER_HORIZONTAL);
        home.setPadding(dp(a, 18), dp(a, 54), dp(a, 18), dp(a, 18));

        TextView clock = G.tv(a, "9:41", 54, 0xFFFFFFFF);
        clock.setTypeface(Loc.bold());
        clock.setGravity(Gravity.CENTER);
        home.addView(clock);
        TextView date = G.tv(a, "الجمعة ٢٦ ديسمبر", 13, 0xCCFFFFFF);
        date.setGravity(Gravity.CENTER);
        home.addView(date);

        int[] icons = {R.drawable.ic_dialpad, R.drawable.ic_history, R.drawable.ic_people, R.drawable.ic_camera,
                R.drawable.ic_image, R.drawable.ic_calendar, R.drawable.ic_clock, R.drawable.ic_copy,
                R.drawable.ic_facebook, R.drawable.ic_heart, R.drawable.ic_info, R.drawable.ic_gear};
        String[] labels = {"الهاتف", "السجل", "الاتصال", "الكاميرا", "الصور", "التقويم",
                "الساعة", "الملاحظات", "فيسبوك", "الصحة", "المعلومات", "الإعدادات"};
        LinearLayout grid = new LinearLayout(a);
        grid.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams gl = new LinearLayout.LayoutParams(-1, -2);
        gl.topMargin = dp(a, 34);
        home.addView(grid, gl);
        for (int row = 0; row < 4; row++) {
            LinearLayout line = new LinearLayout(a);
            line.setOrientation(LinearLayout.HORIZONTAL);
            line.setGravity(Gravity.TOP);
            for (int col = 0; col < 3; col++) {
                int k = row * 3 + col;
                LinearLayout cell = new LinearLayout(a);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);
                View ic = T.icon(a, icons[k], 26, 0xFFFFFFFF);
                View tile = new LinearLayout(a);
                ((LinearLayout) tile).setGravity(Gravity.CENTER);
                tile.setBackground(G.round(a, 17, 0x22FFFFFF));
                ((LinearLayout) tile).addView(ic);
                cell.addView(tile, new LinearLayout.LayoutParams(dp(a, 54), dp(a, 54)));
                TextView lb = G.tv(a, labels[k], 10, 0xCCFFFFFF);
                lb.setGravity(Gravity.CENTER);
                lb.setPadding(0, dp(a, 6), 0, 0);
                cell.addView(lb);
                LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(0, -2, 1f);
                cl.bottomMargin = dp(a, 20);
                line.addView(cell, cl);
            }
            grid.addView(line);
        }
        home.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.AT_MOST));
        home.layout(0, 0, w, home.getMeasuredHeight());
        home.draw(cv);

        // ---- the real floating column the app draws, on the right ----
        Call call = org.mockito.Mockito.mock(Call.class);
        Call.Details d = org.mockito.Mockito.mock(Call.Details.class);
        org.mockito.Mockito.when(call.getState()).thenReturn(Call.STATE_RINGING);
        org.mockito.Mockito.when(call.getDetails()).thenReturn(d);
        org.mockito.Mockito.when(d.getHandle()).thenReturn(android.net.Uri.fromParts("tel", "01015599581", null));
        org.mockito.Mockito.when(d.getCallDirection()).thenReturn(Call.Details.DIRECTION_INCOMING);
        GlassInCallService.current = call;
        a.getSharedPreferences("phone", 0).edit().putInt("thumb", 1).apply();
        CallOverlay.showThumb(a, call);
        java.lang.reflect.Field f = CallOverlay.class.getDeclaredField("thumb");
        f.setAccessible(true);
        View col = (View) f.get(null);
        col.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        col.layout(0, 0, col.getMeasuredWidth(), col.getMeasuredHeight());
        cv.save();
        cv.translate(w - col.getMeasuredWidth() - dp(a, 6), Math.round(h * 0.52f));
        col.draw(cv);
        cv.restore();

        File out = new File("/tmp/study/19-column-home.png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT column " + col.getMeasuredWidth() + "x" + col.getMeasuredHeight());
    }
}
