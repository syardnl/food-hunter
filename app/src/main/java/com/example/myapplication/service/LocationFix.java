package com.example.myapplication.service;

import android.location.Location;

import androidx.annotation.NonNull;

import java.util.concurrent.TimeUnit;

/** One measured position. */
public final class LocationFix {

    /** A fix older than this is not good enough for a check-in (docs/contracts.md section 1). */
    public static final long MAX_AGE_MILLIS = 60_000;

    public final double latitude;
    public final double longitude;
    public final float accuracyMetres;
    /** Epoch milliseconds. */
    public final long timeMillis;

    LocationFix(@NonNull Location location) {
        latitude = location.getLatitude();
        longitude = location.getLongitude();
        accuracyMetres = location.getAccuracy();
        timeMillis = location.getTime();
    }

    /** Uses the time since boot, because the user can change the phone's clock. */
    static boolean isFresh(long fixElapsedNanos, long nowElapsedNanos) {
        long ageMillis = TimeUnit.NANOSECONDS.toMillis(nowElapsedNanos - fixElapsedNanos);
        return ageMillis <= MAX_AGE_MILLIS;
    }
}
