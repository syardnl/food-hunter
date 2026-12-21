package com.example.myapplication.data;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.example.myapplication.model.Place;
import com.example.myapplication.model.Spot;
import com.example.myapplication.model.SpotMeta;
import com.example.myapplication.model.SpotStatus;
import com.example.myapplication.util.DistanceUtils;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Loads food spots. */
public class SpotRepository {

    private static final String TAG = "SpotRepository";
    /** Firestore accepts at most 30 values in one "in" query. */
    private static final int META_BATCH = 30;

    private final FirebaseFirestore firestore;
    private final PlacesRepository places;

    public SpotRepository(@NonNull Context context) {
        this(FirebaseFirestore.getInstance(), PlacesRepository.getInstance(context));
    }

    @VisibleForTesting
    SpotRepository(@NonNull FirebaseFirestore firestore, @Nullable PlacesRepository places) {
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
        Task<PlacesResult> placesTask = places.searchNearby(latitude, longitude, refresh);
        Task<QuerySnapshot> communityTask = queryCommunity(latitude);
        return Tasks.whenAllComplete(placesTask, communityTask).continueWithTask(ignored -> {
            List<Place> foundPlaces = Collections.emptyList();
            PlacesException.Reason placesProblem = PlacesException.Reason.BAD_ANSWER;
            long fetchedAt = 0;
            if (placesTask.isSuccessful()) {
                PlacesResult result = placesTask.getResult();
                foundPlaces = result.places;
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
                community = nearby(communityTask.getResult(), latitude, longitude);
                communityProblem = communityTask.getResult().getMetadata().isFromCache();
            }
            return addMeta(community, foundPlaces, latitude, longitude, placesProblem, fetchedAt,
                    communityProblem);
        });
    }

    private Task<NearbyResult> addMeta(List<CommunitySpot> community, List<Place> foundPlaces,
            double latitude, double longitude, @Nullable PlacesException.Reason placesProblem,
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
                    longitude), placesProblem, fetchedAt, problem);
        });
    }

    /**
     * Active community spots in a 6 km high band around the position. Firestore compares latitude
     * before longitude, so it can only limit the latitude; nearby() does the rest. Needs the index
     * in firestore.indexes.json.
     */
    @NonNull
    Task<QuerySnapshot> queryCommunity(double latitude) {
        double margin = DistanceUtils.metresToLatitudeDegrees(DistanceUtils.NEARBY_RADIUS_METRES);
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
        List<CommunitySpot> spots = new ArrayList<>();
        for (DocumentSnapshot document : documents) {
            Spot spot = document.toObject(Spot.class);
            if (spot != null && spot.getLocation() != null) {
                addIfNearby(spots, document.getId(), spot, latitude, longitude);
            }
        }
        Collections.sort(spots, (a, b) -> Double.compare(a.distanceMetres, b.distanceMetres));
        return spots;
    }

    @VisibleForTesting
    static void addIfNearby(@NonNull List<CommunitySpot> spots, @NonNull String id,
            @NonNull Spot spot, double latitude, double longitude) {
        double distance = DistanceUtils.distanceMetres(latitude, longitude,
                spot.getLocation().getLatitude(), spot.getLocation().getLongitude());
        if (distance <= DistanceUtils.NEARBY_RADIUS_METRES) {
            spots.add(new CommunitySpot(id, spot, distance));
        }
    }
}
