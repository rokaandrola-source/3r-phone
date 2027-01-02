package com.r3.phone;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.telecom.DisconnectCause;

import org.junit.Test;

/** A call the person ended himself is never a reason to dial again. */
public class AutoRedialTest {

    @Test public void thePersonsOwnHangUpEndsTheLoop() {
        assertFalse(AutoRedial.retryAfter(DisconnectCause.LOCAL));
        assertFalse(AutoRedial.retryAfter(DisconnectCause.CANCELED));
    }

    @Test public void theOtherSideBusyOrFailingIsAReasonToTryAgain() {
        assertTrue(AutoRedial.retryAfter(DisconnectCause.BUSY));
        assertTrue(AutoRedial.retryAfter(DisconnectCause.ERROR));
        assertTrue(AutoRedial.retryAfter(DisconnectCause.OTHER));
        assertTrue(AutoRedial.retryAfter(-1));       // unknown: try again rather than give up
    }
}
