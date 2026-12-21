package com.example.myapplication.ui;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;

import com.example.myapplication.R;

/** Says how long something still takes, such as "5 h 12 min". */
public final class TimeLeft {

    private static final long MINUTE_MILLIS = 60_000;

    private TimeLeft() {
    }

    @NonNull
    public static String until(@NonNull Context context, long epochMillis) {
        int minutes = minutes(epochMillis - System.currentTimeMillis());
        return minutes < 60 ? context.getString(R.string.time_minutes, minutes)
                : context.getString(R.string.time_hours_minutes, minutes / 60, minutes % 60);
    }

    /** Rounded up, so that it is never too early when the time is over. */
    @VisibleForTesting
    static int minutes(long millis) {
        return (int) Math.max(1, (millis + MINUTE_MILLIS - 1) / MINUTE_MILLIS);
    }
}
