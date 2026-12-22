package com.example.myapplication.ui.map;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.myapplication.R;
import com.example.myapplication.model.SearchCentre;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.ui.MapStyles;
import com.example.myapplication.util.DistanceUtils;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.Circle;
import com.google.android.gms.maps.model.CircleOptions;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.maps.android.clustering.Cluster;
import com.google.maps.android.clustering.ClusterItem;
import com.google.maps.android.clustering.ClusterManager;
import com.google.maps.android.clustering.view.DefaultClusterRenderer;

import java.util.ArrayList;
import java.util.List;

/** Draws Food Hunter's data on a Google map. Call everything on the main thread. */
final class SpotMapController {

    private static final float START_ZOOM = 13.5f;
    private static final float SPOT_ZOOM = 16f;
    private static final float FIT_PADDING_DP = 64;

    interface TapListener {

        /** @param spotKey null if the user tapped beside the markers */
        void onTap(@Nullable String spotKey);
    }

    /** One spot as the clustering library sees it. */
    static final class SpotMarker implements ClusterItem {

        final String key;
        final boolean community;
        private final LatLng position;
        private final String name;

        SpotMarker(@NonNull SpotItem item) {
            key = item.getSpotKey();
            community = item.getSource() == SpotSource.COMMUNITY;
            position = new LatLng(item.getLatitude(), item.getLongitude());
            name = item.getName();
        }

        @NonNull
        @Override
        public LatLng getPosition() {
            return position;
        }

        @Nullable
        @Override
        public String getTitle() {
            return name;
        }

        @Nullable
        @Override
        public String getSnippet() {
            return null;
        }

        @Nullable
        @Override
        public Float getZIndex() {
            return community ? 1f : 0f; // Spots shared by users on top.
        }
    }

    /** Purple groups and the app's own pins instead of the library's defaults. */
    private static final class Renderer extends DefaultClusterRenderer<SpotMarker> {

        private final BitmapDescriptor communityIcon;
        private final BitmapDescriptor placeIcon;
        private final int purple;

        Renderer(Context context, GoogleMap map, ClusterManager<SpotMarker> manager) {
            super(context, map, manager);
            communityIcon = MapStyles.icon(context, R.drawable.ic_marker_community);
            placeIcon = MapStyles.icon(context, R.drawable.ic_marker_place);
            purple = ContextCompat.getColor(context, R.color.purple);
        }

        @Override
        protected void onBeforeClusterItemRendered(@NonNull SpotMarker item,
                @NonNull MarkerOptions options) {
            // The title lets TalkBack read the name of each marker.
            options.icon(item.community ? communityIcon : placeIcon)
                    .anchor(0.5f, 1f)
                    .title(item.getTitle());
        }

        @Override
        public int getColor(int clusterSize) {
            return purple;
        }
    }

    private final Context context;
    private final GoogleMap map;
    private final ClusterManager<SpotMarker> clusters;
    @Nullable
    private Circle area;
    @Nullable
    private Marker centreDot;
    @Nullable
    private SearchCentre centre;
    private double radiusMetres = DistanceUtils.NEARBY_RADIUS_METRES;

    SpotMapController(@NonNull Context context, @NonNull GoogleMap map,
            @Nullable CameraPosition lastCamera, @NonNull TapListener tapListener) {
        this.context = context;
        this.map = map;
        MapStyles.setUp(context, map);
        map.moveCamera(CameraUpdateFactory.newCameraPosition(lastCamera != null ? lastCamera
                : new CameraPosition.Builder().target(toLatLng(SearchCentre.CAMPUS))
                        .zoom(START_ZOOM).build()));
        clusters = new ClusterManager<>(context, map);
        clusters.setRenderer(new Renderer(context, map, clusters));
        clusters.setOnClusterItemClickListener(item -> {
            tapListener.onTap(item.key);
            return true; // Our card instead of Google's info window.
        });
        clusters.setOnClusterClickListener(this::zoomInto);
        map.setOnCameraIdleListener(clusters);
        map.setOnMarkerClickListener(clusters);
        map.setOnMapClickListener(point -> tapListener.onTap(null));
    }

    /** Google maps load by themselves, so there is never a style to retry. */
    boolean isStyleLoaded() {
        return true;
    }

    void loadStyle() {
        // Nothing to do for Google maps.
    }

    void setCentre(@NonNull SearchCentre newCentre) {
        centre = newCentre;
        drawCentre();
    }

    /** The circle around the centre that shows how far the user wants to go. */
    void setRadius(double metres) {
        if (metres != radiusMetres) {
            radiusMetres = metres;
            drawCentre();
        }
    }

    void setSpots(@NonNull List<SpotItem> items) {
        List<SpotMarker> markers = new ArrayList<>();
        for (SpotItem item : items) {
            markers.add(new SpotMarker(item));
        }
        clusters.clearItems();
        clusters.addItems(markers);
        clusters.cluster();
    }

    /** Moves the camera so that all given spots can be seen. */
    void fitTo(@NonNull List<SpotItem> items) {
        if (items.isEmpty()) {
            return;
        }
        LatLngBounds.Builder bounds = new LatLngBounds.Builder();
        for (SpotItem item : items) {
            bounds.include(new LatLng(item.getLatitude(), item.getLongitude()));
        }
        LatLngBounds box = bounds.build();
        if (items.size() == 1 || box.northeast.equals(box.southwest)) {
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(box.getCenter(), SPOT_ZOOM));
            return;
        }
        int padding = (int) (FIT_PADDING_DP * context.getResources().getDisplayMetrics().density);
        map.animateCamera(CameraUpdateFactory.newLatLngBounds(box, padding));
    }

    void moveTo(@NonNull SearchCentre target) {
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(toLatLng(target), START_ZOOM));
    }

    @NonNull
    CameraPosition getCamera() {
        return map.getCameraPosition();
    }

    private boolean zoomInto(Cluster<SpotMarker> cluster) {
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(cluster.getPosition(),
                map.getCameraPosition().zoom + 2));
        return true;
    }

    private void drawCentre() {
        if (centre == null) {
            return;
        }
        LatLng point = toLatLng(centre);
        if (area == null) {
            area = map.addCircle(new CircleOptions()
                    .center(point)
                    .radius(Math.min(radiusMetres, DistanceUtils.MAX_RADIUS_METRES))
                    .fillColor(ContextCompat.getColor(context, R.color.search_area_fill))
                    .strokeColor(ContextCompat.getColor(context, R.color.purple))
                    .strokeWidth(2 * context.getResources().getDisplayMetrics().density)
                    .clickable(false));
        } else {
            area.setCenter(point);
            area.setRadius(Math.min(radiusMetres, DistanceUtils.MAX_RADIUS_METRES));
        }
        // "Anywhere" has no circle to draw.
        area.setVisible(radiusMetres <= DistanceUtils.MAX_RADIUS_METRES);
        if (centreDot == null) {
            centreDot = map.addMarker(new MarkerOptions()
                    .position(point)
                    .icon(BitmapDescriptorFactory.fromBitmap(MapStyles.dot(context)))
                    .anchor(0.5f, 0.5f)
                    .zIndex(2)
                    .title(context.getString(R.string.map_search_centre)));
        } else {
            centreDot.setPosition(point);
        }
    }

    private static LatLng toLatLng(SearchCentre centre) {
        return new LatLng(centre.latitude, centre.longitude);
    }
}
