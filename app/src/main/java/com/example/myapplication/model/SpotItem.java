package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.firestore.GeoPoint;

/**
 * UI-only view of a spot from either source, combined with its app metadata and the distance from
 * the user. It is never stored in Firestore. Null prices mean unknown.
 */
public class SpotItem implements Cloneable {

    /** Stated by OpenStreetMap contributors. Every other source is a report by an app user. */
    public static final String HALAL_SOURCE_OPENSTREETMAP = "OPENSTREETMAP";

    public static final int UNKNOWN_COUNT = -1;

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
    @Nullable
    private String address;
    @Nullable
    private String openingHours;
    private boolean hasPhoto;
    /** Google's photo of the place, never stored. */
    @Nullable
    private String googlePhotoName;
    @Nullable
    private String photoAuthor;
    @Nullable
    private String photoAuthorUri;
    private long photoVersion;
    private int ratingSum;
    private int ratingCount;
    private double distanceMetres;
    /** Users' own spots do not say, so they count as restaurants and stalls. */
    private FoodKind kind = FoodKind.RESTAURANT;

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
        item.photoVersion =
                spot.getUpdatedAt() == null ? 0 : spot.getUpdatedAt().toDate().getTime();
        item.priceMinSen = spot.getPriceMinSen();
        item.priceMaxSen = spot.getPriceMaxSen();
        if (spot.getHalalStatus() != null) {
            item.halalStatus = spot.getHalalStatus();
            item.halalSource = spot.getHalalSource();
        }
        item.applyMeta(meta);
        return item;
    }

    /**
     * Geoapify has no prices and rarely knows the Halal status. What it does not state stays
     * unknown unless the app's own metadata has it.
     */
    @NonNull
    public static SpotItem fromGeoapify(@NonNull String spotKey, @NonNull Place place,
            @Nullable SpotMeta meta, double distanceMetres) {
        SpotItem item = new SpotItem(spotKey, SpotSource.GEOAPIFY, place.name, place.latitude,
                place.longitude, distanceMetres);
        item.geoapifyPlaceId = place.id;
        item.address = place.address;
        item.openingHours = place.openingHours;
        item.googlePhotoName = place.photoName;
        item.photoAuthor = place.photoAuthor;
        item.photoAuthorUri = place.photoAuthorUri;
        item.kind = place.kind;
        if (place.halalStatus != HalalStatus.UNKNOWN) {
            item.halalStatus = place.halalStatus;
            item.halalSource = HALAL_SOURCE_OPENSTREETMAP;
        }
        item.applyMeta(meta);
        return item;
    }

    /** The listing gives name, position and address. Price and Halal stay the community's. */
    @NonNull
    public SpotItem withListing(@NonNull Place place, double newDistanceMetres) {
        SpotItem item = copy();
        item.name = place.name;
        item.latitude = place.latitude;
        item.longitude = place.longitude;
        item.address = place.address;
        item.openingHours = place.openingHours;
        item.kind = place.kind;
        item.distanceMetres = newDistanceMetres;
        return item;
    }

    /** The same spot after the user has moved. */
    @NonNull
    public SpotItem withDistance(double newDistanceMetres) {
        SpotItem item = copy();
        item.distanceMetres = newDistanceMetres;
        return item;
    }

    @NonNull
    public SpotItem withMeta(@Nullable SpotMeta meta) {
        SpotItem item = copy();
        item.applyMeta(meta);
        return item;
    }

    /** For when the ratings could not be loaded, which is not the same as having none. */
    @NonNull
    public SpotItem withUnknownRatings() {
        SpotItem item = copy();
        item.ratingCount = UNKNOWN_COUNT;
        return item;
    }

    private SpotItem copy() {
        try {
            return (SpotItem) clone();
        } catch (CloneNotSupportedException e) {
            throw new AssertionError(e);
        }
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

    /** Only for showing buttons. The security rules decide who may really change a spot. */
    public boolean isOwnedBy(@Nullable String uid) {
        return source == SpotSource.COMMUNITY && uid != null && uid.equals(ownerId);
    }

    @Nullable
    public String getGeoapifyPlaceId() {
        return geoapifyPlaceId;
    }

    @Nullable
    public String getGooglePhotoName() {
        return googlePhotoName;
    }

    /** Who took Google's photo; must be shown with it. Null for the users' own photos. */
    @Nullable
    public String getPhotoAuthor() {
        return googlePhotoName == null || hasPhoto ? null : photoAuthor;
    }

    @Nullable
    public String getPhotoAuthorUri() {
        return getPhotoAuthor() == null ? null : photoAuthorUri;
    }

    @Nullable
    public String getAddress() {
        return address;
    }

    @Nullable
    public String getOpeningHours() {
        return openingHours;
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

    @NonNull
    public FoodKind getKind() {
        return kind;
    }

    /** The image itself is a separate document, see docs/contracts.md section 2. */
    public boolean getHasPhoto() {
        return hasPhoto;
    }

    /** Changes whenever the owner saves the spot. */
    public long getPhotoVersion() {
        return photoVersion;
    }

    public int getRatingSum() {
        return ratingSum;
    }

    /** UNKNOWN_COUNT if the ratings could not be loaded. */
    public int getRatingCount() {
        return ratingCount;
    }

    /** 0 if nobody has rated the spot. */
    public double getAverageRating() {
        return ratingCount <= 0 ? 0 : (double) ratingSum / ratingCount;
    }

    /** NaN if unknown. */
    public double getDistanceMetres() {
        return distanceMetres;
    }
}
