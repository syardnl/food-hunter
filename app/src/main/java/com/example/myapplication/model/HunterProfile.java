package com.example.myapplication.model;

import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;

/** A user's private profile, stored at {@code users/{uid}}. */
public class HunterProfile {

    private String displayName;
    @Nullable
    private String avatarKey;
    @Nullable
    private Timestamp createdAt;
    @Nullable
    private Timestamp updatedAt;
    private int totalPoints;
    @Nullable
    private String weekKey;
    private int weeklyPoints;
    @Nullable
    private String monthKey;
    private int monthlyPoints;
    @Nullable
    private String lastActiveLocalDate;
    private int currentStreak;
    /** The newest reward in {@code pointEvents}. */
    @Nullable
    private String lastEventId;
    @Nullable
    private PetState pet;
    @Nullable
    private Preferences preferences;

    public HunterProfile() {
        // Required by Firestore.
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    @Nullable
    public String getAvatarKey() {
        return avatarKey;
    }

    public void setAvatarKey(@Nullable String avatarKey) {
        this.avatarKey = avatarKey;
    }

    @Nullable
    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(@Nullable Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    @Nullable
    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(@Nullable Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }

    public int getTotalPoints() {
        return totalPoints;
    }

    public void setTotalPoints(int totalPoints) {
        this.totalPoints = totalPoints;
    }

    @Nullable
    public String getWeekKey() {
        return weekKey;
    }

    public void setWeekKey(@Nullable String weekKey) {
        this.weekKey = weekKey;
    }

    public int getWeeklyPoints() {
        return weeklyPoints;
    }

    public void setWeeklyPoints(int weeklyPoints) {
        this.weeklyPoints = weeklyPoints;
    }

    @Nullable
    public String getMonthKey() {
        return monthKey;
    }

    public void setMonthKey(@Nullable String monthKey) {
        this.monthKey = monthKey;
    }

    public int getMonthlyPoints() {
        return monthlyPoints;
    }

    public void setMonthlyPoints(int monthlyPoints) {
        this.monthlyPoints = monthlyPoints;
    }

    @Nullable
    public String getLastActiveLocalDate() {
        return lastActiveLocalDate;
    }

    public void setLastActiveLocalDate(@Nullable String lastActiveLocalDate) {
        this.lastActiveLocalDate = lastActiveLocalDate;
    }

    public int getCurrentStreak() {
        return currentStreak;
    }

    public void setCurrentStreak(int currentStreak) {
        this.currentStreak = currentStreak;
    }

    @Nullable
    public String getLastEventId() {
        return lastEventId;
    }

    public void setLastEventId(@Nullable String lastEventId) {
        this.lastEventId = lastEventId;
    }

    @Nullable
    public PetState getPet() {
        return pet;
    }

    public void setPet(@Nullable PetState pet) {
        this.pet = pet;
    }

    @Nullable
    public Preferences getPreferences() {
        return preferences;
    }

    public void setPreferences(@Nullable Preferences preferences) {
        this.preferences = preferences;
    }

    /** Notification choices. Everything is off until the user opts in. */
    public static class Preferences {

        private boolean petReminder;
        private boolean nearbyFavouriteAlert;
        private boolean reviewAlert;

        public Preferences() {
            // Required by Firestore.
        }

        public boolean isPetReminder() {
            return petReminder;
        }

        public void setPetReminder(boolean petReminder) {
            this.petReminder = petReminder;
        }

        public boolean isNearbyFavouriteAlert() {
            return nearbyFavouriteAlert;
        }

        public void setNearbyFavouriteAlert(boolean nearbyFavouriteAlert) {
            this.nearbyFavouriteAlert = nearbyFavouriteAlert;
        }

        public boolean isReviewAlert() {
            return reviewAlert;
        }

        public void setReviewAlert(boolean reviewAlert) {
            this.reviewAlert = reviewAlert;
        }
    }
}
