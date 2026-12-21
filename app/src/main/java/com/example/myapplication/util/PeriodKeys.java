package com.example.myapplication.util;

import androidx.annotation.NonNull;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Turns a UTC instant (epoch milliseconds) into Malaysian calendar keys. Uses Calendar because
 * java.time needs API 26 and the app supports API 24.
 */
public final class PeriodKeys {

    public static final String ALL_TIME = "all";

    private static final String MALAYSIA_ZONE = "Asia/Kuala_Lumpur";

    private PeriodKeys() {
    }

    /** Malaysian date as yyyy-MM-dd. */
    @NonNull
    public static String localDate(long epochMillis) {
        Calendar calendar = malaysiaCalendar(epochMillis);
        return String.format(Locale.ROOT, "%04d-%02d-%02d", calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.DAY_OF_MONTH));
    }

    /** ISO week as week_YYYY-Www, where YYYY is the ISO week-year and weeks start on Monday. */
    @NonNull
    public static String weekKey(long epochMillis) {
        Calendar calendar = malaysiaCalendar(epochMillis);
        return String.format(Locale.ROOT, "week_%04d-W%02d", calendar.getWeekYear(),
                calendar.get(Calendar.WEEK_OF_YEAR));
    }

    /** Month as month_YYYY-MM. */
    @NonNull
    public static String monthKey(long epochMillis) {
        Calendar calendar = malaysiaCalendar(epochMillis);
        return String.format(Locale.ROOT, "month_%04d-%02d", calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1);
    }

    /** The start of the next Malaysian day, in epoch milliseconds. */
    public static long nextMidnight(long epochMillis) {
        Calendar calendar = malaysiaCalendar(epochMillis);
        calendar.add(Calendar.DAY_OF_MONTH, 1);
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    private static Calendar malaysiaCalendar(long epochMillis) {
        // Not Calendar.getInstance(): that can return a non-Gregorian calendar for some locales.
        Calendar calendar =
                new GregorianCalendar(TimeZone.getTimeZone(MALAYSIA_ZONE), Locale.ROOT);
        // ISO 8601 weeks
        calendar.setFirstDayOfWeek(Calendar.MONDAY);
        calendar.setMinimalDaysInFirstWeek(4);
        calendar.setTimeInMillis(epochMillis);
        return calendar;
    }
}
