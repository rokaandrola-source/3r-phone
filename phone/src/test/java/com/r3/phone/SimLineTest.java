package com.r3.phone;

import android.content.Context;
import android.telephony.SubscriptionInfo;
import android.telephony.SubscriptionManager;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowSubscriptionManager;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Which line a call went through. Phones write three different things into the call log for it, and
 * one of them (the SIM's own id) is hidden from an app on newer Android, so every route is checked
 * here: a row that cannot name its line is the defect this covers.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class SimLineTest {

    private android.app.Application c;
    private String sim;

    @Before public void setUp() {
        c = RuntimeEnvironment.getApplication();
        Shadows.shadowOf((android.app.Application) c).grantPermissions(android.Manifest.permission.READ_PHONE_STATE);
        sim = com.r3.common.Loc.t("SIM ");
        SimLines.clear();
    }

    private void sims(int[] slots, int[] ids) {
        List<SubscriptionInfo> list = new ArrayList<>();
        for (int i = 0; i < slots.length; i++) {
            list.add(ShadowSubscriptionManager.SubscriptionInfoBuilder.newBuilder()
                    .setId(ids[i])
                    .setIccId("898800112233445566" + slots[i])
                    .setSimSlotIndex(slots[i])
                    .setDisplayName(slots[i] == 0 ? "Vodafone" : "Etisalat")
                    .setCarrierName(slots[i] == 0 ? "Vodafone" : "Etisalat")
                    .buildSubscriptionInfo());
        }
        ShadowSubscriptionManager sm = Shadows.shadowOf(
                (SubscriptionManager) c.getSystemService(Context.TELEPHONY_SUBSCRIPTION_SERVICE));
        sm.setActiveSubscriptionInfoList(list);
    }

    @Test public void theSubscriptionIdIsTheLine() {
        sims(new int[]{0, 1}, new int[]{1, 2});
        assertEquals(1, SimLines.slot(c, "1"));
        assertEquals(2, SimLines.slot(c, "2"));
        assertEquals(sim + "2", SimLines.line(c, "2"));
    }

    @Test public void theSimOwnIdIsTheLine() {
        sims(new int[]{0, 1}, new int[]{5, 7});
        assertEquals(2, SimLines.slot(c, "8988001122334455661"));
        // Some phones wrap the id in their own account string.
        assertEquals(2, SimLines.slot(c, "com.android.phone/8988001122334455661"));
    }

    @Test public void theSlotIndexSomePhonesWriteIsTheLine() {
        // No account id on this phone looks like a small number, so what is written can only be
        // the slot itself: 0 is the first line, 1 the second.
        sims(new int[]{0, 1}, new int[]{5, 7});
        assertEquals(1, SimLines.slot(c, "0"));
        assertEquals(2, SimLines.slot(c, "1"));
    }

    @Test public void oneLineIsStillALine() {
        sims(new int[]{0}, new int[]{5});
        assertEquals(1, SimLines.slot(c, null));
        assertEquals(1, SimLines.slot(c, ""));
        assertEquals(sim + "1", SimLines.line(c, ""));
        assertTrue("the operator rides along when it is short", SimLines.label(c, "").contains("Vodafone"));
    }

    @Test public void twoLinesWithAnUnknownAccountNameNothingRatherThanTheWrongLine() {
        sims(new int[]{0, 1}, new int[]{5, 7});
        assertEquals(0, SimLines.slot(c, "something-else"));
        assertEquals("", SimLines.line(c, "something-else"));
    }
}
