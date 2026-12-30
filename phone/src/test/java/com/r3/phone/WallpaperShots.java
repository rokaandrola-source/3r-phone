package com.r3.phone;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.telecom.Call;
import android.view.View;
import android.view.WindowInsets;

import com.r3.common.G;
import com.r3.common.Loc;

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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Each wallpaper candidate behind the call screen, so it can be judged in the app and not on its own. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class WallpaperShots {

    private static final String[] THEMES = {"glass", "dark", "black", "calm"};
    private static final String[] LANGS = {"en", "ar", "arz"};

    private static final String[] WALLS = {"lake-fog", "coast", "forest", "dunes", "sunset", "snow", "beach", "canyon"};

    @Test public void theCallScreenOnEachWallpaper() throws Exception {
        for (String w : WALLS) shot("nat-call-" + w, 1, "en", "/tmp/nat-" + w + ".jpg");
    }

    private void shot(String name, int theme, String lang, String wallFile) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        app.getSharedPreferences("phone", 0).edit().clear()
                .putString("lang", lang).putInt("theme", theme).putInt("accent", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        Loc.setMode(app, lang);
        File wall = new File(app.getFilesDir(), "wall.jpg");
        File sample = new File(wallFile);
        if (sample.exists()) {
            java.nio.file.Files.copy(sample.toPath(), wall.toPath(),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        app.getSharedPreferences("p", 0).edit().putInt("wall", 3).putInt("wallBlur", 0).apply();
        G.invalidateWall();

        Call call = mock(Call.class);
        Call.Details det = mock(Call.Details.class);
        when(call.getState()).thenReturn(Call.STATE_ACTIVE);
        when(call.getDetails()).thenReturn(det);
        when(det.getHandle()).thenReturn(Uri.fromParts("tel", "01002846010", null));
        when(det.getConnectTimeMillis()).thenReturn(System.currentTimeMillis() - 65000L);
        when(det.getCallDirection()).thenReturn(Call.Details.DIRECTION_OUTGOING);
        GlassInCallService.current = call;
        GlassInCallService.calls.clear();
        GlassInCallService.calls.add(call);

        ActivityController<InCallActivity> ctl = Robolectric.buildActivity(InCallActivity.class).setup();
        Activity a = ctl.get();
        for (int k = 0; k < 8; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
        View decor = a.getWindow().getDecorView();
        int w = a.getResources().getDisplayMetrics().widthPixels;
        int h = a.getResources().getDisplayMetrics().heightPixels;
        if (Build.VERSION.SDK_INT >= 29) {
            WindowInsets ins = new WindowInsets.Builder()
                    .setInsets(WindowInsets.Type.systemBars(), Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48)))
                    .build();
            decor.dispatchApplyWindowInsets(ins);
        }
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
        decor.layout(0, 0, w, h);
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(bmp);
        android.graphics.drawable.Drawable bg = decor.getBackground();
        if (bg != null) { bg.setBounds(0, 0, w, h); bg.draw(cv); }
        decor.draw(cv);
        File dir = new File("/tmp/study");
        dir.mkdirs();
        FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
        fos.close();
        System.out.println("SHOT " + name);
        ctl.close();
    }
}
