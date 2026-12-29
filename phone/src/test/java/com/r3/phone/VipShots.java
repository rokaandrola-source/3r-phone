package com.r3.phone;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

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

/** The top of a contact page with the small VIP control in three places, light and dark, on and off. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class VipShots {

    private void boot(int theme) {
        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", "ar").putInt("theme", theme).putInt("accent", 0).putInt("wall", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
    }

    @Test public void theThreePlaces() throws Exception {
        String[] place = {"start", "end", "pill"};
        for (int theme = 0; theme <= 1; theme++) {
            for (int p = 0; p < 3; p++) {
                for (int on = 0; on <= 1; on++) {
                    boot(theme);
                    Vip.set(RuntimeEnvironment.getApplication(), "01002846010", on == 1);
                    ProfileActivity.vipPlace = p;
                    Intent i = new Intent(RuntimeEnvironment.getApplication(), ProfileActivity.class)
                            .putExtra("number", "01002846010").putExtra("name", "أم ركان").putExtra("id", -1L).putExtra("photo", "");
                    ActivityController<ProfileActivity> c = Robolectric.buildActivity(ProfileActivity.class, i).setup();
                    Activity a = c.get();
                    View decor = a.getWindow().getDecorView();
                    int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
                    for (int k = 0; k < 4; k++) {
                        Thread.sleep(200);
                        org.robolectric.shadows.ShadowLooper.idleMainLooper();
                        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                        decor.layout(0, 0, w, h);
                    }
                    Bitmap full = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                    decor.draw(new Canvas(full));
                    Bitmap crop = Bitmap.createBitmap(full, 0, 0, w, Math.min(h, (int) (h * 0.46)));
                    String name = "vip-" + (theme == 0 ? "glass" : "dark") + "-" + place[p] + (on == 1 ? "-on" : "-off");
                    save(crop, name);
                    c.close();
                }
            }
        }
    }

    private void save(Bitmap b, String name) throws Exception {
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        b.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name);
    }
}
