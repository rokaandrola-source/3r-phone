package com.r3.phone;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * The rule that decides which side the floating buttons sit on: a lean has to be real and it has to
 * hold, and the phone has to come back near flat before the buttons may move again.
 */
public class TiltTest {

    @Test public void aSteadyHandNeverMovesThem() {
        CallOverlay.Tilt t = new CallOverlay.Tilt(1);
        long now = 0;
        for (int i = 0; i < 50; i++) {
            now += 20;
            assertEquals("a small lean must not move the buttons", 0, t.feed(i % 2 == 0 ? 0.6f : -0.6f, now));
        }
        assertEquals(1, t.side());
    }

    @Test public void aHeldLeanMovesThemOnce() {
        CallOverlay.Tilt t = new CallOverlay.Tilt(1);
        assertEquals("the first reading only starts the clock", 0, t.feed(-1.6f, 0));
        assertEquals("too soon to move", 0, t.feed(-1.6f, 200));
        assertEquals("held long enough: they go left", 2, t.feed(-1.6f, 400));
        assertEquals("and stay there", 0, t.feed(-1.6f, 600));
        assertEquals(2, t.side());
    }

    @Test public void comingBackNeedsThePhoneToBeCalmFirst() {
        CallOverlay.Tilt t = new CallOverlay.Tilt(2);
        assertEquals("a lean to the right is held, so they move right", 1, first(t, 1.6f));
        assertEquals("leaning the other way at once does nothing", 0, t.feed(-1.6f, 2000));
        assertEquals("still nothing while the phone has not been calm", 0, t.feed(-1.6f, 2400));
        assertEquals("calm again", 0, t.feed(0.2f, 2600));
        assertEquals("the lean starts a new clock", 0, t.feed(-1.6f, 2700));
        assertEquals("held: they move left", 2, t.feed(-1.6f, 3100));
    }

    @Test public void aSpikeDoesNotMoveThem() {
        CallOverlay.Tilt t = new CallOverlay.Tilt(1);
        assertEquals(0, t.feed(-1.8f, 0));
        assertEquals(0, t.feed(-0.3f, 100));      // the hand wobbled back: the clock resets
        assertEquals(0, t.feed(-1.8f, 200));
        assertEquals(0, t.feed(-1.8f, 300));      // only 100 ms of the new lean
        assertEquals("still on the right", 1, t.side());
    }

    private static int first(CallOverlay.Tilt t, float x) {
        assertEquals("the first reading only starts the clock", 0, t.feed(x, 0));
        assertEquals(0, t.feed(x, 200));
        return t.feed(x, 400);
    }
}
