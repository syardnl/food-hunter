package com.example.myapplication.ui.map;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.PointF;
import android.graphics.RectF;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.content.ContextCompat;

import com.example.myapplication.R;
import com.example.myapplication.model.SearchCentre;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.ui.MapStyles;
import com.example.myapplication.util.DistanceUtils;

import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.geometry.LatLngBounds;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.Style;
import org.maplibre.android.style.expressions.Expression;
import org.maplibre.android.style.layers.CircleLayer;
import org.maplibre.android.style.layers.FillLayer;
import org.maplibre.android.style.layers.LineLayer;
import org.maplibre.android.style.layers.Property;
import org.maplibre.android.style.layers.PropertyFactory;
import org.maplibre.android.style.layers.SymbolLayer;
import org.maplibre.android.style.sources.GeoJsonOptions;
import org.maplibre.android.style.sources.GeoJsonSource;
import org.maplibre.android.utils.BitmapUtils;
import org.maplibre.geojson.Feature;
import org.maplibre.geojson.FeatureCollection;
import org.maplibre.geojson.Point;
import org.maplibre.turf.TurfConstants;
import org.maplibre.turf.TurfTransformation;

import java.util.ArrayList;
import java.util.List;

/** Draws Food Hunter's data on the map. Call everything on the main thread. */
final class SpotMapController {

    private static final double START_ZOOM = 13.5;
    private static final int CIRCLE_STEPS = 64;
    private static final double SPOT_ZOOM = 16;
    private static final float FIT_PADDING_DP = 64;

    private static final String SOURCE_AREA = "fh-area";
    private static final String SOURCE_CENTRE = "fh-centre";
    private static final String SOURCE_SPOTS = "fh-spots";
    private static final String LAYER_SPOTS = "fh-spots";
    private static final String LAYER_CLUSTERS = "fh-clusters";
    private static final String ICON_COMMUNITY = "fh-community";
    private static final String ICON_PLACE = "fh-place";
    private static final String PROPERTY_KEY = "key";
    private static final String PROPERTY_NAME = "name";
    private static final String PROPERTY_ICON = "icon";
    /** Added by MapLibre to features that stand for several spots. */
    private static final String PROPERTY_COUNT = "point_count";
    private static final String[] FONT = {"Noto Sans Regular"};
    private static final int CLUSTER_MAX_ZOOM = 13;
    private static final int CLUSTER_RADIUS = 40;
    private static final float TOUCH_RADIUS_DP = 20;

    interface TapListener {

        /** @param spotKey null if the user tapped beside the markers */
        void onTap(@Nullable String spotKey);
    }

    private final Context context;
    private final MapLibreMap map;
    /** Null until the background map has loaded. */
    @Nullable
    private Style style;
    @Nullable
    private SearchCentre centre;
    private FeatureCollection spots = FeatureCollection.fromFeatures(new Feature[0]);
    private double radiusMetres = DistanceUtils.NEARBY_RADIUS_METRES;

    SpotMapController(@NonNull Context context, @NonNull MapLibreMap map,
            @Nullable CameraPosition lastCamera, @NonNull TapListener tapListener) {
        this.context = context;
        this.map = map;
        MapStyles.setUp(map);
        map.setCameraPosition(lastCamera != null ? lastCamera : new CameraPosition.Builder()
                .target(toLatLng(SearchCentre.CAMPUS))
                .zoom(START_ZOOM)
                .build());
        map.addOnMapClickListener(point -> onTap(point, tapListener));
        loadStyle();
    }

    boolean isStyleLoaded() {
        return style != null;
    }

    void loadStyle() {
        map.setStyle(new Style.Builder().fromUri(MapStyles.STYLE_URL), loaded -> {
            style = loaded;
            addAreaLayers(loaded);
            addSpotLayers(loaded);
            if (centre != null) {
                drawCentre(centre);
            }
        });
    }

    void setCentre(@NonNull SearchCentre newCentre) {
        centre = newCentre;
        drawCentre(newCentre);
    }

    /** The circle around the centre that shows how far the user wants to go. */
    void setRadius(double metres) {
        if (metres != radiusMetres) {
            radiusMetres = metres;
            if (centre != null) {
                drawCentre(centre);
            }
        }
    }

