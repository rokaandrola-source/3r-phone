package com.r3.phone;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.view.View;
import android.view.WindowInsets;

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

/**
 * The card screen and the edit screen as they really are in the app, at a real phone's size, in the
 * light look and the dark one: the card itself is a view inside the screen, not a picture.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "en-rUS-w411dp-h891dp-xhdpi")
public class CardScreenShots {

    private static final String ROWS = "[[\"whatsapp\",\"+20 100 696 2478\"],[\"facebook\",\"fb.com/aburakan\"],"
            + "[\"telegram\",\"@aburakan\"],[\"instagram\",\"@abu.rakan\"],[\"linkedin\",\"in/aburakan\"]]";

    @Test public void screens() throws Exception {
        for (int theme : new int[]{3, 1}) {
            seed(theme, false);
            shot(MyCardActivity.class, "card-screen-" + (theme == 3 ? "light" : "dark"), 0);
            seed(theme, true);
            shot(MyCardActivity.class, "card-screen-cover-" + (theme == 3 ? "light" : "dark"), 0);
            seed(theme, false);
            shot(CardEditActivity.class, "card-edit-" + (theme == 3 ? "light" : "dark"), 0);
            shot(CardEditActivity.class, "card-edit-rows-" + (theme == 3 ? "light" : "dark"), 1400);
        }
        // what the square actually carries, and how much of his card that is
        CardStore d = CardStore.load(RuntimeEnvironment.getApplication());
        String text = d.qrText();
        System.out.println("QR bytes=" + text.getBytes("UTF-8").length
                + " rows=" + d.rowsInCode() + "/" + d.filledRows() + " version-fits=" + (Qr.encode(text) != null));
        System.out.println("QR TEXT >>>" + text.replace("\n", "\\n") + "<<<");
    }

    private android.widget.ScrollView find(View v) {
        if (v instanceof android.widget.ScrollView) return (android.widget.ScrollView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.widget.ScrollView r = find(g.getChildAt(i));
                if (r != null) return r;
            }
        }
        return null;
    }

    private void seed(int theme, boolean withCover) throws Exception {
        File dir = new File(RuntimeEnvironment.getApplication().getFilesDir(), "card");
        if (!dir.exists()) dir.mkdirs();
        Bitmap face = BitmapFactory.decodeResource(RuntimeEnvironment.getApplication().getResources(), R.drawable.dev_photo);
        File photo = new File(dir, "photo.jpg");
        FileOutputStream o = new FileOutputStream(photo);
        face.compress(Bitmap.CompressFormat.JPEG, 90, o);
        o.close();
        File cover = new File(dir, "cover.jpg");
        FileOutputStream o2 = new FileOutputStream(cover);
        face.compress(Bitmap.CompressFormat.JPEG, 90, o2);
        o2.close();

        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0).edit()
                .putString("lang", "en").putInt("theme", theme).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true)
                .putInt("seenVc", BuildConfig.VERSION_CODE)
                .putString(CardStore.K_NAME, "Abu Rakan")
                .putString(CardStore.K_NUMBER, "01006962478")
                .putString(CardStore.K_PHOTO, photo.getAbsolutePath())
                .putString(CardStore.K_COVER, withCover ? cover.getAbsolutePath() : "")
                .putString(CardStore.K_ROWS, ROWS)
                .apply();
    }

    private void shot(Class<? extends android.app.Activity> which, String name, int scroll) throws Exception {
        ActivityController<? extends android.app.Activity> ctl = Robolectric.buildActivity(which).setup();
        android.app.Activity a = ctl.get();
        for (int k = 0; k < 3; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        WindowInsets ins = new WindowInsets.Builder()
                .setInsets(WindowInsets.Type.systemBars(),
                        android.graphics.Insets.of(0, com.r3.common.G.dp(a, 24), 0, com.r3.common.G.dp(a, 24)))
                .build();
        decor.dispatchApplyWindowInsets(ins);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        if (scroll > 0) {
            android.widget.ScrollView sv = find(decor);
            if (sv != null) sv.scrollTo(0, scroll);
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
        }
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        decor.draw(c);
        File out = new File("/tmp/study/" + name + ".png");
        out.getParentFile().mkdirs();
        FileOutputStream fos = new FileOutputStream(out);
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + out.getAbsolutePath());
        ctl.pause().stop().destroy();
    }
}
