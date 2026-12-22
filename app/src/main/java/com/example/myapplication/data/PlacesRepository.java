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

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Finds existing food places with Google Places. There is one instance per app process, so its
 * request limits hold for the whole session. Failed tasks carry a PlacesException.
 *
 * <p>Google's terms do not allow keeping place details on the phone, so the last answers are
 * only kept in memory while the app runs.
 */
public class PlacesRepository {

    private static final String TAG = "PlacesRepository";
    /** Places found by name, shown together with the nearby ones. */
    private static final int MAX_FOUND_BY_NAME = 60;
    /** A name search needs at least this many letters, so single letters cost nothing. */
    public static final int MIN_NAME_LENGTH = 3;
    /** Opened places remembered in memory, so opening one again costs no request. */
    private static final int MAX_REMEMBERED = 100;

    @Nullable
    private static PlacesRepository instance;

    private final GooglePlacesClient client;
    private final Executor executor;
    /** The last answer that worked, for when the network fails. */
    @Nullable
    private volatile PlacesResult lastGood;
    private final Map<String, Place> foundByName =
            new LinkedHashMap<String, Place>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Place> eldest) {
                    return size() > MAX_FOUND_BY_NAME;
                }
            };
    /** Name searches already sent, so the same words in the same area cost nothing again. */
    private final Set<String> namesAsked = new HashSet<>();
    private final Map<String, Place> remembered =
            new LinkedHashMap<String, Place>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Place> eldest) {
                    return size() > MAX_REMEMBERED;
                }
            };
    private final SearchThrottle throttle = new SearchThrottle();
    /** The radius of the last nearby search. */
    private double lastRadiusMetres;
    @Nullable
    private Task<PlacesResult> lastSearch;

    @MainThread
    @NonNull
    public static PlacesRepository getInstance(@NonNull Context context) {
        if (instance == null) {
            instance = new PlacesRepository(new GooglePlacesClient(),
                    Executors.newSingleThreadExecutor());
        }
        return instance;
    }

    @VisibleForTesting
    PlacesRepository(@NonNull GooglePlacesClient client, @NonNull Executor executor) {
        this.client = client;
        this.executor = executor;
    }

    /**
     * Restaurants, fast food, cafes and food courts within 3 km, closest first, at most 20. Asks
     * Google only when SearchThrottle allows it and otherwise repeats the last answer. If the
     * search fails, the result is the last answer of this session with its problem set. That
     * answer can be about another area, so check the distances.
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
     * is then reused while the app runs.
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
            Place saved;
            synchronized (remembered) {
                saved = remembered.get(placeId);
            }
            return saved != null ? saved : requestDetails(placeId);
        });
    }

    /**
     * Asks Google for food places with these words in their name near the point, because a
     * nearby search only gives the 20 closest places. Found places are added to every later
     * nearby result. The task's result is true if a place was new.
     */
    @MainThread
    @NonNull
    public Task<Boolean> searchByName(@NonNull String words, double latitude, double longitude,
            double radiusMetres) {
        String clean = words.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        // About 500 m steps, so walking a little does not count as a new area.
        String asked = String.format(Locale.ROOT, "%s|%.3f|%.3f|%d", clean,
                Math.round(latitude * 200) / 200.0, Math.round(longitude * 200) / 200.0,
                Math.round(radiusMetres));
        synchronized (foundByName) {
            if (clean.length() < MIN_NAME_LENGTH || !namesAsked.add(asked)) {
                return Tasks.forResult(false);
            }
        }
        return Tasks.call(executor, () -> {
            List<Place> found;
            try {
                found = PlacesParser.parseFood(
                        client.searchText(clean, latitude, longitude, radiusMetres));
            } catch (JSONException e) {
                throw new PlacesException(PlacesException.Reason.BAD_ANSWER);
            } catch (PlacesException e) {
                synchronized (foundByName) {
                    namesAsked.remove(asked); // Allow trying again later.
                }
                throw e;
            }
            boolean added = false;
            synchronized (foundByName) {
                for (Place place : found) {
                    added |= foundByName.put(place.id, place) == null;
                }
            }
            synchronized (remembered) {
                for (Place place : found) {
                    remembered.put(place.id, place);
                }
            }
            Log.i(TAG, "Google name search: " + found.size() + " food places");
            return added;
        });
    }

    /** The nearby places plus those found by name, each place once. */
    @NonNull
    public List<Place> withFoundByName(@NonNull List<Place> nearby) {
        Map<String, Place> all = new LinkedHashMap<>();
        for (Place place : nearby) {
            all.put(place.id, place);
        }
        synchronized (foundByName) {
            for (Place place : foundByName.values()) {
                if (!all.containsKey(place.id)) {
                    all.put(place.id, place);
                }
            }
        }
        return new ArrayList<>(all.values());
    }

    @WorkerThread
    private Place requestDetails(String placeId) throws PlacesException {
        List<Place> places = parse(client.details(placeId));
        if (places.isEmpty()) {
            throw new PlacesException(PlacesException.Reason.NOT_FOUND);
        }
        synchronized (remembered) {
            remembered.put(placeId, places.get(0));
        }
        Log.i(TAG, "Google place details request");
        return places.get(0);
    }

    @WorkerThread
    private PlacesResult search(double latitude, double longitude, double radiusMetres)
            throws PlacesException {
        try {
            List<Place> places = parse(client.nearby(latitude, longitude, radiusMetres));
            PlacesResult result = new PlacesResult(places, System.currentTimeMillis(), null);
            lastGood = result;
            Log.i(TAG, "Google nearby search: " + places.size() + " places");
            return result;
        } catch (PlacesException e) {
            Log.w(TAG, "Google nearby search failed: " + e.reason);
            PlacesResult saved = lastGood;
            if (saved != null) {
                return new PlacesResult(saved.places, saved.fetchedAt, e.reason);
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
