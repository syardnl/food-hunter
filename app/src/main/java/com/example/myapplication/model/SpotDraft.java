package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** The checked values of the spot form, ready to be saved. Null prices mean unknown. */
public final class SpotDraft {

    @NonNull
    public final String name;
    @Nullable
    public final String description;
    @Nullable
    public final Integer priceMinSen;
    @Nullable
    public final Integer priceMaxSen;
    @NonNull
    public final HalalStatus halalStatus;
    public final double latitude;
    public final double longitude;

    public SpotDraft(@NonNull String name, @Nullable String description,
            @Nullable Integer priceMinSen, @Nullable Integer priceMaxSen,
            @NonNull HalalStatus halalStatus, double latitude, double longitude) {
        this.name = name;
        this.description = description;
        this.priceMinSen = priceMinSen;
        this.priceMaxSen = priceMaxSen;
        this.halalStatus = halalStatus;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
