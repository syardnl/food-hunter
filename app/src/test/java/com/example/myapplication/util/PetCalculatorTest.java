package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.model.PetMood;

import org.junit.Test;

import java.util.concurrent.TimeUnit;

public class PetCalculatorTest {

    private static final long START = 1_797_811_200_000L;

    @Test
    public void noElapsedTimeReturnsBaseline() {
        assertStats(PetCalculator.calculate(70, 80, 90, START, START, START), 70, 80, 90);
    }

    @Test
    public void onlyWholeHoursCount() {
        assertStats(after(3, 59), 85, 91, 94);
        assertStats(after(4, 0), 80, 88, 92);
    }

    @Test
    public void statsAreClampedAtZero() {
        assertStats(after(25, 0), 0, 25, 50);
        assertStats(after(24 * 365 * 100, 0), 0, 0, 0);
    }

    @Test
    public void statsAreClampedAtOneHundred() {
        assertStats(PetCalculator.calculate(150, 101, 100, START, START, START), 100, 100, 100);
    }

    @Test
    public void moodBoundaries() {
        assertEquals(PetMood.HAPPY, after(0, 0).getMood());
        assertEquals(PetMood.HAPPY, after(7, 59).getMood());
        assertEquals(PetMood.HUNGRY, after(8, 0).getMood());
        assertEquals(PetMood.HUNGRY, after(23, 59).getMood());
        assertEquals(PetMood.WEAK, after(24, 0).getMood());
    }

    @Test
    public void moodUsesFeedingTimeNotStatsTime() {
        long now = START + TimeUnit.HOURS.toMillis(10);
        PetCalculator.Result result = PetCalculator.calculate(50, 50, 50, now, START, now);
        assertStats(result, 50, 50, 50);
        assertEquals(PetMood.HUNGRY, result.getMood());
    }

    @Test
    public void clockBehindStoredTimeDoesNotRaiseStats() {
        long now = START - TimeUnit.HOURS.toMillis(5);
        PetCalculator.Result result = PetCalculator.calculate(50, 50, 50, START, START, now);
        assertStats(result, 50, 50, 50);
        assertEquals(PetMood.HAPPY, result.getMood());
    }

    private static PetCalculator.Result after(long hours, long minutes) {
        long now = START + TimeUnit.HOURS.toMillis(hours) + TimeUnit.MINUTES.toMillis(minutes);
        return PetCalculator.calculate(100, 100, 100, START, START, now);
    }

    private static void assertStats(PetCalculator.Result result, int fullness, int energy,
            int happiness) {
        assertEquals(fullness, result.getFullness());
        assertEquals(energy, result.getEnergy());
        assertEquals(happiness, result.getHappiness());
    }
}
