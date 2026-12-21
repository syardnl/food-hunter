package com.example.myapplication.ui.map;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.myapplication.R;
import com.example.myapplication.model.SearchCentre;
import com.example.myapplication.util.DistanceUtils;

import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.Style;
import org.maplibre.android.style.layers.CircleLayer;
import org.maplibre.android.style.layers.FillLayer;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.PropertyFactory;
import org.maplibre.android.style.sources.GeoJsonSource;
import org.maplibre.geojson.Point;
import org.maplibre.turf.TurfConstants;
import org.maplibre.turf.TurfTransformation;

/** Draws Food Hunter's data on the map. Call everything on the main thread. */
final class SpotMapController {

    private static final String STYLE_URL = "https://tiles.openfreemap.org/styles/liberty";
    private static final double START_ZOOM = 13.5;
    private static final int CIRCLE_STEPS = 64;

    private static final String SOURCE_AREA = "fh-area";
    private static final String SOURCE_CENTRE = "fh-centre";

    private final Context context;
    private final MapLibreMap map;
    /** Null until the background map has loaded. */
    @Nullable
    private Style style;
    @Nullable
    private SearchCentre centre;

    SpotMapController(@NonNull Context context, @NonNull MapLibreMap map,
            @Nullable CameraPosition lastCamera) {
        this.context = context;
        this.map = map;
        // The app shows its own credits line, which also names Geoapify.
        map.getUiSettings().setAttributionEnabled(false);
        map.getUiSettings().setLogoEnabled(false);
        map.getUiSettings().setRotateGesturesEnabled(false);
        map.getUiSettings().setTiltGesturesEnabled(false);
        map.setCameraPosition(lastCamera != null ? lastCamera : new CameraPosition.Builder()
                .target(toLatLng(SearchCentre.CAMPUS))
                .zoom(START_ZOOM)
                .build());
        loadStyle();
    }

    boolean isStyleLoaded() {
        return style != null;
    }

    void loadStyle() {
        map.setStyle(new Style.Builder().fromUri(STYLE_URL), loaded -> {
            style = loaded;
            addAreaLayers(loaded);
            if (centre != null) {
                drawCentre(centre);
            }
        });
    }

    void setCentre(@NonNull SearchCentre newCentre) {
        centre = newCentre;
        drawCentre(newCentre);
    }

    void moveTo(@NonNull SearchCentre target) {
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(toLatLng(target), START_ZOOM));
    }

    @NonNull
    CameraPosition getCamera() {
        return map.getCameraPosition();
    }

    private void addAreaLayers(Style style) {
        int pandan = ContextCompat.getColor(context, R.color.pandan);
        style.addSource(new GeoJsonSource(SOURCE_AREA));
        style.addSource(new GeoJsonSource(SOURCE_CENTRE));
        style.addLayer(new FillLayer("fh-area-fill", SOURCE_AREA).withProperties(
                PropertyFactory.fillColor(
                        ContextCompat.getColor(context, R.color.search_area_fill))));
        style.addLayer(new LineLayer("fh-area-line", SOURCE_AREA).withProperties(
                PropertyFactory.lineColor(pandan),
                PropertyFactory.lineWidth(2f)));
        style.addLayer(new CircleLayer("fh-centre-dot", SOURCE_CENTRE).withProperties(
                PropertyFactory.circleColor(ContextCompat.getColor(context, R.color.dark_green)),
                PropertyFactory.circleRadius(8f),
                PropertyFactory.circleStrokeColor(ContextCompat.getColor(context, R.color.white)),
                PropertyFactory.circleStrokeWidth(3f)));
    }

    private void drawCentre(SearchCentre centre) {
        if (style == null) {
            return;
        }
        Point point = Point.fromLngLat(centre.longitude, centre.latitude);
        ((GeoJsonSource) style.getSource(SOURCE_CENTRE)).setGeoJson(point);
        ((GeoJsonSource) style.getSource(SOURCE_AREA)).setGeoJson(TurfTransformation.circle(point,
                DistanceUtils.NEARBY_RADIUS_METRES, CIRCLE_STEPS, TurfConstants.UNIT_METERS));
    }

    private static LatLng toLatLng(SearchCentre centre) {
        return new LatLng(centre.latitude, centre.longitude);
    }
}