    /** Moves the camera so that all given spots can be seen. */
    void fitTo(@NonNull List<SpotItem> items) {
        if (items.isEmpty()) {
            return;
        }
        if (items.size() == 1) {
            SpotItem only = items.get(0);
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(only.getLatitude(), only.getLongitude()), SPOT_ZOOM));
            return;
        }
        LatLngBounds.Builder bounds = new LatLngBounds.Builder();
        for (SpotItem item : items) {
            bounds.include(new LatLng(item.getLatitude(), item.getLongitude()));
        }
        int padding = (int) (FIT_PADDING_DP * context.getResources().getDisplayMetrics().density);
        try {
            map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), padding));
        } catch (RuntimeException sameSpot) {
            // All spots share one position, so there is no area to fit.
            SpotItem first = items.get(0);
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(
                    new LatLng(first.getLatitude(), first.getLongitude()), SPOT_ZOOM));
        }
    }

    void setSpots(@NonNull List<SpotItem> items) {
        List<Feature> features = new ArrayList<>();
        for (SpotItem item : items) {
            Feature feature = Feature.fromGeometry(
                    Point.fromLngLat(item.getLongitude(), item.getLatitude()));
            feature.addStringProperty(PROPERTY_KEY, item.getSpotKey());
            feature.addStringProperty(PROPERTY_NAME, item.getName());
            feature.addStringProperty(PROPERTY_ICON,
                    item.getSource() == SpotSource.COMMUNITY ? ICON_COMMUNITY : ICON_PLACE);
            features.add(feature);
        }
        spots = FeatureCollection.fromFeatures(features);
        if (style != null) {
            ((GeoJsonSource) style.getSource(SOURCE_SPOTS)).setGeoJson(spots);
        }
    }

    private boolean onTap(LatLng point, TapListener listener) {
        PointF centre = map.getProjection().toScreenLocation(point);
        float radius = TOUCH_RADIUS_DP * context.getResources().getDisplayMetrics().density;
        RectF area = new RectF(centre.x - radius, centre.y - radius, centre.x + radius,
                centre.y + radius);
        List<Feature> tapped = map.queryRenderedFeatures(area, LAYER_SPOTS);
        if (!tapped.isEmpty()) {
            listener.onTap(tapped.get(0).getStringProperty(PROPERTY_KEY));
            return true;
        }
        if (!map.queryRenderedFeatures(area, LAYER_CLUSTERS).isEmpty()) {
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(point,
                    map.getCameraPosition().zoom + 2));
            return true;
        }
        listener.onTap(null);
        return false;
    }

    void moveTo(@NonNull SearchCentre target) {
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(toLatLng(target), START_ZOOM));
    }

    @NonNull
    CameraPosition getCamera() {
        return map.getCameraPosition();
    }

    private void addAreaLayers(Style style) {
        int purple = ContextCompat.getColor(context, R.color.purple);
        style.addSource(new GeoJsonSource(SOURCE_AREA));
        style.addSource(new GeoJsonSource(SOURCE_CENTRE));
        style.addLayer(new FillLayer("fh-area-fill", SOURCE_AREA).withProperties(
                PropertyFactory.fillColor(
                        ContextCompat.getColor(context, R.color.search_area_fill))));
        style.addLayer(new LineLayer("fh-area-line", SOURCE_AREA).withProperties(
                PropertyFactory.lineColor(purple),
                PropertyFactory.lineWidth(2f)));
        style.addLayer(new CircleLayer("fh-centre-dot", SOURCE_CENTRE).withProperties(
                PropertyFactory.circleColor(ContextCompat.getColor(context, R.color.purple)),
                PropertyFactory.circleRadius(8f),
                PropertyFactory.circleStrokeColor(ContextCompat.getColor(context, R.color.white)),
                PropertyFactory.circleStrokeWidth(3f)));
    }

    private void addSpotLayers(Style style) {
        int ink = ContextCompat.getColor(context, R.color.ink);
        int white = ContextCompat.getColor(context, R.color.white);
        style.addImage(ICON_COMMUNITY, bitmap(R.drawable.ic_marker_community));
        style.addImage(ICON_PLACE, bitmap(R.drawable.ic_marker_place));
        style.addSource(new GeoJsonSource(SOURCE_SPOTS, spots, new GeoJsonOptions()
                .withCluster(true)
                .withClusterMaxZoom(CLUSTER_MAX_ZOOM)
                .withClusterRadius(CLUSTER_RADIUS)));

        CircleLayer clusters = new CircleLayer(LAYER_CLUSTERS, SOURCE_SPOTS);
        clusters.setFilter(Expression.has(PROPERTY_COUNT));
        style.addLayer(clusters.withProperties(
                PropertyFactory.circleColor(ContextCompat.getColor(context, R.color.lavender)),
                PropertyFactory.circleRadius(20f),
                PropertyFactory.circleStrokeColor(ink),
                PropertyFactory.circleStrokeWidth(1f)));
        SymbolLayer counts = new SymbolLayer("fh-cluster-counts", SOURCE_SPOTS);
        counts.setFilter(Expression.has(PROPERTY_COUNT));
        style.addLayer(counts.withProperties(
                PropertyFactory.textField(
                        Expression.toString(Expression.get(PROPERTY_COUNT))),
                PropertyFactory.textFont(FONT),
                PropertyFactory.textSize(14f),
                PropertyFactory.textColor(ink),
                PropertyFactory.textAllowOverlap(true)));

        SymbolLayer single = new SymbolLayer(LAYER_SPOTS, SOURCE_SPOTS);
        single.setFilter(Expression.not(Expression.has(PROPERTY_COUNT)));
        style.addLayer(single.withProperties(
                PropertyFactory.iconImage(Expression.get(PROPERTY_ICON)),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconAllowOverlap(true),
                // A name that would cover another name is hidden until the user zooms in.
                PropertyFactory.textField(Expression.get(PROPERTY_NAME)),
                PropertyFactory.textOptional(true),
                PropertyFactory.textFont(FONT),
                PropertyFactory.textSize(12f),
                PropertyFactory.textAnchor(Property.TEXT_ANCHOR_TOP),
                PropertyFactory.textMaxWidth(8f),
                PropertyFactory.textColor(ink),
                PropertyFactory.textHaloColor(white),
                PropertyFactory.textHaloWidth(1.5f)));
    }

    private Bitmap bitmap(@DrawableRes int drawable) {
        return BitmapUtils.getBitmapFromDrawable(AppCompatResources.getDrawable(context,
                drawable));
    }

    private void drawCentre(SearchCentre centre) {
        if (style == null) {
            return;
        }
        Point point = Point.fromLngLat(centre.longitude, centre.latitude);
        ((GeoJsonSource) style.getSource(SOURCE_CENTRE)).setGeoJson(point);
        ((GeoJsonSource) style.getSource(SOURCE_AREA)).setGeoJson(TurfTransformation.circle(point,
                radiusMetres, CIRCLE_STEPS, TurfConstants.UNIT_METERS));
    }

    private static LatLng toLatLng(SearchCentre centre) {
        return new LatLng(centre.latitude, centre.longitude);
    }
}
