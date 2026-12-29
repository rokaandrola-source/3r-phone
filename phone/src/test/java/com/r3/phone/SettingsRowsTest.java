package com.r3.phone;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertTrue;

/**
 * The settings list must keep every row it had. 1.0.3 lost «Check for updates» and nobody noticed
 * until Mohamed did, so the rows are counted here and the count is asserted.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class SettingsRowsTest {

    /** Every title the settings screen is expected to draw in the handout build. */
    private static final String[] EXPECTED = {
            "Open the app on", "Tapping a person", "Swipe a name to the right",
            "Merge repeated numbers (per day)", "Ask which SIM for every call", "Speed dial (hold keys 1-9)",
            "Choose my own background photo", "Background blur", "Accent colour",
            "Relations & effects",
            "Contact photo on incoming calls", "Contact photo on outgoing calls", "Blur the photo",
            "Vibrate when the call connects", "Turn screen off at your ear",
            "Incoming call style", "Floating answer buttons (hold to move them)",
            "Floating call bubble (tap to return)", "Display over other apps",
            "Default Phone app", "Send anonymous usage count", "Suggestion or complaint",
            "Support the Developer", "Top Supporters",
            "About & developer", "Check for updates",
    };

    @Test public void everyRowIsStillThere() throws Exception {
        RuntimeEnvironment.getApplication().getSharedPreferences("phone", 0)
                .edit().putString("lang", "en").putInt("theme", 3).putInt("accent", 6).putInt("wall", 0).apply();
        // The rows live in categories now: the top page plus every category page has to hold them all.
        String[] pages = {null, "look", "calls", "dialer", "block", "privacy", "sos", "tools", "help"};
        List<String> found = new ArrayList<>();
        for (String page : pages) {
            android.content.Intent i = new android.content.Intent(RuntimeEnvironment.getApplication(), PhoneSettingsActivity.class);
            if (page != null) i.putExtra("group", page);
            Activity a = Robolectric.buildActivity(PhoneSettingsActivity.class, i).setup().get();
            View decor = a.getWindow().getDecorView();
            int w = a.getResources().getDisplayMetrics().widthPixels;
            int h = a.getResources().getDisplayMetrics().heightPixels;
            decor.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            decor.layout(0, 0, w, h);
            List<View> all = new ArrayList<>();
            collect(decor, all);
            for (View v : all) if (v instanceof TextView) found.add(((TextView) v).getText().toString());
        }

        List<String> missing = new ArrayList<>();
        for (String want : EXPECTED) {
            boolean hit = false;
            for (String f : found) if (f.equals(want) || f.startsWith(want)) { hit = true; break; }
            if (!hit) missing.add(want);
        }
        for (String f : found) if (f.startsWith("v1.0")) System.out.println("SETTINGS version row: " + f);
        System.out.println("SETTINGS rows expected=" + EXPECTED.length + " missing=" + missing);
        assertTrue("settings lost these rows: " + missing, missing.isEmpty());
    }

    private static void collect(View v, List<View> out) {
        out.add(v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) collect(g.getChildAt(i), out);
        }
    }
}
