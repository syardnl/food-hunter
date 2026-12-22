package com.example.myapplication.util;

import java.util.Arrays;

/**
 * Decides from accelerometer values whether the phone is being shaken hard.
 *
 * <p>A hard shake is several strong swings close together. A gentle shake, walking, a bump or
 * turning the phone does not count.
 */
public final class ShakePattern {

    /** In m/s², without gravity. A gentle shake stays below it. */
    static final double THRESHOLD = 20;
    /** Strong swings needed for one shake. */
    static final int PEAKS_NEEDED = 3;
    /** All of those swings must fall within this time. */
    static final long WINDOW_MILLIS = 900;
    public static final long DEBOUNCE_MILLIS = 1500;
    /** One bump swings back at once. Only peaks further apart count as separate movements. */
    private static final long PEAK_GAP_MILLIS = 80;
    /** How slowly the gravity estimate follows the measured values. */
    private static final double GRAVITY_MILLIS = 200;
    private static final long LONG_AGO = Long.MIN_VALUE / 2;

    private final double[] gravity = new double[3];
    /** The times of the most recent strong swings, oldest first. */
    private final long[] peaks = new long[PEAKS_NEEDED];
    private boolean started;
    private boolean above;
    private long lastSample;
    private long lastShake = LONG_AGO;

    public ShakePattern() {
        Arrays.fill(peaks, LONG_AGO);
    }

    /** Returns true once per hard shake. */
    public boolean add(float x, float y, float z, long millis) {
        float[] values = {x, y, z};
        double weight = started
                ? GRAVITY_MILLIS / (GRAVITY_MILLIS + Math.max(0, millis - lastSample)) : 0;
        started = true;
        lastSample = millis;
        double squares = 0;
        for (int i = 0; i < 3; i++) {
            gravity[i] = weight * gravity[i] + (1 - weight) * values[i];
            squares += Math.pow(values[i] - gravity[i], 2);
        }
        boolean wasAbove = above;
        above = Math.sqrt(squares) > THRESHOLD;
        if (!above || wasAbove || millis - peaks[PEAKS_NEEDED - 1] < PEAK_GAP_MILLIS) {
            return false;
        }
        System.arraycopy(peaks, 1, peaks, 0, PEAKS_NEEDED - 1);
        peaks[PEAKS_NEEDED - 1] = millis;
        boolean enough = millis - peaks[0] <= WINDOW_MILLIS;
        if (!enough || millis - lastShake < DEBOUNCE_MILLIS) {
            return false;
        }
        lastShake = millis;
        return true;
    }
}
