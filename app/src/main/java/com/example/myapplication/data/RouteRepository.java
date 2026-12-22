package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;

import com.example.myapplication.model.Route;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

import org.json.JSONException;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** Asks Geoapify for a path. Each request costs 1 of the 3,000 free credits per day. */
public class RouteRepository {

    private static final Executor EXECUTOR = Executors.newSingleThreadExecutor();

    private final GeoapifyClient client;
    private final Executor executor;

    public RouteRepository() {
        this(new GeoapifyClient(), EXECUTOR);
    }

    @VisibleForTesting
    RouteRepository(@NonNull GeoapifyClient client, @NonNull Executor executor) {
        this.client = client;
        this.executor = executor;
    }

    /** Fails with a PlacesException, which also covers routing problems. */
    @NonNull
    public Task<Route> route(double fromLatitude, double fromLongitude, double toLatitude,
            double toLongitude, @NonNull Route.Mode mode) {
        return Tasks.call(executor, () -> {
            String json = client.route(fromLatitude, fromLongitude, toLatitude, toLongitude,
                    mode.apiName);
            try {
                return RouteParser.parse(json);
            } catch (JSONException e) {
                throw new PlacesException(PlacesException.Reason.BAD_ANSWER);
            }
        });
    }
}
