package com.example.myapplication.service;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.location.LocationManager;
import android.os.Looper;
import android.os.SystemClock;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.location.LocationManagerCompat;

import com.example.myapplication.util.PermissionHelper;
import com.google.android.gms.location.CurrentLocationRequest;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.util.function.Consumer;

/** Reads the phone's position. Call it on the main thread; results arrive there too. */
@SuppressLint("MissingPermission") // Every request checks problem() first.
public class LocationProvider {

    public enum Problem {
        NO_PERMISSION,
        LOCATION_OFF,
        /** No fix, or none that is fresh enough, within the time limit. */
        NO_FIX
    }

    public interface FixCallback {

        void onFix(@NonNull LocationFix fix);

        void onProblem(@NonNull Problem problem);
    }

    private static final long TIMEOUT_MILLIS = 15_000;
    private static final long UPDATE_INTERVAL_MILLIS = 10_000;
    private static final float UPDATE_DISTANCE_METRES = 10;
    /** While navigating, the arrow must keep up with a walking or riding user. */
    private static final long NAVIGATION_INTERVAL_MILLIS = 2_000;
    private static final float NAVIGATION_DISTANCE_METRES = 3;

    private final Context context;
    private final FusedLocationProviderClient client;
    @Nullable
    private LocationCallback updates;

    public LocationProvider(@NonNull Context context) {
        this.context = context.getApplicationContext();
        client = LocationServices.getFusedLocationProviderClient(this.context);
    }

    /** Gets one accurate fix that is at most 60 seconds old. */
    public void getFreshFix(@NonNull FixCallback callback) {
        Problem problem = problem();
        if (problem != null) {
            callback.onProblem(problem);
            return;
        }
        CurrentLocationRequest request = new CurrentLocationRequest.Builder()
                .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                .setDurationMillis(TIMEOUT_MILLIS)
                .setMaxUpdateAgeMillis(LocationFix.MAX_AGE_MILLIS)
                .build();
        client.getCurrentLocation(request, null)
                .addOnSuccessListener(location -> {
                    if (location != null && isFresh(location)) {
                        callback.onFix(new LocationFix(location));
                    } else {
                        callback.onProblem(Problem.NO_FIX);
                    }
                })
                .addOnFailureListener(e -> callback.onProblem(Problem.NO_FIX));
    }

    /** Call from onResume. Does nothing if location is not available. */
    public void startUpdates(@NonNull Consumer<LocationFix> onFix) {
        startUpdates(onFix, false);
    }

    /** @param navigation frequent GPS updates, which use more battery */
    public void startUpdates(@NonNull Consumer<LocationFix> onFix, boolean navigation) {
        stopUpdates();
        if (problem() != null) {
            return;
        }
        updates = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult result) {
                Location location = result.getLastLocation();
                if (location != null && isFresh(location)) {
                    onFix.accept(new LocationFix(location));
                }
            }
        };
        LocationRequest request = navigation
                ? new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY,
                        NAVIGATION_INTERVAL_MILLIS)
                        .setMinUpdateDistanceMeters(NAVIGATION_DISTANCE_METRES)
                        .build()
                : new LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                        UPDATE_INTERVAL_MILLIS)
                        .setMinUpdateDistanceMeters(UPDATE_DISTANCE_METRES)
                        .build();
        client.requestLocationUpdates(request, updates, Looper.getMainLooper());
    }

    /** Call from onPause. */
    public void stopUpdates() {
        if (updates != null) {
            client.removeLocationUpdates(updates);
            updates = null;
        }
    }

    @Nullable
    private Problem problem() {
        if (PermissionHelper.currentAccess(context) == PermissionHelper.LocationAccess.DENIED) {
            return Problem.NO_PERMISSION;
        }
        LocationManager manager =
                (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        return LocationManagerCompat.isLocationEnabled(manager) ? null : Problem.LOCATION_OFF;
    }

    private static boolean isFresh(Location location) {
        return LocationFix.isFresh(location.getElapsedRealtimeNanos(),
                SystemClock.elapsedRealtimeNanos());
    }
}
