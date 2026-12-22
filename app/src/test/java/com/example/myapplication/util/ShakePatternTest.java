package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** The phone lies flat: gravity is on the z axis. One value every 20 ms, like the real sensor. */
public class ShakePatternTest {

    private static final int STEP = 20;
    /** In m/s²: a strong shake of the hand. */
    private static final double HARD = 30;

    private final ShakePattern pattern = new ShakePattern();
    private long time = 1_000_000;

    private int feed(double x) {
        time += STEP;
        return pattern.add((float) x, 0, 9.81f, time) ? 1 : 0;
    }

    private int rest(int millis) {
        int shakes = 0;
        for (int i = 0; i < millis / STEP; i++) {
            shakes += feed(0);
        }
        return shakes;
    }

    /** Moves from side to side three to four times a second. */
    private int shake(int millis, double strength) {
        int shakes = 0;
        for (int i = 0; i < millis / STEP; i++) {
            shakes += feed(strength * Math.sin(2 * Math.PI * 3.5 * i * STEP / 1000));
        }
        return shakes;
    }

    @Test
    public void lyingStillIsNoShake() {
        assertEquals(0, rest(5000));
    }

    @Test
    public void singleBumpIsNoShake() {
        rest(1000);
        assertEquals(0, feed(25) + feed(30) + feed(-20) + feed(5) + rest(2000));
    }

    @Test
    public void turningThePhoneSlowlyIsNoShake() {
        rest(1000);
        int shakes = 0;
        for (int i = 0; i <= 50; i++) {
            double angle = Math.PI / 2 * i / 50;
            time += STEP;
            shakes += pattern.add((float) (9.81 * Math.sin(angle)), 0,
                    (float) (9.81 * Math.cos(angle)), time) ? 1 : 0;
        }
        assertEquals(0, shakes);
    }

    @Test
    public void walkingIsNoShake() {
        rest(1000);
        assertEquals(0, shake(3000, 6));
    }

    @Test
    public void gentleShakeIsNoShake() {
        rest(1000);
        assertEquals(0, shake(3000, 14));
    }

    @Test
    public void hardShakeCountsOnce() {
        rest(1000);
        assertEquals(1, shake(1000, HARD));
    }

    /** Two strong swings are a flick of the wrist, not a shake. */
    @Test
    public void twoStrongSwingsAreNoShake() {
        rest(1000);
        assertEquals(0, shake(290, HARD) + rest(2000));
    }

    @Test
    public void secondShakeWithinTheDebounceIsIgnored() {
        rest(1000);
        assertEquals(1, shake(600, HARD));
        rest(200);
        assertEquals(0, shake(500, HARD));
        rest(1500);
        assertEquals(1, shake(600, HARD));
    }

    @Test
    public void twoBumpsFarApartAreNoShake() {
        rest(1000);
        assertEquals(0, feed(30) + rest(700) + feed(30) + rest(700));
    }
}
