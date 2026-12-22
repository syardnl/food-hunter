package com.example.myapplication.data;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.Place;
import com.example.myapplication.model.Spot;
import com.example.myapplication.model.SpotDraft;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotMeta;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.model.SpotStatus;
import com.example.myapplication.util.DistanceUtils;
import com.example.myapplication.util.SpotKeys;
import com.example.myapplication.util.SpotNames;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Loads food spots and saves community spots. */
public class SpotRepository {

    /** Firestore accepts at most 30 values in the query that follows their ratings. */
    private static final int OWN_SPOTS_LIMIT = 30;
    private static final String TAG = "SpotRepository";
    private static final String HALAL_SOURCE_USER_REPORTED = "USER_REPORTED";
    /** docs/contracts.md section 1. */
    private static final double DUPLICATE_RADIUS_METRES = 50;
    /** Firestore accepts at most 30 values in one "in" query. */
    private static final int META_BATCH = 30;

    private final FirebaseFirestore firestore;
    private final PlacesRepository places;

    public SpotRepository(@NonNull Context context) {
        this(FirebaseFirestore.getInstance(), PlacesRepository.getInstance(context));
    }

    @VisibleForTesting
    SpotRepository(FirebaseFirestore firestore, @Nullable PlacesRepository places) {
        this.firestore = firestore;
        this.places = places;
    }

    /**
     * Food within 3 km from both sources. The task always succeeds: the result says which source
     * had a problem.
     *
     * @param refresh true if the user asked for new results
     */
    @NonNull
    public Task<NearbyResult> loadNearby(double latitude, double longitude, boolean refresh) {
        return loadNearby(latitude, longitude, DistanceUtils.NEARBY_RADIUS_METRES, refresh);
    }

    /** Like loadNearby(), but within the given radius. */
    @NonNull
    public Task<NearbyResult> loadNearby(double latitude, double longitude, double radiusMetres,
            boolean refresh) {
        Task<PlacesResult> placesTask =
                places.searchNearby(latitude, longitude, radiusMetres, refresh);
        Task<QuerySnapshot> communityTask = queryCommunity(latitude, radiusMetres);
        return Tasks.whenAllComplete(placesTask, communityTask).continueWithTask(ignored -> {
            List<Place> foundPlaces = Collections.emptyList();
            PlacesException.Reason placesProblem = PlacesException.Reason.BAD_ANSWER;
            long fetchedAt = 0;
            if (placesTask.isSuccessful()) {
                PlacesResult result = placesTask.getResult();
                foundPlaces = places.withFoundByName(result.places);
                placesProblem = result.problem;
                fetchedAt = result.fetchedAt;
            } else if (placesTask.getException() instanceof PlacesException) {
                placesProblem = ((PlacesException) placesTask.getException()).reason;
            }

            List<CommunitySpot> community = Collections.emptyList();
            boolean communityProblem = !communityTask.isSuccessful();
            if (communityProblem) {
                // If the index is missing, this message contains a link that creates it.
                Log.w(TAG, "Community spots not loaded", communityTask.getException());
            } else {
                community = nearby(communityTask.getResult(), latitude, longitude,
                        radiusMetres);
                communityProblem = communityTask.getResult().getMetadata().isFromCache();
            }
            return addMeta(community, foundPlaces, latitude, longitude, radiusMetres,
                    placesProblem, fetchedAt, communityProblem);
        });
    }

    /**
     * Asks Google for food places by name. True if new places were found; then call
     * loadNearby() again to show them.
     */
    @NonNull
    public Task<Boolean> searchByName(@NonNull String words, double latitude, double longitude,
            double radiusMetres) {
        return places.searchByName(words, latitude, longitude, radiusMetres);
    }

    /**
     * One spot from either source, with an unknown distance (NaN). Fails with
     * SpotUnavailableException if the spot is gone or the key is not valid.
     */
    @NonNull
    public Task<SpotItem> loadByKey(@Nullable String spotKey) {
        SpotKeys.Parsed key = SpotKeys.parse(spotKey);
        if (key == null) {
            return Tasks.forException(new SpotUnavailableException());
        }
        Task<DocumentSnapshot> metaTask =
                firestore.collection("spotMeta").document(spotKey).get();
        Task<SpotItem> spotTask = key.getSource() == SpotSource.COMMUNITY
                ? firestore.collection("spots").document(key.getId()).get()
                        .continueWith(task -> communityItem(spotKey, task))
                : places.fetchDetails(key.getId()).continueWith(task -> placeItem(spotKey, task));
        return Tasks.whenAllComplete(spotTask, metaTask).continueWithTask(ignored -> {
            if (!spotTask.isSuccessful()) {
                return spotTask;
            }
            SpotItem item = spotTask.getResult();
            return Tasks.forResult(metaTask.isSuccessful()
                    ? item.withMeta(metaTask.getResult().toObject(SpotMeta.class))
                    : item.withUnknownRatings());
        });
    }

