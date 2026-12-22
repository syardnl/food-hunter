package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.util.DistanceUtils;

/** The user's choices on Search and Map. Each with...() returns a changed copy. */
public final class SpotFilter {

    public enum Sort {
        NEAREST,
        /** By lowest known price; spots with an unknown price come last. */
        CHEAPEST,
        /** By average app rating; spots without ratings come last. */
        BEST_RATED
    }

    public static final SpotFilter DEFAULT =
            new SpotFilter("", null, null, (int) DistanceUtils.NEARBY_RADIUS_METRES,
                    Sort.NEAREST);

    @NonNull
    public final String query;
    /** Highest starting price in sen the user will pay. Null means any price, including unknown. */
    @Nullable
    public final Integer maxPriceSen;
    /** Null means all spots, including those with unknown status. */
    @Nullable
    public final HalalStatus halal;
    public final int maxDistanceMetres;
    @NonNull
    public final Sort sort;

    private SpotFilter(@NonNull String query, @Nullable Integer maxPriceSen,
            @Nullable HalalStatus halal, int maxDistanceMetres, @NonNull Sort sort) {
        this.query = query;
        this.maxPriceSen = maxPriceSen;
        this.halal = halal;
        this.maxDistanceMetres = maxDistanceMetres;
        this.sort = sort;
    }

    /** How many of price, halal and distance differ from the default. */
    public int activeCount() {
        return (maxPriceSen == null ? 0 : 1) + (halal == null ? 0 : 1)
                + (maxDistanceMetres == DEFAULT.maxDistanceMetres ? 0 : 1);
    }

    /** For saving the choices when Android closes the app in the background. */
    @NonNull
    public String[] toSaved() {
        return new String[]{query, maxPriceSen == null ? "" : String.valueOf(maxPriceSen),
                halal == null ? "" : halal.name(), String.valueOf(maxDistanceMetres),
                sort.name()};
    }

    @NonNull
    public static SpotFilter fromSaved(@Nullable String[] saved) {
        return saved == null ? DEFAULT : new SpotFilter(saved[0],
                priceFromSaved(saved[1]),
                saved[2].isEmpty() ? null : HalalStatus.valueOf(saved[2]),
                Integer.parseInt(saved[3]), Sort.valueOf(saved[4]));
    }

    /** Also reads the price bands that older versions saved. */
    @Nullable
    private static Integer priceFromSaved(@NonNull String saved) {
        if (saved.isEmpty()) {
            return null;
        }
        if (saved.equals("UP_TO_RM7")) {
            return 700;
        }
        try {
            return Integer.parseInt(saved);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @NonNull
    public SpotFilter withQuery(@NonNull String newQuery) {
        return new SpotFilter(newQuery, maxPriceSen, halal, maxDistanceMetres, sort);
    }

    @NonNull
    public SpotFilter withMaxPrice(@Nullable Integer sen) {
        return new SpotFilter(query, sen, halal, maxDistanceMetres, sort);
    }

    @NonNull
    public SpotFilter withHalal(@Nullable HalalStatus newHalal) {
        return new SpotFilter(query, maxPriceSen, newHalal, maxDistanceMetres, sort);
    }

    @NonNull
    public SpotFilter withMaxDistance(int metres) {
        return new SpotFilter(query, maxPriceSen, halal, metres, sort);
    }

    @NonNull
    public SpotFilter withSort(@NonNull Sort newSort) {
        return new SpotFilter(query, maxPriceSen, halal, maxDistanceMetres, newSort);
    }
}
