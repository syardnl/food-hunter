package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** A food place from Geoapify. Never store its details in Firestore. */
public final class Place {

    @NonNull
    public final String id;
    @NonNull
    public final String name;
    public final double latitude;
    public final double longitude;
    @Nullable
    public final String address;
    /** In OpenStreetMap's own format, such as "Mo-Fr 08:00-17:00". */
    @Nullable
    public final String openingHours;
    /** UNKNOWN unless OpenStreetMap states it. */
    @NonNull
    public final HalalStatus halalStatus;

    public Place(@NonNull String id, @NonNull String name, double latitude, double longitude,
            @Nullable String address, @Nullable String openingHours,
            @NonNull HalalStatus halalStatus) {
        this.id = id;
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.address = address;
        this.openingHours = openingHours;
        this.halalStatus = halalStatus;
    }
}
