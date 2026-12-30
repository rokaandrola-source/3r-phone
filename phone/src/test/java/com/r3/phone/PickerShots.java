package com.r3.phone;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.Dialog;
import android.app.TimePickerDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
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
import java.util.Calendar;

/**
 * The scheduled call's picker: the clock on its own, as it was, and the day then the time, as it is
 * now, in the app's own colours.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class PickerShots {

    @Test public void theScheduledCallPicker() throws Exception {
        shot("picker-before-time-glass-en", 0, "en", "time-old");
        shot("picker-after-day-glass-en", 0, "en", "day");
        shot("picker-after-time-glass-en", 0, "en", "time");
        shot("picker-after-day-dark-en", 1, "en", "day");
        shot("picker-after-time-dark-en", 1, "en", "time");
        shot("picker-after-day-glass-ar", 0, "ar", "day");
        shot("picker-after-time-glass-ar", 0, "ar", "time");
    }

    private void shot(String name, int theme, String lang, String kind) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", lang).putInt("theme", theme).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        Loc.setMode(app, lang);
        Activity a = Robolectric.buildActivity(Activity.class).setup().get();
        boolean light = theme == 0 || theme == 3;
        android.content.Context themed = light
                ? new android.view.ContextThemeWrapper(a, R.style.R3PickerLight)
                : new android.view.ContextThemeWrapper(a, R.style.R3Picker);

        Calendar now = Calendar.getInstance();
        Calendar chosen = (Calendar) now.clone();
        chosen.add(Calendar.DAY_OF_MONTH, 1);
        Dialog d;
        String title;
        if ("day".equals(kind)) {
            d = new DatePickerDialog(themed, null, chosen.get(Calendar.YEAR), chosen.get(Calendar.MONTH),
                    chosen.get(Calendar.DAY_OF_MONTH));
            ((DatePickerDialog) d).setTitle(Loc.t("Which day?"));
            title = Loc.t("Which day?");
        } else {
            boolean old = "time-old".equals(kind);
            d = new TimePickerDialog(old ? a : themed, null, 9, 13, false);
            title = old ? "" : Scheduled.describeDay(chosen.getTimeInMillis());
            if (!old) ((TimePickerDialog) d).setTitle(title);
        }
        d.show();
        View decor = d.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        Bitmap out;
        try {
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.AT_MOST),
                    View.MeasureSpec.makeMeasureSpec(1600, View.MeasureSpec.AT_MOST));
            decor.layout(0, 0, decor.getMeasuredWidth(), decor.getMeasuredHeight());
            int dw = Math.max(1, decor.getMeasuredWidth()), dh = Math.max(1, decor.getMeasuredHeight());
            out = Bitmap.createBitmap(dw, dh, Bitmap.Config.ARGB_8888);
            Canvas cv = new Canvas(out);
            Drawable bg = decor.getBackground();
            if (bg != null) { bg.setBounds(0, 0, dw, dh); bg.draw(cv); }
            decor.draw(cv);
        } catch (Throwable t) {
            System.out.println("SHOT " + name + " FAILED " + t);
            d.dismiss();
            return;
        }
        d.dismiss();
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        out.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name + " " + out.getWidth() + "x" + out.getHeight());
    }
}
