package com.example.myapplication.data;

import androidx.annotation.NonNull;

import com.example.myapplication.model.Place;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotMeta;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.util.DistanceUtils;
import com.example.myapplication.util.SpotKeys;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Turns community spots and Geoapify places into one list without duplicates. */
final class SpotMerger {

    private SpotMerger() {
    }

    /** The keys whose spotMeta documents are needed for merge(). */
    @NonNull
    static List<String> keys(@NonNull List<CommunitySpot> community,
            @NonNull List<Place> places) {
        List<String> keys = new ArrayList<>();
        for (SpotItem item : merge(community, places, Collections.emptyMap(), 0, 0,
                Double.MAX_VALUE)) {
            keys.add(item.getSpotKey());
        }
        return keys;
    }

    /** Closest first. Places further than 3 km away are left out: they come from an old search. */
    @NonNull
    static List<SpotItem> merge(@NonNull List<CommunitySpot> community,
            @NonNull List<Place> places, @NonNull Map<String, SpotMeta> metaByKey,
            double latitude, double longitude) {
        return merge(community, places, metaByKey, latitude, longitude,
                DistanceUtils.NEARBY_RADIUS_METRES);
    }

    @NonNull
    static List<SpotItem> merge(@NonNull List<CommunitySpot> community,
            @NonNull List<Place> places, @NonNull Map<String, SpotMeta> metaByKey,
            double latitude, double longitude, double maxDistance) {
        Map<String, Place> placesById = new LinkedHashMap<>();
        for (Place place : places) {
            placesById.put(place.id, place);
        }
        List<SpotItem> items = new ArrayList<>();
        Set<String> linkedPlaces = new HashSet<>();
        for (CommunitySpot found : community) {
            String key = SpotKeys.build(SpotSource.COMMUNITY, found.id);
            SpotItem item = SpotItem.fromCommunity(key, found.spot, metaByKey.get(key),
                    found.distanceMetres);
            Place linked = placesById.get(found.spot.getLinkedGeoapifyPlaceId());
            if (linked != null) {
                item = item.withListing(linked, distance(linked, latitude, longitude));
                linkedPlaces.add(linked.id);
            }
            items.add(item);
        }
        for (Place place : placesById.values()) {
            double distance = distance(place, latitude, longitude);
            if (linkedPlaces.contains(place.id) || distance > maxDistance) {
                continue;
            }
            String key;
            try {
                key = SpotKeys.build(SpotSource.GEOAPIFY, place.id);
            } catch (IllegalArgumentException e) {
                continue; // Without a valid key it cannot be opened, saved or shared.
            }
            items.add(SpotItem.fromGeoapify(key, place, metaByKey.get(key), distance));
        }
        Collections.sort(items,
                (a, b) -> Double.compare(a.getDistanceMetres(), b.getDistanceMetres()));
        return items;
    }

    private static double distance(Place place, double latitude, double longitude) {
        return DistanceUtils.distanceMetres(latitude, longitude, place.latitude,
                place.longitude);
    }
}
