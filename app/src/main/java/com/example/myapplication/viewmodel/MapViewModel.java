package com.example.myapplication.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import com.example.myapplication.data.NearbyResult;
import com.example.myapplication.data.PlacesRepository;
import com.example.myapplication.data.SearchThrottle;
import com.example.myapplication.data.SpotRepository;
import com.example.myapplication.model.SearchCentre;
import com.example.myapplication.model.SpotFilter;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.service.LocationFix;
import com.example.myapplication.util.DistanceUtils;
import com.example.myapplication.util.RandomSpot;
import com.example.myapplication.util.SpotFilters;

import com.google.android.gms.maps.model.CameraPosition;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Shared by Map and Search. Belongs to the activity, so it survives switching tabs. */
public class MapViewModel extends AndroidViewModel {

    public enum LocationStatus {
        LOCATING, PRECISE, APPROXIMATE, DENIED, DENIED_PERMANENTLY, OFF, NO_FIX
    }

    /** What is known about nearby food right now. */
    public static final class Nearby {

        public final boolean loading;
        /** Null until the first search has finished. Kept while a newer search runs. */
        @Nullable
        public final NearbyResult result;

        private Nearby(boolean loading, @Nullable NearbyResult result) {
            this.loading = loading;
            this.result = result;
        }
    }

    private static final String KEY_FILTER = "filter";
    private static final String KEY_CAMERA = "camera";

    private final Random random = new Random();
    private final SpotRepository repository;
    private final SearchThrottle throttle = new SearchThrottle();
    private final MutableLiveData<Nearby> nearby = new MutableLiveData<>(new Nearby(false, null));
    private final MutableLiveData<SpotFilter> filter;
    private final MutableLiveData<Boolean> nameSearching = new MutableLiveData<>(false);
    /** Counts searches, so that a slow old search cannot replace a newer one. */
    private int searchNumber;
    /** How far around the centre the last search looked. */
    private double loadedRadius;

    private final MutableLiveData<LocationStatus> locationStatus = new MutableLiveData<>();
    private final MutableLiveData<SearchCentre> centre = new MutableLiveData<>();

    /** Ask for permission at most once per session unless the user presses the button. */
    public boolean permissionAsked;
    /** Survives Android closing the app in the background. */
    private final SavedStateHandle saved;

    public MapViewModel(@NonNull Application application, @NonNull SavedStateHandle saved) {
        super(application);
        this.saved = saved;
        filter = new MutableLiveData<>(SpotFilter.fromSaved(saved.get(KEY_FILTER)));
        repository = new SpotRepository(application);
    }

    /** Where the user left the map. Null until the map has been shown. */
    @Nullable
    public CameraPosition getCamera() {
        return saved.get(KEY_CAMERA);
    }

    public void setCamera(@NonNull CameraPosition camera) {
        saved.set(KEY_CAMERA, camera);
    }

    @NonNull
    public LiveData<LocationStatus> getLocationStatus() {
        return locationStatus;
    }

    @NonNull
    public LiveData<Nearby> getNearby() {
        return nearby;
    }

    @NonNull
    public LiveData<SpotFilter> getFilter() {
        return filter;
    }

    public void setFilter(@NonNull SpotFilter newFilter) {
        String oldQuery = filter.getValue().query;
        filter.setValue(newFilter);
        if (!newFilter.query.equals(oldQuery)) {
            searchByName(newFilter.query);
        }
        saved.set(KEY_FILTER, newFilter.toSaved());
        // A wider distance needs spots that the last search did not ask for.
        SearchCentre around = centre.getValue();
        if (around != null && loadedRadius > 0 && fetchRadius() > loadedRadius) {
            load(around, false);
        }
    }

    /**
     * A nearby search only gives the 20 closest places, so typed words are also sent to Google.
     * New places then appear on the map and in the list like the others.
     */
    private void searchByName(@NonNull String words) {
        SearchCentre around = centre.getValue();
        if (around == null || words.trim().length() < PlacesRepository.MIN_NAME_LENGTH) {
            return;
        }
        nameSearching.setValue(true);
        repository.searchByName(words, around.latitude, around.longitude, fetchRadius())
                .addOnCompleteListener(task -> {
                    nameSearching.setValue(false);
                    SearchCentre now = centre.getValue();
                    if (task.isSuccessful() && Boolean.TRUE.equals(task.getResult())
                            && now != null) {
                        load(now, false);
                    }
                });
    }

