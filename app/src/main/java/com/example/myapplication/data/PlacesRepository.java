package com.example.myapplication.data;

import android.content.Context;
import android.util.Log;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.annotation.WorkerThread;

import com.example.myapplication.model.Place;
import com.example.myapplication.util.DistanceUtils;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

import org.json.JSONException;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * Finds existing food places with Geoapify. There is one instance per app process, so its request
 * limits hold for the whole session. Failed tasks carry a PlacesException.
 */
public class PlacesRepository {

    private static final String TAG = "PlacesRepository";
    private static final long DETAILS_MAX_AGE_MILLIS = TimeUnit.DAYS.toMillis(7);

    @Nullable
    private static PlacesRepository instance;

    private final GeoapifyClient client;
    private final PlacesCache cache;
    private final Executor executor;
    private final SearchThrottle throttle = new SearchThrottle();
    /** The radius of the last nearby search. */
    private double lastRadiusMetres;
    @Nullable
    private Task<PlacesResult> lastSearch;

    @MainThread
    @NonNull
    public static PlacesRepository getInstance(@NonNull Context context) {
        if (instance == null) {
            instance = new PlacesRepository(new GeoapifyClient(),
                    new PlacesCache(context.getApplicationContext().getCacheDir()),
                    Executors.newSingleThreadExecutor());
        }
        return instance;
    }

    @VisibleForTesting
    PlacesRepository(@NonNull GeoapifyClient client, @NonNull PlacesCache cache,
            @NonNull Executor executor) {
        this.client = client;
        this.cache = cache;
        this.executor = executor;
    }

    /**
     * Restaurants, fast food, cafes and food courts within 3 km, closest first, at most 50. Asks
     * Geoapify only when SearchThrottle allows it and otherwise repeats the last answer. If the
     * search fails, the result is the last saved answer with its problem set. That answer can be
     * about another area, so check the distances.
     *
     * @param refresh true if the user asked for new results
     */
    @MainThread
    @NonNull
    public Task<PlacesResult> searchNearby(double latitude, double longitude, boolean refresh) {
        return searchNearby(latitude, longitude, DistanceUtils.NEARBY_RADIUS_METRES, refresh);
    }

    /** Also asks again when the radius is wider than in the last search. */
    @MainThread
    @NonNull
    public Task<PlacesResult> searchNearby(double latitude, double longitude,
            double radiusMetres, boolean refresh) {
        boolean wider = radiusMetres > lastRadiusMetres;
        // Refreshing during a search for the same area waits for that search.
        boolean running = lastSearch != null && !lastSearch.isComplete()
                && !throttle.hasMoved(latitude, longitude) && !wider;
        if (lastSearch == null || (!running
                && (wider || throttle.maySearch(latitude, longitude, refresh)))) {
            throttle.onSearch(latitude, longitude);
            lastRadiusMetres = radiusMetres;
            lastSearch = Tasks.call(executor, () -> search(latitude, longitude, radiusMetres));
        }
        return lastSearch;
    }

    /**
     * Full details of one place. Places from the last nearby search already have them, so only an
     * unknown place, for example an old favourite or a scanned QR code, costs a request. The answer
     * is then reused for a week, and for longer if Geoapify cannot be reached.
     */
    @MainThread
    @NonNull
    public Task<Place> fetchDetails(@NonNull String placeId) {
        if (lastSearch != null && lastSearch.isSuccessful()) {
            for (Place place : lastSearch.getResult().places) {
                if (place.id.equals(placeId)) {
                    return Tasks.forResult(place);
                }
            }
        }
        return Tasks.call(executor, () -> {
            Place saved = cache.loadDetails(placeId, DETAILS_MAX_AGE_MILLIS);
            return saved != null ? saved : requestDetails(placeId);
        });
    }

    @WorkerThread
    private Place requestDetails(String placeId) throws PlacesException {
        try {
            String answer = client.details(placeId);
            List<Place> places = parse(answer);
            if (places.isEmpty()) {
                throw new PlacesException(PlacesException.Reason.NOT_FOUND);
            }
            cache.saveDetails(placeId, answer);
            Log.i(TAG, "Geoapify details request");
            return places.get(0);
        } catch (PlacesException e) {
            Place old = e.reason == PlacesException.Reason.NOT_FOUND ? null
                    : cache.loadDetails(placeId, Long.MAX_VALUE);
            if (old != null) {
                return old;
            }
            throw e;
        }
    }

    @WorkerThread
    private PlacesResult search(double latitude, double longitude, double radiusMetres)
            throws PlacesException {
        try {
            String answer = client.nearby(latitude, longitude, radiusMetres);
            List<Place> places = parse(answer);
            long now = System.currentTimeMillis();
            cache.save(answer, now);
            Log.i(TAG, "Geoapify nearby search: " + places.size() + " places");
            return new PlacesResult(places, now, null);
        } catch (PlacesException e) {
            Log.w(TAG, "Geoapify nearby search failed: " + e.reason);
            PlacesResult saved = cache.load(e.reason);
            if (saved != null) {
                return saved;
            }
            throw e;
        }
    }

    private static List<Place> parse(String json) throws PlacesException {
        try {
            return PlacesParser.parse(json);
        } catch (JSONException e) {
            throw new PlacesException(PlacesException.Reason.BAD_ANSWER);
        }
    }
}
