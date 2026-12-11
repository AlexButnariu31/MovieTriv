package com.example.myapplication.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Recunoașterea scuturării din valorile accelerometrului (taskul 45). */
public class ShakeFilterTest {

    private static final float REST = 9.81f;
    private static final float JERK = 30f;

    private final ShakeFilter filter = new ShakeFilter();

    private boolean rest(long timeMs) {
        return filter.onSample(0, REST, 0, timeMs);
    }

    private boolean jerk(long timeMs) {
        return filter.onSample(JERK, REST, 0, timeMs);
    }

    @Test
    public void twoJerksCloseTogetherAreAShake() {
        assertFalse(jerk(1000));
        assertFalse(rest(1100));
        assertTrue(jerk(1200));
    }

    @Test
    public void directionDoesNotMatter() {
        assertFalse(filter.onSample(0, 0, -JERK, 1000));
        assertFalse(rest(1100));
        assertTrue(filter.onSample(0, -JERK, 0, 1200));
    }

    @Test
    public void aSingleJerkIsNotAShake() {
        assertFalse(jerk(1000));
        // aceeași smucitură, citită de mai multe ori
        assertFalse(jerk(1020));
        assertFalse(jerk(1200));
        assertFalse(rest(1300));
    }

    @Test
    public void vibrationsOfTheSameJerkDoNotCount() {
        assertFalse(jerk(1000));
        assertFalse(rest(1020));
        assertFalse(jerk(1040));
        assertFalse(rest(1060));
    }

    @Test
    public void jerksTooFarApartAreNotAShake() {
        assertFalse(jerk(1000));
        assertFalse(rest(1100));
        assertFalse(jerk(1000 + ShakeFilter.MAX_GAP_MS + 1));
    }

    @Test
    public void gentleMovementIsIgnored() {
        for (long t = 0; t < 2000; t += 100) {
            assertFalse(filter.onSample(t % 200 == 0 ? 12 : -12, REST, 0, t));
        }
    }

    @Test
    public void eachShakeIsReportedOnce() {
        jerk(1000);
        rest(1100);
        assertTrue(jerk(1200));
        rest(1300);
        assertFalse(jerk(1400));
        rest(1500);
        assertTrue(jerk(1600));
    }

    @Test
    public void resetForgetsTheFirstJerk() {
        jerk(1000);
        rest(1100);
        filter.reset();
        assertFalse(jerk(1200));
    }
}
