package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

/** Check-in streak rules. Dates are Malaysian yyyy-MM-dd strings from {@link PeriodKeys}. */
public final class StreakCalculator {

    private StreakCalculator() {
    }

    /**
     * Returns the streak after a qualifying check-in.
     *
     * @param lastActiveDate null if the user has never checked in
     * @throws IllegalArgumentException if a date is not a real yyyy-MM-dd date
     */
    public static int nextStreak(@Nullable String lastActiveDate, int currentStreak,
            @NonNull String checkInDate) {
        if (lastActiveDate == null) {
            return 1;
        }
        long days = daysBetween(lastActiveDate, checkInDate);
        if (days > 1) {
            return 1;
        }
        // Zero days is a second check-in today. Less than zero is a late-arriving older one.
        return days == 1 ? currentStreak + 1 : currentStreak;
    }

    /**
     * Returns the streak to show today: 0 once a whole day has passed without a check-in.
     *
     * @throws IllegalArgumentException if a date is not a real yyyy-MM-dd date
     */
    public static int displayStreak(@Nullable String lastActiveDate, int currentStreak,
            @NonNull String today) {
        if (lastActiveDate == null || daysBetween(lastActiveDate, today) > 1) {
            return 0;
        }
        return currentStreak;
    }

    private static long daysBetween(String from, String to) {
        return TimeUnit.MILLISECONDS.toDays(utcMidnight(to) - utcMidnight(from));
    }

    private static long utcMidnight(String date) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        format.setLenient(false);
        try {
            Date parsed = format.parse(date);
            // Comparing the text again rejects forms such as 2026-1-5 or trailing characters.
            if (parsed != null && format.format(parsed).equals(date)) {
                return parsed.getTime();
            }
        } catch (ParseException e) {
            throw new IllegalArgumentException("Not a yyyy-MM-dd date: " + date, e);
        }
        throw new IllegalArgumentException("Not a yyyy-MM-dd date: " + date);
    }
}