    /**
     * Reports the keys and names of up to 30 spots of this user, now and after every change. The
     * query only compares for equality, so it needs no index.
     */
    @NonNull
    public ListenerRegistration observeOwnSpots(@NonNull String uid,
            @NonNull Consumer<Map<String, String>> onSpots) {
        return firestore.collection("spots").whereEqualTo("ownerId", uid)
                .whereEqualTo("status", SpotStatus.ACTIVE.name()).limit(OWN_SPOTS_LIMIT)
                .addSnapshotListener((documents, problem) -> {
                    if (documents == null) {
                        return;
                    }
                    Map<String, String> names = new HashMap<>();
                    for (DocumentSnapshot spot : documents) {
                        names.put(SpotKeys.build(SpotSource.COMMUNITY, spot.getId()),
                                spot.getString("name"));
                    }
                    onSpots.accept(names);
                });
    }

    /** For a spot that does not exist yet. Reuse it when trying again, to avoid duplicates. */
    @NonNull
    public String newSpotId() {
        return firestore.collection("spots").document().getId();
    }

    /**
     * The name of an active community spot within 50 m with a similar name, or null. Also null if
     * this cannot be checked: the warning is a help, not a barrier.
     */
    @NonNull
    public Task<String> findSimilarSpot(@NonNull String ownSpotId, @NonNull SpotDraft draft) {
        return queryCommunity(draft.latitude, DUPLICATE_RADIUS_METRES).continueWith(task -> {
            if (!task.isSuccessful()) {
                Log.w(TAG, "Duplicates not checked", task.getException());
                return null;
            }
            return similarName(nearby(task.getResult(), draft.latitude, draft.longitude),
                    ownSpotId, draft.name);
        });
    }

    @VisibleForTesting
    @Nullable
    static String similarName(@NonNull List<CommunitySpot> closestFirst, @NonNull String ownSpotId,
            @NonNull String name) {
        for (CommunitySpot found : closestFirst) {
            if (found.distanceMetres <= DUPLICATE_RADIUS_METRES && !found.id.equals(ownSpotId)
                    && SpotNames.areSimilar(found.spot.getName(), name)) {
                return found.spot.getName();
            }
        }
        return null;
    }

    /**
     * Creates the spot, or updates it if this ID already exists. The spot and its photo are saved
     * in one transaction: both or neither. A transaction also fails without internet instead of
     * publishing later.
     */
    @NonNull
    public Task<Void> saveSpot(@NonNull String spotId, @NonNull String uid,
            @NonNull SpotDraft draft, @NonNull PhotoChange photo) {
        DocumentReference spot = firestore.collection("spots").document(spotId);
        DocumentReference photoDocument = firestore.document(Photo.spotPath(spotId));
        return firestore.runTransaction(transaction -> {
            DocumentSnapshot before = transaction.get(spot);
            boolean hadPhoto = Boolean.TRUE.equals(before.getBoolean("hasPhoto"));
            Map<String, Object> fields = fields(draft, photo.hasPhotoAfter(hadPhoto));
            if (before.exists()) {
                transaction.update(spot, fields);
            } else {
                fields.put("ownerId", uid);
                fields.put("status", SpotStatus.ACTIVE.name());
                fields.put("createdAt", FieldValue.serverTimestamp());
                transaction.set(spot, fields);
            }
            PhotoRepository.apply(transaction, photoDocument, uid, photo, hadPhoto);
            return null;
        });
    }

    /** Hides the spot for good and deletes its photo. Reviews, points and check-ins stay. */
    @NonNull
    public Task<Void> deleteSpot(@NonNull String spotId, @NonNull String uid) {
        DocumentReference spot = firestore.collection("spots").document(spotId);
        DocumentReference photoDocument = firestore.document(Photo.spotPath(spotId));
        return firestore.runTransaction(transaction -> {
            boolean hadPhoto =
                    Boolean.TRUE.equals(transaction.get(spot).getBoolean("hasPhoto"));
            transaction.update(spot, "status", SpotStatus.DELETED.name(), "hasPhoto", false,
                    "updatedAt", FieldValue.serverTimestamp());
            PhotoRepository.apply(transaction, photoDocument, uid, PhotoChange.REMOVE, hadPhoto);
            return null;
        });
    }

