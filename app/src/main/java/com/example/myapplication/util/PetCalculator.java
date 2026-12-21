package com.example.myapplication.util;

import androidx.annotation.NonNull;

import com.example.myapplication.model.PetMood;

import java.util.concurrent.TimeUnit;

/** Works out Si Nasi's current stats from the stored baseline. Times are epoch milliseconds. */
public final class PetCalculator {

    public static final int MAX_STAT = 100;
    public static final int FULLNESS_DECAY_PER_HOUR = 5;
    public static final int ENERGY_DECAY_PER_HOUR = 3;
    public static final int HAPPINESS_DECAY_PER_HOUR = 2;
    public static final long HUNGRY_AFTER_MILLIS = TimeUnit.HOURS.toMillis(8);
    public static final long WEAK_AFTER_MILLIS = TimeUnit.HOURS.toMillis(24);

    private PetCalculator() {
    }

    /** Si Nasi's stats and mood at one moment. */
    public static final class Result {

        private final int fullness;
        private final int energy;
        private final int happiness;
        private final PetMood mood;

        private Result(int fullness, int energy, int happiness, PetMood mood) {
            this.fullness = fullness;
            this.energy = energy;
            this.happiness = happiness;
            this.mood = mood;
        }

        public int getFullness() {
            return fullness;
        }

        public int getEnergy() {
            return energy;
        }

        public int getHappiness() {
            return happiness;
        }

        @NonNull
        public PetMood getMood() {
            return mood;
        }
    }

    /**
     * Only whole elapsed hours count. If a stored time is in the future because the phone clock is
     * behind, nothing has decayed yet.
     *
     * @param lastFedAt for a pet that was never fed, pass the time it was created
     */
    @NonNull
    public static Result calculate(int storedFullness, int storedEnergy, int storedHappiness,
            long statsUpdatedAt, long lastFedAt, long now) {
        long hours = Math.max(0, TimeUnit.MILLISECONDS.toHours(now - statsUpdatedAt));
        return new Result(
                decay(storedFullness, FULLNESS_DECAY_PER_HOUR, hours),
                decay(storedEnergy, ENERGY_DECAY_PER_HOUR, hours),
                decay(storedHappiness, HAPPINESS_DECAY_PER_HOUR, hours),
                moodFor(now - lastFedAt));
    }

    private static int decay(int stored, int perHour, long hours) {
        return (int) Math.max(0, Math.min(MAX_STAT, stored - perHour * hours));
    }

    private static PetMood moodFor(long millisSinceFed) {
        if (millisSinceFed >= WEAK_AFTER_MILLIS) {
            return PetMood.WEAK;
        }
        return millisSinceFed >= HUNGRY_AFTER_MILLIS ? PetMood.HUNGRY : PetMood.HAPPY;
    }
}
