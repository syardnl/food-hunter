package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.util.DistanceUtils;

/** The user's choices on Search and Map. Each with...() returns a changed copy. */
public final class SpotFilter {

    /** No distance limit: typed words are searched all over the world. */
    public static final int ANYWHERE = Integer.MAX_VALUE;
    /** The lowest average app rating that "Rated 4★ and up" shows. */
    public static final double GOOD_RATING = 4.0;

    public static final SpotFilter DEFAULT =
            new SpotFilter("", null, false, (int) DistanceUtils.NEARBY_RADIUS_METRES);

    @NonNull
    public final String query;
    /** Null means every kind of food place. */
    @Nullable
    public final FoodKind kind;
    /** True shows only spots that app users rated 4 stars or more on average. */
    public final boolean goodRatingOnly;
    /** Metres, or ANYWHERE. Results are always closest first. */
    public final int maxDistanceMetres;

    private SpotFilter(@NonNull String query, @Nullable FoodKind kind, boolean goodRatingOnly,
            int maxDistanceMetres) {
        this.query = query;
        this.kind = kind;
        this.goodRatingOnly = goodRatingOnly;
        this.maxDistanceMetres = maxDistanceMetres;
    }

    public boolean isAnywhere() {
        return maxDistanceMetres == ANYWHERE;
    }

    /** How many of food type, rating and distance differ from the default. */
    public int activeCount() {
        return (kind == null ? 0 : 1) + (goodRatingOnly ? 1 : 0)
                + (maxDistanceMetres == DEFAULT.maxDistanceMetres ? 0 : 1);
    }

    /** For saving the choices when Android closes the app in the background. */
    @NonNull
    public String[] toSaved() {
        return new String[]{query, kind == null ? "" : kind.name(),
                String.valueOf(goodRatingOnly), String.valueOf(maxDistanceMetres)};
    }

    /** Choices saved by older versions, with price, halal and sort, fall back to defaults. */
    @NonNull
    public static SpotFilter fromSaved(@Nullable String[] saved) {
        if (saved == null || saved.length < 4) {
            return DEFAULT;
        }
        int metres;
        try {
            metres = Integer.parseInt(saved[3]);
        } catch (NumberFormatException e) {
            metres = DEFAULT.maxDistanceMetres;
        }
        return new SpotFilter(saved[0], kindOrNull(saved[1]), Boolean.parseBoolean(saved[2]),
                metres);
    }

    @Nullable
    private static FoodKind kindOrNull(@NonNull String name) {
        try {
            return name.isEmpty() ? null : FoodKind.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    @NonNull
    public SpotFilter withQuery(@NonNull String newQuery) {
        return new SpotFilter(newQuery, kind, goodRatingOnly, maxDistanceMetres);
    }

    @NonNull
    public SpotFilter withKind(@Nullable FoodKind newKind) {
        return new SpotFilter(query, newKind, goodRatingOnly, maxDistanceMetres);
    }

    @NonNull
    public SpotFilter withGoodRatingOnly(boolean only) {
        return new SpotFilter(query, kind, only, maxDistanceMetres);
    }

    /** @param metres metres, or ANYWHERE */
    @NonNull
    public SpotFilter withMaxDistance(int metres) {
        return new SpotFilter(query, kind, goodRatingOnly, metres);
    }

}
