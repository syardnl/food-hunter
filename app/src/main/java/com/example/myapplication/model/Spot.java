package com.example.myapplication.model;

import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.GeoPoint;

/** A community spot stored at {@code spots/{communityId}}. Prices are in sen; null means unknown. */
public class Spot {

    private String ownerId;
    private String name;
    @Nullable
    private String description;
    private GeoPoint location;
    @Nullable
    private String geohash;
    @Nullable
    private Integer priceMinSen;
    @Nullable
    private Integer priceMaxSen;
    private HalalStatus halalStatus = HalalStatus.UNKNOWN;
    @Nullable
    private String halalSource;
    @Nullable
    private String photoStoragePath;
    @Nullable
    private Timestamp createdAt;
    @Nullable
    private Timestamp updatedAt;
    @Nullable
    private String linkedGooglePlaceId;
    private SpotStatus status = SpotStatus.ACTIVE;
    private boolean demoOnly;

    public Spot() {
        // Required by Firestore.
    }

    public String getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(String ownerId) {
        this.ownerId = ownerId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Nullable
    public String getDescription() {
        return description;
    }

    public void setDescription(@Nullable String description) {
        this.description = description;
    }

    public GeoPoint getLocation() {
        return location;
    }

    public void setLocation(GeoPoint location) {
        this.location = location;
    }

    @Nullable
    public String getGeohash() {
        return geohash;
    }

    public void setGeohash(@Nullable String geohash) {
        this.geohash = geohash;
    }

    @Nullable
    public Integer getPriceMinSen() {
        return priceMinSen;
    }

    public void setPriceMinSen(@Nullable Integer priceMinSen) {
        this.priceMinSen = priceMinSen;
    }

    @Nullable
    public Integer getPriceMaxSen() {
        return priceMaxSen;
    }

    public void setPriceMaxSen(@Nullable Integer priceMaxSen) {
        this.priceMaxSen = priceMaxSen;
    }

    public HalalStatus getHalalStatus() {
        return halalStatus;
    }

    public void setHalalStatus(HalalStatus halalStatus) {
        this.halalStatus = halalStatus;
    }

    @Nullable
    public String getHalalSource() {
        return halalSource;
    }

    public void setHalalSource(@Nullable String halalSource) {
        this.halalSource = halalSource;
    }

    @Nullable
    public String getPhotoStoragePath() {
        return photoStoragePath;
    }

    public void setPhotoStoragePath(@Nullable String photoStoragePath) {
        this.photoStoragePath = photoStoragePath;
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

    @Nullable
    public String getLinkedGooglePlaceId() {
        return linkedGooglePlaceId;
    }

    public void setLinkedGooglePlaceId(@Nullable String linkedGooglePlaceId) {
        this.linkedGooglePlaceId = linkedGooglePlaceId;
    }

    public SpotStatus getStatus() {
        return status;
    }

    public void setStatus(SpotStatus status) {
        this.status = status;
    }

    public boolean isDemoOnly() {
        return demoOnly;
    }

    public void setDemoOnly(boolean demoOnly) {
        this.demoOnly = demoOnly;
    }
}
