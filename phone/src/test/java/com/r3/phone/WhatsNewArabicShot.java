package com.r3.phone;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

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

/** The update dialog in Arabic: every word of it has to be Arabic, and it has to read. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34)
public class WhatsNewArabicShot {

    @Test public void theDialogInArabic() throws Exception {
        RuntimeEnvironment.setQualifiers("ar-rEG-w411dp-h891dp-xhdpi");
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().clear().putString("lang", "ar").putInt("theme", 3).putInt("accent", 0).putInt("wall", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
        Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();

        Method notes = WhatsNew.class.getDeclaredMethod("notesFor", int.class);
        notes.setAccessible(true);
        String[] lines = (String[]) notes.invoke(null, 44);
        System.out.println("NOTES " + lines[0]);
        System.out.println("NOTES " + lines[1]);

        AlertDialog d = new AlertDialog.Builder(a)
                .setTitle(com.r3.common.Loc.t("What's new") + "  ·  1.0.44")
                .setMessage(lines[0] + "\n\n" + lines[1])
                .setPositiveButton(com.r3.common.Loc.t("OK"), null)
                .create();
        d.show();
        for (int k = 0; k < 6; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        View decor = d.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        decor.measure(View.MeasureSpec.makeMeasureSpec(w - 40, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        decor.layout(0, 0, decor.getMeasuredWidth(), decor.getMeasuredHeight());
        Bitmap bmp = Bitmap.createBitmap(Math.max(1, decor.getMeasuredWidth()), Math.max(1, decor.getMeasuredHeight()),
                Bitmap.Config.ARGB_8888);
        decor.draw(new Canvas(bmp));
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, "whatsnew-ar.png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT whatsnew-ar " + bmp.getWidth() + "x" + bmp.getHeight());
    }
}
