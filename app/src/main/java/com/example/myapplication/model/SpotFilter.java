package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.util.DistanceUtils;

/** The user's choices on Search and Map. Each with...() returns a changed copy. */
public final class SpotFilter {

    public static final SpotFilter DEFAULT =
            new SpotFilter("", null, null, (int) DistanceUtils.NEARBY_RADIUS_METRES);

    @NonNull
    public final String query;
    /** Null means any price, including unknown. */
    @Nullable
    public final PriceBand price;
    /** Null means all spots, including those with unknown status. */
    @Nullable
    public final HalalStatus halal;
    public final int maxDistanceMetres;

    private SpotFilter(@NonNull String query, @Nullable PriceBand price,
            @Nullable HalalStatus halal, int maxDistanceMetres) {
        this.query = query;
        this.price = price;
        this.halal = halal;
        this.maxDistanceMetres = maxDistanceMetres;
    }

    @NonNull
    public SpotFilter withQuery(@NonNull String newQuery) {
        return new SpotFilter(newQuery, price, halal, maxDistanceMetres);
    }

    @NonNull
    public SpotFilter withPrice(@Nullable PriceBand newPrice) {
        return new SpotFilter(query, newPrice, halal, maxDistanceMetres);
    }

    @NonNull
    public SpotFilter withHalal(@Nullable HalalStatus newHalal) {
        return new SpotFilter(query, price, newHalal, maxDistanceMetres);
    }

    @NonNull
    public SpotFilter withMaxDistance(int metres) {
        return new SpotFilter(query, price, halal, metres);
    }
}
