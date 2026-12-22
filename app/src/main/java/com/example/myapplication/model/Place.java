package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * A food place from Google Places. Google's terms allow storing only the place ID, so never save
 * the other details in Firestore or on the phone.
 */
public final class Place {

    @NonNull
    public final String id;
    @NonNull
    public final String name;
    public final double latitude;
    public final double longitude;
    @Nullable
    public final String address;
    /** Opening hours as text, or null if not known. */
    @Nullable
    public final String openingHours;
    /** Google does not say, so this is UNKNOWN unless a source states it. */
    @NonNull
    public final HalalStatus halalStatus;

    /** Google's name of the first photo, such as "places/ID/photos/REF", or null. */
    @Nullable
    public final String photoName;
    /** Who took the photo. Google requires showing this with the photo. */
    @Nullable
    public final String photoAuthor;
    @Nullable
    public final String photoAuthorUri;
    /** From Google's place types; RESTAURANT when not known. */
    @NonNull
    public final FoodKind kind;

    public Place(@NonNull String id, @NonNull String name, double latitude, double longitude,
            @Nullable String address, @Nullable String openingHours,
            @NonNull HalalStatus halalStatus) {
        this(id, name, latitude, longitude, address, openingHours, halalStatus, null, null, null);
    }

    public Place(@NonNull String id, @NonNull String name, double latitude, double longitude,
            @Nullable String address, @Nullable String openingHours,
            @NonNull HalalStatus halalStatus, @Nullable String photoName,
            @Nullable String photoAuthor, @Nullable String photoAuthorUri) {
        this(id, name, latitude, longitude, address, openingHours, halalStatus, photoName,
                photoAuthor, photoAuthorUri, FoodKind.RESTAURANT);
    }

    public Place(@NonNull String id, @NonNull String name, double latitude, double longitude,
            @Nullable String address, @Nullable String openingHours,
            @NonNull HalalStatus halalStatus, @Nullable String photoName,
            @Nullable String photoAuthor, @Nullable String photoAuthorUri,
            @NonNull FoodKind kind) {
        this.kind = kind;
        this.photoName = photoName;
        this.photoAuthor = photoAuthor;
        this.photoAuthorUri = photoAuthorUri;
        this.id = id;
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.address = address;
        this.openingHours = openingHours;
        this.halalStatus = halalStatus;
    }
}
