package com.example.myapplication.util;

/** Decides from accelerometer values whether the phone is being shaken. */
public final class ShakePattern {

    /** In m/s², without gravity. Tune it on real phones (step 18.3). */
    static final double THRESHOLD = 11;
    static final long WINDOW_MILLIS = 500;
    public static final long DEBOUNCE_MILLIS = 1500;
    /** One bump swings back at once. Only peaks further apart count as separate movements. */
    private static final long PEAK_GAP_MILLIS = 80;
    /** How slowly the gravity estimate follows the measured values. */
    private static final double GRAVITY_MILLIS = 200;

    private final double[] gravity = new double[3];
    private boolean started;
    private boolean above;
    private long lastSample;
    private long lastPeak = Long.MIN_VALUE / 2;
    private long lastShake = Long.MIN_VALUE / 2;

    /** Returns true once per shake. */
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
        if (!above || wasAbove || millis - lastPeak < PEAK_GAP_MILLIS) {
            return false;
        }
        boolean second = millis - lastPeak <= WINDOW_MILLIS;
        lastPeak = millis;
        if (!second || millis - lastShake < DEBOUNCE_MILLIS) {
            return false;
        }
        lastShake = millis;
        return true;
    }
}
