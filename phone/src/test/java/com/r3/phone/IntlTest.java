package com.r3.phone;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

/** The number WhatsApp is given: the full international form, whatever shape the log stored it in. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, qualifiers = "ar-rEG-w411dp-h891dp-xhdpi")
public class IntlTest {

    private static final String EG = "201002846010";

    @Test public void everyShapeOfAnEgyptianNumberEndsUpTheSame() {
        String[][] table = {
                {"01002846010", EG},
                {"0100 284 6010", EG},
                {"0100-284 6010", EG},
                {"+201002846010", EG},
                {"+20 100 284 6010", EG},
                {"00201002846010", EG},
                {"0020 100 284 6010", EG},
                {"201002846010", EG},
                {"1002846010", EG},
                {"\u0660\u0661\u0660\u0660\u0662\u0668\u0664\u0666\u0660\u0661\u0660", EG},
                {"0223456789", "20223456789"},
                {"23456789", "2023456789"},
                {"+44 7700 900123", "447700900123"},
                {"", ""},
        };
        for (String[] row : table) {
            String got = DialerActivity.intl(row[0]);
            System.out.println("INTL [" + row[0] + "] -> [" + got + "]");
            assertEquals("for " + row[0], row[1], got);
        }
    }

    @Test public void theDevelopersNumberStaysIntact() {
        assertEquals(AppInfo.DEV_PHONE_INTL, DialerActivity.intl("+" + AppInfo.DEV_PHONE_INTL));
    }
}
