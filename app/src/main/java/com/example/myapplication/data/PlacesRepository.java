package com.example.myapplication.data;

import androidx.annotation.NonNull;

import com.example.myapplication.model.Place;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

import org.json.JSONException;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** Finds existing food places with Geoapify. Failed tasks carry a PlacesException. */
public class PlacesRepository {

    private final GeoapifyClient client = new GeoapifyClient();
    private final Executor executor = Executors.newSingleThreadExecutor();

    /** Restaurants, fast food, cafes and food courts within 3 km, closest first, at most 50. */
    @NonNull
    public Task<List<Place>> searchNearby(double latitude, double longitude) {
        return Tasks.call(executor, () -> parse(client.nearby(latitude, longitude)));
    }

    private static List<Place> parse(String json) throws PlacesException {
        try {
            return PlacesParser.parse(json);
        } catch (JSONException e) {
            throw new PlacesException(PlacesException.Reason.BAD_ANSWER);
        }
    }
}
