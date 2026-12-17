package com.r3.phone;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowAlertDialog;

import static org.junit.Assert.*;

/** «رن تاني» must not switch on before the person has read what it does. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class RingConsentTest {

    private Context ctx;

    @Before public void setUp() {
        ctx = RuntimeEnvironment.getApplication();
        // English explicitly: another class in the same JVM may have left Arabic behind.
        ctx.getSharedPreferences("phone", 0).edit().clear().putString("lang", "en").apply();
        CallRules.setRingAgain(ctx, "01002846010", false);
    }

    @Test public void nothingTurnsOnBeforeThePersonAgrees() {
        Intent i = new Intent(ctx, ProfileActivity.class)
                .putExtra("number", "01002846010").putExtra("name", "أبو ركان").putExtra("id", -1L).putExtra("photo", "");
        ProfileActivity a = Robolectric.buildActivity(ProfileActivity.class, i).setup().get();

        android.view.View row = byText(a.getWindow().getDecorView(), com.r3.common.Loc.t("Ring again if they call twice"));
        assertNotNull("the per-contact switch is missing", row);
        row.performClick();

        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull("turning the switch on asked nothing", d);
        assertFalse("the feature turned on without consent", CallRules.ringAgain(ctx, "01002846010"));

        android.widget.Button pos = d.getButton(AlertDialog.BUTTON_POSITIVE);
        assertNotNull("the agree button is missing", pos);
        pos.performClick();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertTrue("the agree handler never ran", Consent.ringGiven(ctx));
        assertTrue("agreeing did not turn it on", CallRules.ringAgain(ctx, "01002846010"));
    }

    @Test public void cancellingLeavesItOff() {
        Intent i = new Intent(ctx, ProfileActivity.class)
                .putExtra("number", "01002846010").putExtra("name", "أبو ركان").putExtra("id", -1L).putExtra("photo", "");
        ProfileActivity a = Robolectric.buildActivity(ProfileActivity.class, i).setup().get();
        android.view.View row = byText(a.getWindow().getDecorView(), com.r3.common.Loc.t("Ring again if they call twice"));
        row.performClick();
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertNotNull(d);
        d.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
        org.robolectric.shadows.ShadowLooper.idleMainLooper();
        assertFalse("cancel turned it on anyway", CallRules.ringAgain(ctx, "01002846010"));
        assertFalse(Consent.ringGiven(ctx));
    }

    @Test public void theSwitchCarriesTheWarningLine() {
        Intent i = new Intent(ctx, ProfileActivity.class)
                .putExtra("number", "01002846010").putExtra("name", "أبو ركان").putExtra("id", -1L).putExtra("photo", "");
        ProfileActivity a = Robolectric.buildActivity(ProfileActivity.class, i).setup().get();
        assertTrue("the plain warning line is missing under the switch",
                contains(a.getWindow().getDecorView(), "45"));
    }

    private static boolean contains(android.view.View v, String s) {
        if (v instanceof TextView && ((TextView) v).getText().toString().contains(s)) return true;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) if (contains(g.getChildAt(i), s)) return true;
        }
        return false;
    }

    private static android.view.View byText(android.view.View v, String text) {
        if (v instanceof TextView && text.equals(((TextView) v).getText().toString())) {
            android.view.View p = v;
            while (p.getParent() instanceof android.view.View && !p.isClickable()) p = (android.view.View) p.getParent();
            return p;
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                android.view.View r = byText(g.getChildAt(i), text);
                if (r != null) return r;
            }
        }
        return null;
    }
}
