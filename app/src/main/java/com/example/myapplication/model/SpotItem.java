package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.firestore.GeoPoint;

/**
 * UI-only view of a spot from either source, combined with its app metadata and the distance from
 * the user. It is never stored in Firestore. Null prices mean unknown.
 */
public class SpotItem {

    private String spotKey;
    private SpotSource source;
    private String name;
    @Nullable
    private String description;
    private double latitude;
    private double longitude;
    @Nullable
    private String ownerId;
    @Nullable
    private String geoapifyPlaceId;
    @Nullable
    private Integer priceMinSen;
    @Nullable
    private Integer priceMaxSen;
    private HalalStatus halalStatus = HalalStatus.UNKNOWN;
    @Nullable
    private String halalSource;
    private boolean hasPhoto;
    private int ratingSum;
    private int ratingCount;
    private double distanceMetres;

    private SpotItem(String spotKey, SpotSource source, String name, double latitude,
            double longitude, double distanceMetres) {
        this.spotKey = spotKey;
        this.source = source;
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
        this.distanceMetres = distanceMetres;
    }

    /** Values the owner entered win; metadata only fills in what the owner left unknown. */
    @NonNull
    public static SpotItem fromCommunity(@NonNull String spotKey, @NonNull Spot spot,
            @Nullable SpotMeta meta, double distanceMetres) {
        GeoPoint location = spot.getLocation();
        SpotItem item = new SpotItem(spotKey, SpotSource.COMMUNITY, spot.getName(),
                location.getLatitude(), location.getLongitude(), distanceMetres);
        item.description = spot.getDescription();
        item.ownerId = spot.getOwnerId();
        item.geoapifyPlaceId = spot.getLinkedGeoapifyPlaceId();
        item.hasPhoto = spot.getHasPhoto();
        item.priceMinSen = spot.getPriceMinSen();
        item.priceMaxSen = spot.getPriceMaxSen();
        if (spot.getHalalStatus() != null) {
            item.halalStatus = spot.getHalalStatus();
            item.halalSource = spot.getHalalSource();
        }
        item.applyMeta(meta);
        return item;
    }

    /** Geoapify supplies no price or Halal data, so both stay unknown unless metadata has them. */
    @NonNull
    public static SpotItem fromGeoapify(@NonNull String spotKey, @NonNull String geoapifyPlaceId,
            @NonNull String name, double latitude, double longitude, @Nullable SpotMeta meta,
            double distanceMetres) {
        SpotItem item = new SpotItem(spotKey, SpotSource.GEOAPIFY, name, latitude, longitude,
                distanceMetres);
        item.geoapifyPlaceId = geoapifyPlaceId;
        item.applyMeta(meta);
        return item;
    }

    private void applyMeta(@Nullable SpotMeta meta) {
        if (meta == null) {
            return;
        }
        ratingSum = meta.getRatingSum();
        ratingCount = meta.getRatingCount();
        if (priceMinSen == null && priceMaxSen == null) {
            priceMinSen = meta.getAppPriceMinSen();
            priceMaxSen = meta.getAppPriceMaxSen();
        }
        if (halalStatus == HalalStatus.UNKNOWN && meta.getHalalStatus() != null) {
            halalStatus = meta.getHalalStatus();
            halalSource = meta.getHalalSource();
        }
    }

    public String getSpotKey() {
        return spotKey;
    }

    public SpotSource getSource() {
        return source;
    }

    public String getName() {
        return name;
    }

    @Nullable
    public String getDescription() {
        return description;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    @Nullable
    public String getOwnerId() {
        return ownerId;
    }

    @Nullable
    public String getGeoapifyPlaceId() {
        return geoapifyPlaceId;
    }

    @Nullable
    public Integer getPriceMinSen() {
        return priceMinSen;
    }

    @Nullable
    public Integer getPriceMaxSen() {
        return priceMaxSen;
    }

    public HalalStatus getHalalStatus() {
        return halalStatus;
    }

    @Nullable
    public String getHalalSource() {
        return halalSource;
    }

    /** The image itself is a separate document, see docs/contracts.md section 2. */
    public boolean getHasPhoto() {
        return hasPhoto;
    }

    public int getRatingSum() {
        return ratingSum;
    }

    public int getRatingCount() {
        return ratingCount;
    }

    public double getDistanceMetres() {
        return distanceMetres;
    }
}
