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
    /** Null means any price, including unknown. */
    @Nullable
    public final PriceBand price;
    /** Null means all spots, including those with unknown status. */
    @Nullable
    public final HalalStatus halal;
    public final int maxDistanceMetres;
    @NonNull
    public final Sort sort;

    private SpotFilter(@NonNull String query, @Nullable PriceBand price,
            @Nullable HalalStatus halal, int maxDistanceMetres, @NonNull Sort sort) {
        this.query = query;
        this.price = price;
        this.halal = halal;
        this.maxDistanceMetres = maxDistanceMetres;
        this.sort = sort;
    }

    /** How many of price, halal and distance differ from the default. */
    public int activeCount() {
        return (price == null ? 0 : 1) + (halal == null ? 0 : 1)
                + (maxDistanceMetres == DEFAULT.maxDistanceMetres ? 0 : 1);
    }

    /** For saving the choices when Android closes the app in the background. */
    @NonNull
    public String[] toSaved() {
        return new String[]{query, price == null ? "" : price.name(),
                halal == null ? "" : halal.name(), String.valueOf(maxDistanceMetres),
                sort.name()};
    }

    @NonNull
    public static SpotFilter fromSaved(@Nullable String[] saved) {
        return saved == null ? DEFAULT : new SpotFilter(saved[0],
                saved[1].isEmpty() ? null : PriceBand.valueOf(saved[1]),
                saved[2].isEmpty() ? null : HalalStatus.valueOf(saved[2]),
                Integer.parseInt(saved[3]), Sort.valueOf(saved[4]));
    }

    @NonNull
    public SpotFilter withQuery(@NonNull String newQuery) {
        return new SpotFilter(newQuery, price, halal, maxDistanceMetres, sort);
    }

    @NonNull
    public SpotFilter withPrice(@Nullable PriceBand newPrice) {
        return new SpotFilter(query, newPrice, halal, maxDistanceMetres, sort);
    }

    @NonNull
    public SpotFilter withHalal(@Nullable HalalStatus newHalal) {
        return new SpotFilter(query, price, newHalal, maxDistanceMetres, sort);
    }

    @NonNull
    public SpotFilter withMaxDistance(int metres) {
        return new SpotFilter(query, price, halal, metres, sort);
    }

    @NonNull
    public SpotFilter withSort(@NonNull Sort newSort) {
        return new SpotFilter(query, price, halal, maxDistanceMetres, newSort);
    }
}