    /** True while typed words are being looked up at Google. */
    @NonNull
    public LiveData<Boolean> isNameSearching() {
        return nameSearching;
    }

    /** Never less than the usual 3 km, so that a smaller choice needs no new search. */
    private double fetchRadius() {
        return Math.max(DistanceUtils.NEARBY_RADIUS_METRES,
                filter.getValue().maxDistanceMetres);
    }

    /** The same filter and search words as Search, so typing on the map shows the matches. */
    @NonNull
    public List<SpotItem> spotsOnMap() {
        NearbyResult result = nearby.getValue().result;
        return result == null ? Collections.emptyList()
                : SpotFilters.apply(result.items, filter.getValue());
    }

    /** A random spot from the map, or null if the map shows none. */
    @Nullable
    public SpotItem surprise(@Nullable String lastKey) {
        return RandomSpot.pick(spotsOnMap(), lastKey, random);
    }

    /** Returns null if the spot is not among the nearby results. */
    @Nullable
    public SpotItem findSpot(@Nullable String spotKey) {
        NearbyResult result = nearby.getValue().result;
        if (result != null) {
            for (SpotItem item : result.items) {
                if (item.getSpotKey().equals(spotKey)) {
                    return item;
                }
            }
        }
        return null;
    }

    /** Adds the distance from the map's centre, if there is one. */
    @NonNull
    public SpotItem withDistance(@NonNull SpotItem spot) {
        SearchCentre from = centre.getValue();
        return from == null ? spot : spot.withDistance(DistanceUtils.distanceMetres(from.latitude,
                from.longitude, spot.getLatitude(), spot.getLongitude()));
    }

    @NonNull
    public LiveData<SearchCentre> getCentre() {
        return centre;
    }

    public void onLocating() {
        locationStatus.setValue(LocationStatus.LOCATING);
    }

    /** @param replacePin true if the user asked to go back to their own position */
    public void onFix(@NonNull LocationFix fix, boolean precise, boolean replacePin) {
        locationStatus.setValue(precise ? LocationStatus.PRECISE : LocationStatus.APPROXIMATE);
        SearchCentre current = centre.getValue();
        if (current == null || current.kind != SearchCentre.Kind.PIN || replacePin) {
            setCentre(new SearchCentre(fix.latitude, fix.longitude, SearchCentre.Kind.GPS));
        }
    }

    public void onLocationProblem(@NonNull LocationStatus status) {
        locationStatus.setValue(status);
        if (centre.getValue() == null) {
            setCentre(SearchCentre.CAMPUS);
        }
    }

    public void usePin(double latitude, double longitude) {
        setCentre(new SearchCentre(latitude, longitude, SearchCentre.Kind.PIN));
    }

    private void setCentre(@NonNull SearchCentre newCentre) {
        centre.setValue(newCentre);
        if (throttle.maySearch(newCentre.latitude, newCentre.longitude, false)) {
            search(newCentre, false);
        } else {
            NearbyResult result = nearby.getValue().result;
            if (result != null) {
                nearby.setValue(new Nearby(nearby.getValue().loading, measuredFrom(result)));
            }
        }
    }

    /** Searches again because the user asked for it. */
    public void refresh() {
        if (centre.getValue() != null && !nearby.getValue().loading) {
            search(centre.getValue(), true);
        }
    }

    /** Shows a saved or deleted spot without asking Geoapify again. */
    public void reloadCommunity() {
        if (centre.getValue() != null) {
            load(centre.getValue(), false);
        }
    }

    private void search(SearchCentre around, boolean refresh) {
        throttle.onSearch(around.latitude, around.longitude);
        load(around, refresh);
    }

    private void load(SearchCentre around, boolean refresh) {
        int number = ++searchNumber;
        double radius = fetchRadius();
        loadedRadius = radius;
        nearby.setValue(new Nearby(true, nearby.getValue().result));
        repository.loadNearby(around.latitude, around.longitude, radius, refresh)
                .addOnSuccessListener(result -> {
                    if (number == searchNumber) {
                        nearby.setValue(new Nearby(false, measuredFrom(result)));
                    }
                });
    }

    /** The user can walk up to 500 m before a new search, so distances are updated in between. */
    private NearbyResult measuredFrom(NearbyResult result) {
        List<SpotItem> items = new ArrayList<>();
        for (SpotItem item : result.items) {
            items.add(withDistance(item));
        }
        return new NearbyResult(items, result.placesProblem, result.placesFetchedAt,
                result.communityProblem);
    }
}
