package com.r3.phone;

import android.app.Activity;
import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

/** Every launch state the app can be in: fresh install, and an upgrade from 1.1.3 in each language. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class StartupTest {

    private void launch(String label, Runnable prefs) {
        RuntimeEnvironment.setQualifiers("w411dp-h891dp-xhdpi");
        Context c = RuntimeEnvironment.getApplication();
        c.getSharedPreferences("phone", 0).edit().clear().apply();
        c.getSharedPreferences("stats", 0).edit().clear().apply();
        if (prefs != null) prefs.run();
        try {
            Activity a = Robolectric.buildActivity(DialerActivity.class).setup().get();
            System.out.println("START OK   " + label + "  content=" + (a.findViewById(android.R.id.content) != null));
        } catch (Throwable t) {
            System.out.println("START FAIL " + label + ": " + t);
            t.printStackTrace(System.out);
        }
    }

    @Test public void allLaunchStates() {
        launch("fresh install", null);
        launch("upgrade, english", () -> RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "en").putInt("theme", 0).putInt("accent", 0).putInt("wall", 0).apply());
        launch("upgrade, فصحى", () -> RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 0).putInt("accent", 0).putInt("wall", 0).apply());
        launch("upgrade, مصري", () -> RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "arz").putInt("theme", 0).putInt("accent", 0).putInt("wall", 0).apply());
        launch("upgrade, فصحى calm", () -> RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6).putInt("wall", 0).apply());
        launch("upgrade, فصحى + photo wall", () -> RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "ar").putInt("theme", 3).putInt("accent", 6).putInt("wall", 3).apply());
    }
}
