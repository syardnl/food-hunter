package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class StreakCalculatorTest {

    @Test
    public void firstCheckInStartsAtOne() {
        assertEquals(1, StreakCalculator.nextStreak(null, 0, "2026-12-21"));
    }

    @Test
    public void secondCheckInOnTheSameDayKeepsTheStreak() {
        assertEquals(4, StreakCalculator.nextStreak("2026-12-21", 4, "2026-12-21"));
    }

    @Test
    public void nextDayAddsOne() {
        assertEquals(5, StreakCalculator.nextStreak("2026-12-21", 4, "2026-12-22"));
        assertEquals(5, StreakCalculator.nextStreak("2026-12-31", 4, "2027-01-01"));
        assertEquals(5, StreakCalculator.nextStreak("2028-02-28", 4, "2028-02-29"));
    }

    @Test
    public void gapResetsToOne() {
        assertEquals(1, StreakCalculator.nextStreak("2026-12-21", 4, "2026-12-23"));
        assertEquals(1, StreakCalculator.nextStreak("2026-12-21", 4, "2026-12-24"));
    }

    @Test
    public void olderCheckInKeepsTheStreak() {
        assertEquals(4, StreakCalculator.nextStreak("2026-12-21", 4, "2026-12-20"));
    }

    @Test
    public void displayKeepsStreakUntilADayIsMissed() {
        assertEquals(4, StreakCalculator.displayStreak("2026-12-21", 4, "2026-12-21"));
        assertEquals(4, StreakCalculator.displayStreak("2026-12-20", 4, "2026-12-21"));
        assertEquals(0, StreakCalculator.displayStreak("2026-12-19", 4, "2026-12-21"));
        assertEquals(0, StreakCalculator.displayStreak("2026-12-18", 4, "2026-12-21"));
        assertEquals(0, StreakCalculator.displayStreak(null, 0, "2026-12-21"));
    }

    @Test
    public void malformedDatesAreRejected() {
        for (String date : new String[] {"", "2026-1-5", "2026-02-30", "2026-12-21x", "21/12/2026"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> StreakCalculator.nextStreak(date, 1, "2026-12-21"));
        }
    }
}
