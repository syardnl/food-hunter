package com.example.myapplication.model;

import androidx.annotation.NonNull;

/** The user's choices on Search and Map. Each with...() returns a changed copy. */
public final class SpotFilter {

    public static final SpotFilter DEFAULT = new SpotFilter("");

    @NonNull
    public final String query;

    private SpotFilter(@NonNull String query) {
        this.query = query;
    }

    @NonNull
    public SpotFilter withQuery(@NonNull String newQuery) {
        return new SpotFilter(newQuery);
    }
}
