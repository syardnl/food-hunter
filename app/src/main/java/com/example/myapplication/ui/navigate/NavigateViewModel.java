package com.example.myapplication.ui.navigate;

import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.myapplication.data.PlacesException;
import com.example.myapplication.data.RouteRepository;
import com.example.myapplication.model.Route;
import com.example.myapplication.service.LocationFix;
import com.example.myapplication.util.RouteProgress;

/** Keeps the route and the trip while the screen turns. */
public class NavigateViewModel extends ViewModel {

    /** What the screen shows. */
    public static final class State {

        public final boolean loading;
        @Nullable
        public final Route route;
        @Nullable
        public final RouteProgress progress;
        /** Why the last route request failed, or null. */
        @Nullable
        public final PlacesException.Reason problem;
        public final boolean arrived;

        State(boolean loading, @Nullable Route route, @Nullable RouteProgress progress,
                @Nullable PlacesException.Reason problem, boolean arrived) {
            this.loading = loading;
            this.route = route;
            this.progress = progress;
            this.problem = problem;
            this.arrived = arrived;
        }
    }

    /** A new path is planned at most this often when the user leaves the old one. */
    private static final long REROUTE_PAUSE_MILLIS = 20_000;
    /** Two fixes in a row must be off the path, so one GPS jump does not cost a request. */
    private static final int OFF_ROUTE_FIXES = 2;

    private final RouteRepository repository = new RouteRepository();
    private final MutableLiveData<State> state =
            new MutableLiveData<>(new State(false, null, null, null, false));
    private final MutableLiveData<LocationFix> position = new MutableLiveData<>();

    private double destinationLatitude;
    private double destinationLongitude;
    private boolean destinationSet;
    @Nullable
    private Route.Mode mode;
    private int requestNumber;
    private long lastRequestAt;
    private int offRouteCount;
    /** The arrival buzz and message happen once, also if the screen turns. */
    public boolean arrivalShown;
    /** The location question is asked at most once by itself. */
    public boolean permissionAsked;

    @NonNull
    public LiveData<State> getState() {
        return state;
    }

    @NonNull
    public LiveData<LocationFix> getPosition() {
        return position;
    }

    @Nullable
    public Route.Mode getMode() {
        return mode;
    }

    public void setDestination(double latitude, double longitude) {
        if (!destinationSet) {
            destinationLatitude = latitude;
            destinationLongitude = longitude;
            destinationSet = true;
        }
    }

    /** Plans the path again for another way of travelling. */
    public void setMode(@NonNull Route.Mode newMode) {
        if (newMode == mode) {
            return;
        }
        mode = newMode;
        LocationFix fix = position.getValue();
        if (fix != null) {
            request(fix);
        }
    }

    public void retry() {
        LocationFix fix = position.getValue();
        if (fix != null) {
            request(fix);
        }
    }

    public void onFix(@NonNull LocationFix fix) {
        position.setValue(fix);
        State current = state.getValue();
        if (current.arrived) {
            return;
        }
        if (current.route == null) {
            if (!current.loading && current.problem == null && mode != null) {
                request(fix);
            }
            return;
        }
        RouteProgress previous = current.progress;
        RouteProgress progress = RouteProgress.of(current.route, fix.latitude, fix.longitude,
                fix.accuracyMetres, previous == null ? 0 : previous.segment);
        state.setValue(new State(current.loading, current.route, progress, null,
                progress.arrived));
        offRouteCount = progress.isOffRoute() ? offRouteCount + 1 : 0;
        if (offRouteCount >= OFF_ROUTE_FIXES && !current.loading
                && SystemClock.elapsedRealtime() - lastRequestAt > REROUTE_PAUSE_MILLIS) {
            offRouteCount = 0;
            request(fix);
        }
    }

    private void request(@NonNull LocationFix from) {
        if (mode == null || !destinationSet) {
            return;
        }
        int number = ++requestNumber;
        lastRequestAt = SystemClock.elapsedRealtime();
        State current = state.getValue();
        state.setValue(new State(true, current.route, current.progress, null, false));
        repository.route(from.latitude, from.longitude, destinationLatitude,
                        destinationLongitude, mode)
                .addOnSuccessListener(route -> {
                    if (number != requestNumber) {
                        return;
                    }
                    LocationFix now = position.getValue();
                    RouteProgress progress = now == null ? null : RouteProgress.of(route,
                            now.latitude, now.longitude, now.accuracyMetres, 0);
                    state.setValue(new State(false, route, progress, null,
                            progress != null && progress.arrived));
                })
                .addOnFailureListener(e -> {
                    if (number != requestNumber) {
                        return;
                    }
                    PlacesException.Reason reason = e instanceof PlacesException
                            ? ((PlacesException) e).reason : PlacesException.Reason.NETWORK;
                    State old = state.getValue();
                    // An old path is still useful if a new one could not be planned.
                    state.setValue(new State(false, old.route, old.progress, reason, false));
                });
    }
}
