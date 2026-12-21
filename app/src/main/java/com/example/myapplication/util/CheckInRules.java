package com.example.myapplication.util;

import androidx.annotation.NonNull;

/** Limits of a GPS check-in. See docs/contracts.md section 1. */
public final class CheckInRules {

    public static final double MAX_DISTANCE_METRES = 100;
    public static final float MAX_ACCURACY_METRES = 50;
    /** {@link com.example.myapplication.service.LocationFix} uses the same limit. */
    public static final long MAX_FIX_AGE_MILLIS = 60_000;

    public enum Answer {
        OK,
        TOO_OLD,
        TOO_INACCURATE,
        TOO_FAR
    }

    private CheckInRules() {
    }

    /** An inaccurate or old position says nothing about the distance, so that is checked first. */
    @NonNull
    public static Answer check(double distanceMetres, float accuracyMetres, long ageMillis) {
        if (ageMillis > MAX_FIX_AGE_MILLIS) {
            return Answer.TOO_OLD;
        }
        if (!(accuracyMetres > 0 && accuracyMetres <= MAX_ACCURACY_METRES)) {
            return Answer.TOO_INACCURATE;
        }
        return distanceMetres <= MAX_DISTANCE_METRES ? Answer.OK : Answer.TOO_FAR;
    }
}
