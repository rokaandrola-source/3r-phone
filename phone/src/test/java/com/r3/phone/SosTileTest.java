package com.r3.phone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;

/** The tile says 3R SOS and carries a mark of its own, so no system default stands in for it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xhdpi")
public class SosTileTest {

    @Test public void theTileIsNamedAndHasItsOwnSiren() {
        Context c = RuntimeEnvironment.getApplication();
        assertEquals("3R SOS", c.getString(R.string.sos_tile));
        int id = c.getResources().getIdentifier("ic_sos", "drawable", c.getPackageName());
        assertTrue("the tile has no siren of its own", id != 0);
    }
}
