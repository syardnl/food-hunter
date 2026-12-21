package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;

import com.example.myapplication.model.Spot;
import com.example.myapplication.model.SpotStatus;
import com.example.myapplication.util.DistanceUtils;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Loads food spots. */
public class SpotRepository {

    private final FirebaseFirestore firestore;

    public SpotRepository() {
        this(FirebaseFirestore.getInstance());
    }

    @VisibleForTesting
    SpotRepository(@NonNull FirebaseFirestore firestore) {
        this.firestore = firestore;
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
