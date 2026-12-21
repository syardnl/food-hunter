package com.example.myapplication.model;

import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;

/** App-owned data about any spot, stored at {@code spotMeta/{spotKey}}. Prices are in sen. */
public class SpotMeta {

    private SpotSource source;
    @Nullable
    private String communityId;
    @Nullable
    private String geoapifyPlaceId;
    @Nullable
    private Integer appPriceMinSen;
    @Nullable
    private Integer appPriceMaxSen;
    @Nullable
    private HalalStatus halalStatus;
    @Nullable
    private String halalSource;
    @Nullable
    private String metadataContributorId;
    private int ratingSum;
    private int ratingCount;
    @Nullable
    private Timestamp updatedAt;

    public SpotMeta() {
        // Required by Firestore.
    }

    public SpotSource getSource() {
        return source;
    }

    public void setSource(SpotSource source) {
        this.source = source;
    }

    @Nullable
    public String getCommunityId() {
        return communityId;
    }

    public void setCommunityId(@Nullable String communityId) {
        this.communityId = communityId;
    }

    @Nullable
    public String getGeoapifyPlaceId() {
        return geoapifyPlaceId;
    }

    public void setGeoapifyPlaceId(@Nullable String geoapifyPlaceId) {
        this.geoapifyPlaceId = geoapifyPlaceId;
    }

    @Nullable
    public Integer getAppPriceMinSen() {
        return appPriceMinSen;
    }

    public void setAppPriceMinSen(@Nullable Integer appPriceMinSen) {
        this.appPriceMinSen = appPriceMinSen;
    }

    @Nullable
    public Integer getAppPriceMaxSen() {
        return appPriceMaxSen;
    }

    public void setAppPriceMaxSen(@Nullable Integer appPriceMaxSen) {
        this.appPriceMaxSen = appPriceMaxSen;
    }

    @Nullable
    public HalalStatus getHalalStatus() {
        return halalStatus;
    }

    public void setHalalStatus(@Nullable HalalStatus halalStatus) {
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
    public String getMetadataContributorId() {
        return metadataContributorId;
    }

    public void setMetadataContributorId(@Nullable String metadataContributorId) {
        this.metadataContributorId = metadataContributorId;
    }

    public int getRatingSum() {
        return ratingSum;
    }

    public void setRatingSum(int ratingSum) {
        this.ratingSum = ratingSum;
    }

    public int getRatingCount() {
        return ratingCount;
    }

    public void setRatingCount(int ratingCount) {
        this.ratingCount = ratingCount;
    }

    @Nullable
    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(@Nullable Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }
}
