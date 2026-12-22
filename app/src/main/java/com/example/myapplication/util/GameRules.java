package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Levels, quests and badges. Everything is worked out from numbers the profile already stores,
 * so nothing new is saved and nobody can earn a badge the rules would not give points for.
 */
public final class GameRules {

    /** Each level needs 50 more points than the one before: 0, 50, 150, 300, 500, 750... */
    public static final int LEVEL_STEP = 25;
    public static final int MAX_LEVEL = 99;

    /** Points a hunter should earn in a week for the weekly quest. */
    public static final int WEEKLY_GOAL = 50;

    private GameRules() {
    }

    /** Total points needed to reach a level. Level 1 needs none. */
    public static int pointsForLevel(int level) {
        int capped = Math.max(1, Math.min(MAX_LEVEL, level));
        return LEVEL_STEP * capped * (capped - 1);
    }

    public static int levelFor(int totalPoints) {
        int level = 1;
        while (level < MAX_LEVEL && totalPoints >= pointsForLevel(level + 1)) {
            level++;
        }
        return level;
    }

    /** Points earned inside the current level. */
    public static int pointsIntoLevel(int totalPoints) {
        return Math.max(0, totalPoints) - pointsForLevel(levelFor(totalPoints));
    }

    /** Points the current level spans, or 0 at the last level. */
    public static int levelSize(int totalPoints) {
        int level = levelFor(totalPoints);
        return level >= MAX_LEVEL ? 0 : pointsForLevel(level + 1) - pointsForLevel(level);
    }

    /** True if going from {@code before} to {@code after} points passes at least one level. */
    public static boolean levelledUp(int before, int after) {
        return levelFor(after) > levelFor(before);
    }

    /** Points stored for a week or month count only while that period is still the current one. */
    public static int currentPeriodPoints(@Nullable String storedKey, int storedPoints,
            @NonNull String currentKey) {
        return currentKey.equals(storedKey) ? Math.max(0, storedPoints) : 0;
    }

    /** The numbers that quests and badges are judged on. */
    public static final class Snapshot {

        public final int totalPoints;
        public final int weeklyPoints;
        public final int monthlyPoints;
        public final int streak;
        public final boolean checkedInToday;
        public final boolean petHappy;

        public Snapshot(int totalPoints, int weeklyPoints, int monthlyPoints, int streak,
                boolean checkedInToday, boolean petHappy) {
            this.totalPoints = totalPoints;
            this.weeklyPoints = weeklyPoints;
            this.monthlyPoints = monthlyPoints;
            this.streak = streak;
            this.checkedInToday = checkedInToday;
            this.petHappy = petHappy;
        }
    }

    /** A goal for today or this week. */
    public enum Quest {
        CHECK_IN_TODAY,
        HAPPY_PET,
        WEEKLY_POINTS;

        public int target() {
            return this == WEEKLY_POINTS ? WEEKLY_GOAL : 1;
        }

        public int progress(@NonNull Snapshot snapshot) {
            switch (this) {
                case CHECK_IN_TODAY:
                    return snapshot.checkedInToday ? 1 : 0;
                case HAPPY_PET:
                    return snapshot.petHappy ? 1 : 0;
                default:
                    return Math.min(WEEKLY_GOAL, snapshot.weeklyPoints);
            }
        }

        public boolean done(@NonNull Snapshot snapshot) {
            return progress(snapshot) >= target();
        }
    }

    /** A badge stays earned only as long as its number holds, except the point badges. */
    public enum Badge {
        FIRST_BITE(10),
        PRO_HUNTER(RankRules.PRO_HUNTER_POINTS),
        LEGEND(RankRules.LEGEND_POINTS),
        ON_FIRE(3),
        WEEK_WARRIOR(7),
        BUSY_WEEK(WEEKLY_GOAL),
        MONTH_STAR(150),
        LEVEL_FIVE(5);

        private final int target;

        Badge(int target) {
            this.target = target;
        }

        public int target() {
            return target;
        }

        public int value(@NonNull Snapshot snapshot) {
            switch (this) {
                case ON_FIRE:
                case WEEK_WARRIOR:
                    return snapshot.streak;
                case BUSY_WEEK:
                    return snapshot.weeklyPoints;
                case MONTH_STAR:
                    return snapshot.monthlyPoints;
                case LEVEL_FIVE:
                    return levelFor(snapshot.totalPoints);
                default:
                    return snapshot.totalPoints;
            }
        }

        public boolean earned(@NonNull Snapshot snapshot) {
            return value(snapshot) >= target;
        }
    }

    public static int badgesEarned(@NonNull Snapshot snapshot) {
        int count = 0;
        for (Badge badge : Badge.values()) {
            if (badge.earned(snapshot)) {
                count++;
            }
        }
        return count;
    }
}
