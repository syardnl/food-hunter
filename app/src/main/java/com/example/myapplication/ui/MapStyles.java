package com.example.myapplication.ui;

import androidx.annotation.NonNull;

import org.maplibre.android.maps.MapLibreMap;

/** Settings shared by every map in the app. */
public final class MapStyles {

    public static final String STYLE_URL = "https://tiles.openfreemap.org/styles/liberty";

    private MapStyles() {
    }

    /** Every screen with a map shows its own credits line, which also names Geoapify. */
    public static void setUp(@NonNull MapLibreMap map) {
        map.getUiSettings().setAttributionEnabled(false);
        map.getUiSettings().setLogoEnabled(false);
        map.getUiSettings().setRotateGesturesEnabled(false);
        map.getUiSettings().setTiltGesturesEnabled(false);
    }
}
