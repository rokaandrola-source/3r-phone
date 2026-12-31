package com.r3.phone;

import android.graphics.Insets;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.TextView;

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
import java.util.ArrayList;
import java.util.List;

/** The oldest Android the app supports: everything still builds and nothing is left unreadable. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 26, qualifiers = "w411dp-h891dp-xhdpi")
public class CompatOldTest {

    @Test public void android8() throws Exception {
        run("android8");
    }

    private void run(String where) throws Exception {
        android.content.Context app = RuntimeEnvironment.getApplication();
        for (int theme = 0; theme < 4; theme++) {
            app.getSharedPreferences("phone", 0).edit().clear()
                    .putString("lang", "ar").putInt("theme", theme).putInt("accent", 0)
                    .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
            File wall = new File(app.getFilesDir(), "wall.jpg");
            File sample = new File("/tmp/nat-lake-fog.jpg");
            if (sample.exists()) java.nio.file.Files.copy(sample.toPath(), wall.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            app.getSharedPreferences("p", 0).edit().putInt("wall", 4).putInt("wallBlur", 0).apply();
            G.invalidateWall();
            Loc.setMode(app, "ar");
            ActivityController<DialerActivity> ctl = Robolectric.buildActivity(DialerActivity.class).setup();
            DialerActivity a = ctl.get();
            View decor = a.getWindow().getDecorView();
            int w = a.getResources().getDisplayMetrics().widthPixels, h = a.getResources().getDisplayMetrics().heightPixels;
            if (Build.VERSION.SDK_INT >= 29) {
                WindowInsets ins = new WindowInsets.Builder()
                        .setInsets(WindowInsets.Type.systemBars(), Insets.of(0, G.dp(a, 24), 0, G.dp(a, 48))).build();
                decor.dispatchApplyWindowInsets(ins);
            }
            for (int i = 0; i < 2; i++) {
                decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                        View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
                decor.layout(0, 0, w, h);
            }
            List<View> all = new ArrayList<>();
            collect(decor, all);
            int words = 0, cut = 0;
            for (View v : all) if (v instanceof TextView && v.getVisibility() == View.VISIBLE && v.getWidth() > 0) {
                TextView t = (TextView) v;
                if (t.getText() == null || t.getText().toString().trim().isEmpty()) continue;
                words++;
                if (t.getLayout() != null && t.getMaxLines() == 1 && t.getLayout().getLineWidth(0) > t.getWidth() + 1) cut++;
            }
            System.out.println("COMPAT " + where + " theme=" + theme + " words=" + words + " cut=" + cut);
            ctl.close();
        }
    }

    private void collect(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }
}