    @VisibleForTesting
    static Map<String, Object> fields(@NonNull SpotDraft draft, boolean hasPhoto) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("name", draft.name);
        fields.put("description", draft.description);
        fields.put("location", new GeoPoint(draft.latitude, draft.longitude));
        fields.put("priceMinSen", draft.priceMinSen);
        fields.put("priceMaxSen", draft.priceMaxSen);
        fields.put("halalStatus", draft.halalStatus.name());
        fields.put("halalSource",
                draft.halalStatus == HalalStatus.UNKNOWN ? null : HALAL_SOURCE_USER_REPORTED);
        fields.put("hasPhoto", hasPhoto);
        fields.put("updatedAt", FieldValue.serverTimestamp());
        return fields;
    }

    private static SpotItem communityItem(String spotKey, Task<DocumentSnapshot> task)
            throws Exception {
        if (!task.isSuccessful()) {
            // The rules refuse to show deleted spots.
            throw isPermissionDenied(task.getException())
                    ? new SpotUnavailableException() : task.getException();
        }
        Spot spot = task.getResult().toObject(Spot.class);
        if (spot == null || spot.getLocation() == null || spot.getStatus() != SpotStatus.ACTIVE) {
            throw new SpotUnavailableException();
        }
        return SpotItem.fromCommunity(spotKey, spot, null, Double.NaN);
    }

    private static SpotItem placeItem(String spotKey, Task<Place> task) throws Exception {
        if (!task.isSuccessful()) {
            Exception problem = task.getException();
            throw problem instanceof PlacesException && ((PlacesException) problem).reason
                    == PlacesException.Reason.NOT_FOUND ? new SpotUnavailableException() : problem;
        }
        return SpotItem.fromGeoapify(spotKey, task.getResult(), null, Double.NaN);
    }

    private static boolean isPermissionDenied(@Nullable Exception problem) {
        return problem instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) problem).getCode()
                == FirebaseFirestoreException.Code.PERMISSION_DENIED;
    }

    private Task<NearbyResult> addMeta(List<CommunitySpot> community, List<Place> foundPlaces,
            double latitude, double longitude, double radiusMetres,
            @Nullable PlacesException.Reason placesProblem,
            long fetchedAt, boolean communityProblem) {
        List<String> keys = SpotMerger.keys(community, foundPlaces);
        List<Task<QuerySnapshot>> batches = new ArrayList<>();
        for (int start = 0; start < keys.size(); start += META_BATCH) {
            batches.add(firestore.collection("spotMeta").whereIn(FieldPath.documentId(),
                    keys.subList(start, Math.min(start + META_BATCH, keys.size()))).get());
        }
        return Tasks.whenAllComplete(batches).continueWith(ignored -> {
            Map<String, SpotMeta> metaByKey = new HashMap<>();
            boolean problem = communityProblem;
            for (Task<QuerySnapshot> batch : batches) {
                if (!batch.isSuccessful()) {
                    problem = true;
                    Log.w(TAG, "Ratings not loaded", batch.getException());
                    continue;
                }
                for (DocumentSnapshot document : batch.getResult()) {
                    metaByKey.put(document.getId(), document.toObject(SpotMeta.class));
                }
            }
            return new NearbyResult(SpotMerger.merge(community, foundPlaces, metaByKey, latitude,
                    longitude, radiusMetres), placesProblem, fetchedAt, problem);
        });
    }

    /**
     * Active community spots in a horizontal band around the position. Firestore compares latitude
     * before longitude, so it can only limit the latitude; nearby() does the rest. Needs the index
     * in firestore.indexes.json.
     */
    @NonNull
    Task<QuerySnapshot> queryCommunity(double latitude, double radiusMetres) {
        double margin = DistanceUtils.metresToLatitudeDegrees(radiusMetres);
        return firestore.collection("spots")
                .whereEqualTo("status", SpotStatus.ACTIVE.name())
                .whereGreaterThanOrEqualTo("location",
                        new GeoPoint(Math.max(-90, latitude - margin), -180))
                .whereLessThanOrEqualTo("location",
                        new GeoPoint(Math.min(90, latitude + margin), 180))
                .get();
    }

    /** Keeps the spots within 3 km, closest first. */
    @NonNull
    static List<CommunitySpot> nearby(@NonNull Iterable<? extends DocumentSnapshot> documents,
            double latitude, double longitude) {
        return nearby(documents, latitude, longitude, DistanceUtils.NEARBY_RADIUS_METRES);
    }

    @NonNull
    static List<CommunitySpot> nearby(@NonNull Iterable<? extends DocumentSnapshot> documents,
            double latitude, double longitude, double radiusMetres) {
        List<CommunitySpot> spots = new ArrayList<>();
        for (DocumentSnapshot document : documents) {
            Spot spot = document.toObject(Spot.class);
            if (spot != null && spot.getLocation() != null) {
                addIfNearby(spots, document.getId(), spot, latitude, longitude, radiusMetres);
            }
        }
        Collections.sort(spots, (a, b) -> Double.compare(a.distanceMetres, b.distanceMetres));
        return spots;
    }

    @VisibleForTesting
    static void addIfNearby(@NonNull List<CommunitySpot> spots, @NonNull String id,
            @NonNull Spot spot, double latitude, double longitude) {
        addIfNearby(spots, id, spot, latitude, longitude, DistanceUtils.NEARBY_RADIUS_METRES);
    }

    static void addIfNearby(@NonNull List<CommunitySpot> spots, @NonNull String id,
            @NonNull Spot spot, double latitude, double longitude, double radiusMetres) {
        double distance = DistanceUtils.distanceMetres(latitude, longitude,
                spot.getLocation().getLatitude(), spot.getLocation().getLongitude());
        if (distance <= radiusMetres) {
            spots.add(new CommunitySpot(id, spot, distance));
        }
    }
}
