package com.example.myapplication.model;

import androidx.annotation.NonNull;

/** One user in a leaderboard, stored at {@code leaderboards/{periodKey}/entries/{uid}}. */
public final class LeaderboardEntry {

    @NonNull
    public final String uid;
    @NonNull
    public final String displayName;
    public final int points;

    public LeaderboardEntry(@NonNull String uid, @NonNull String displayName, int points) {
        this.uid = uid;
        this.displayName = displayName;
        this.points = points;
    }
}
