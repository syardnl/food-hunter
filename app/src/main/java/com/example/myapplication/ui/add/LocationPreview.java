package com.example.myapplication.ui.add;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.ui.MapStyles;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.MapView;
import com.google.android.gms.maps.model.LatLng;

/** A still map of the chosen place, drawn by a Google map in lite mode. */
final class LocationPreview {

    private static final float ZOOM = 16;

    private final MapView view;
    @Nullable
    private GoogleMap map;
    @Nullable
    private LatLng pending;
    private boolean destroyed;

    /** The view must be a MapView with app:liteMode="true". */
    LocationPreview(@NonNull MapView view) {
        this.view = view;
        view.onCreate(null);
        view.onResume();
        view.getMapAsync(ready -> {
            if (destroyed) {
                return;
            }
            map = ready;
            MapStyles.setUp(view.getContext(), ready);
            // A tap on a lite map would otherwise open the Google Maps app.
            ready.setOnMapClickListener(point -> { });
            ready.setOnMarkerClickListener(marker -> true);
            if (pending != null) {
                show(pending.latitude, pending.longitude);
            }
        });
    }

    void show(double latitude, double longitude) {
        if (map == null) {
            pending = new LatLng(latitude, longitude);
            return;
        }
        map.moveCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(latitude, longitude), ZOOM));
    }

    /** Call this from onDestroyView. */
    void cancel() {
        if (!destroyed) {
            destroyed = true;
            view.onPause();
            view.onDestroy();
        }
    }
}
