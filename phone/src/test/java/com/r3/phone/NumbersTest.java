package com.r3.phone;

import com.r3.common.Numbers;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** A number is written the way the person dials it, and it never turns round in an Arabic page. */
public class NumbersTest {

    @Test public void anEgyptianNumberLosesTheCountryCode() {
        assertEquals("01006962478", Numbers.display("+201006962478"));
        assertEquals("01006962478", Numbers.display("00201006962478"));
        assertEquals("01006962478", Numbers.display("201006962478"));
        assertEquals("01006962478", Numbers.display("+20 100 696 2478"));
        assertEquals("01006962478", Numbers.display("01006962478"));
        assertEquals("01005554444", Numbers.display("0100 555 4444"));
    }

    @Test public void aForeignNumberKeepsItsPlusAndCode() {
        assertEquals("+966501234567", Numbers.display("+966501234567"));
        assertEquals("+966501234567", Numbers.display("+966 50 123 4567"));
        assertEquals("+447911123456", Numbers.display("+44 7911 123456"));
    }

    @Test public void whatIsNotANumberIsLeftAsItCame() {
        assertEquals("", Numbers.display(""));
        assertEquals("Unknown", Numbers.display("Unknown"));
        assertEquals("12", Numbers.display("12"));
    }

    @Test public void whatIsCopiedIsDigitsOnly() {
        assertEquals("01006962478", Numbers.copy("+20 100 696 2478"));
        assertEquals("01006962478", Numbers.copy("0100 696 2478"));
        assertEquals("01006962478", Numbers.copy("0100-696-2478"));
        assertEquals("01006962478", Numbers.copy("(0100) 696.2478"));
        assertEquals("+966501234567", Numbers.copy("+966 50 123 4567"));
        assertEquals("+966501234567", Numbers.copy("+201006962478".replace("+20", "+966").replace("1006962478", "501234567")));
    }

    @Test public void aShownNumberIsOneLeftToRightRun() {
        String shown = Numbers.show("+201006962478");
        assertEquals('\u2066', shown.charAt(0));
        assertEquals('\u2069', shown.charAt(shown.length() - 1));
        assertEquals("01006962478", shown.substring(1, shown.length() - 1));
        // a foreign one keeps its plus in front, inside the same run
        String foreign = Numbers.show("+966501234567");
        assertEquals("+966501234567", foreign.substring(1, foreign.length() - 1));
        // asking twice does not stack the marks
        assertEquals(shown, Numbers.show(shown));
    }
}
