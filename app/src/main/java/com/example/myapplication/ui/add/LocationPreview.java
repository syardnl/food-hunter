package com.example.myapplication.ui.add;

import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.ui.MapStyles;

import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.Style;
import org.maplibre.android.snapshotter.MapSnapshotter;

/** Draws a still map picture. Without internet the picture stays empty. */
final class LocationPreview {

    private static final double ZOOM = 16;

    private final ImageView view;
    @Nullable
    private MapSnapshotter snapshotter;

    LocationPreview(@NonNull ImageView view) {
        this.view = view;
    }

    void show(double latitude, double longitude) {
        cancel();
        view.setImageDrawable(null);
        view.post(() -> draw(latitude, longitude)); // The view has a size by then.
    }

    /** Also call this from onDestroyView. */
    void cancel() {
        if (snapshotter != null) {
            snapshotter.cancel();
            snapshotter = null;
        }
    }

    private void draw(double latitude, double longitude) {
        if (!view.isAttachedToWindow() || view.getWidth() == 0) {
            return;
        }
        cancel();
        MapLibre.getInstance(view.getContext());
        float density = view.getResources().getDisplayMetrics().density;
        snapshotter = new MapSnapshotter(view.getContext(),
                new MapSnapshotter.Options((int) (view.getWidth() / density),
                        (int) (view.getHeight() / density))
                        .withPixelRatio(density)
                        .withStyleBuilder(new Style.Builder().fromUri(MapStyles.STYLE_URL))
                        .withCameraPosition(new CameraPosition.Builder()
                                .target(new LatLng(latitude, longitude)).zoom(ZOOM).build())
                        .withLogo(false)
                        // The form shows the app's own credits line below the picture.
                        .withAttribution(false));
        snapshotter.start(snapshot -> view.setImageBitmap(snapshot.getBitmap()));
    }
}
