package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.IsoFields;
import java.util.Locale;
import java.util.TimeZone;

public class PeriodKeysTest {

    @Test
    public void weekChangesAtMondayMidnightInMalaysia() {
        // 20 December 2026 is a Sunday.
        long sundayNight = millis("2026-12-20T15:59:00Z");
        long mondayMidnight = millis("2026-12-20T16:00:00Z");

        assertEquals("2026-12-20", PeriodKeys.localDate(sundayNight));
        assertEquals("week_2026-W51", PeriodKeys.weekKey(sundayNight));
        assertEquals("2026-12-21", PeriodKeys.localDate(mondayMidnight));
        assertEquals("week_2026-W52", PeriodKeys.weekKey(mondayMidnight));
    }

    @Test
    public void monthChangesAtMidnightInMalaysia() {
        assertEquals("month_2026-12", PeriodKeys.monthKey(millis("2026-12-31T15:59:59Z")));
        assertEquals("month_2027-01", PeriodKeys.monthKey(millis("2026-12-31T16:00:00Z")));
    }

    @Test
    public void weekYearCanDifferFromCalendarYear() {
        // Friday 1 January 2027 belongs to the last ISO week of 2026.
        assertEquals("week_2026-W53", PeriodKeys.weekKey(millis("2027-01-01T04:00:00Z")));
        assertEquals("week_2027-W01", PeriodKeys.weekKey(millis("2027-01-04T04:00:00Z")));
        // Tuesday 31 December 2024 belongs to the first ISO week of 2025.
        assertEquals("week_2025-W01", PeriodKeys.weekKey(millis("2024-12-31T04:00:00Z")));
    }

    @Test
    public void allTimeKey() {
        assertEquals("all", PeriodKeys.ALL_TIME);
    }

    @Test
    public void matchesJavaTimeForTenYears() {
        ZoneId malaysia = ZoneId.of("Asia/Kuala_Lumpur");
        ZonedDateTime day = ZonedDateTime.of(2024, 1, 1, 0, 0, 0, 0, malaysia);
        while (day.getYear() < 2034) {
            long millis = day.toInstant().toEpochMilli();
            assertEquals(day.toLocalDate().toString(), PeriodKeys.localDate(millis));
            assertEquals(String.format(Locale.ROOT, "week_%04d-W%02d",
                    day.get(IsoFields.WEEK_BASED_YEAR),
                    day.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)), PeriodKeys.weekKey(millis));
            day = day.plusDays(1);
        }
    }

    @Test
    public void ignoresPhoneLocaleAndTimeZone() {
        Locale locale = Locale.getDefault();
        TimeZone zone = TimeZone.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG-u-nu-arab"));
            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
            long millis = millis("2026-12-20T16:00:00Z");
            assertEquals("2026-12-21", PeriodKeys.localDate(millis));
            assertEquals("week_2026-W52", PeriodKeys.weekKey(millis));
            assertEquals("month_2026-12", PeriodKeys.monthKey(millis));
        } finally {
            Locale.setDefault(locale);
            TimeZone.setDefault(zone);
        }
    }

    private static long millis(String instant) {
        return Instant.parse(instant).toEpochMilli();
    }

    @Test
    public void nextMidnightIsMalaysian() {
        long midnight = 1_798_732_800_000L; // 2026-12-31T16:00:00Z
        assertEquals(midnight, PeriodKeys.nextMidnight(midnight - 1));
        assertEquals(midnight, PeriodKeys.nextMidnight(midnight - 86_400_000L));
    }
}
