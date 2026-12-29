package com.r3.phone;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.telecom.Call;
import android.telecom.DisconnectCause;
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
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** The screen right after a call ends, Arabic, both themes. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 33, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CallEndShots {

    private void boot(int theme) {
        android.content.SharedPreferences sp = RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0);
        sp.edit().clear().putString("lang", "ar").putInt("theme", theme).putInt("accent", 0).putInt("wall", 0)
                .putBoolean(Tour.KEY_DONE, true).putInt("seenVc", BuildConfig.VERSION_CODE).apply();
        com.r3.common.Loc.setMode(RuntimeEnvironment.getApplication(), "ar");
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(
                android.Manifest.permission.READ_CONTACTS, android.Manifest.permission.READ_CALL_LOG,
                android.Manifest.permission.CALL_PHONE);
        com.r3.common.G.resetNames();
    }

    @Test public void theEndScreen() throws Exception {
        for (int theme = 0; theme <= 1; theme++) {
            boot(theme);
            Call call = mock(Call.class);
            Call.Details det = mock(Call.Details.class);
            when(call.getState()).thenReturn(Call.STATE_ACTIVE);
            when(call.getDetails()).thenReturn(det);
            when(det.getHandle()).thenReturn(Uri.fromParts("tel", "01002846010", null));
            when(det.getConnectTimeMillis()).thenReturn(System.currentTimeMillis() - 95000L);
            when(det.getCallDirection()).thenReturn(Call.Details.DIRECTION_OUTGOING);
            // the platform's own text for a normal hang-up, exactly what a real phone reports
            when(det.getDisconnectCause()).thenReturn(new DisconnectCause(DisconnectCause.LOCAL, "Local"));
            GlassInCallService.current = call;
            GlassInCallService.calls.clear();
            GlassInCallService.calls.add(call);
            ActivityController<InCallActivity> c = Robolectric.buildActivity(InCallActivity.class).setup();
            for (int k = 0; k < 6; k++) { Thread.sleep(120); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
            // During a real call that line is on screen (it shows the number or the state), which is
            // why the platform text replaces it when the call ends: reproduce that here.
            Field sf = InCallActivity.class.getDeclaredField("subT");
            sf.setAccessible(true);
            android.widget.TextView sub = (android.widget.TextView) sf.get(c.get());
            sub.setText("01002846010");
            sub.setVisibility(View.VISIBLE);
            Method m = InCallActivity.class.getDeclaredMethod("onDisconnected");
            m.setAccessible(true);
            m.invoke(c.get());
            for (int k = 0; k < 6; k++) { Thread.sleep(150); org.robolectric.shadows.ShadowLooper.idleMainLooper(); }
            View decor = c.get().getWindow().getDecorView();
            int w = c.get().getResources().getDisplayMetrics().widthPixels, h = c.get().getResources().getDisplayMetrics().heightPixels;
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
            Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            decor.draw(new Canvas(bmp));
            File dir = new File("/tmp/study");
            dir.mkdirs();
            String name = "end-" + (theme == 0 ? "glass" : "dark") + "-ar";
            FileOutputStream fos = new FileOutputStream(new File(dir, name + ".png"));
            bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
            fos.close();
            System.out.println("SHOT " + name);
            c.close();
        }
    }
}
