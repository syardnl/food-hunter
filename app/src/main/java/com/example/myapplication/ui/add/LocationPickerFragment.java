package com.example.myapplication.ui.add;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.databinding.FragmentLocationPickerBinding;
import com.example.myapplication.ui.CreditsDialog;
import com.example.myapplication.ui.MapStyles;

import org.maplibre.android.MapLibre;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;

/** Lets the user move the map under a fixed pin. Answers with a fragment result. */
public class LocationPickerFragment extends Fragment {

    static final String RESULT_KEY = "pickedLocation";

    private static final String KEY_LATITUDE = "latitude";
    private static final String KEY_LONGITUDE = "longitude";
    private static final String KEY_ZOOM = "zoom";
    private static final double START_ZOOM = 16;

    private FragmentLocationPickerBinding binding;
    @Nullable
    private MapLibreMap map;

    @NonNull
    static Bundle location(double latitude, double longitude) {
        Bundle bundle = new Bundle();
        bundle.putDouble(KEY_LATITUDE, latitude);
        bundle.putDouble(KEY_LONGITUDE, longitude);
        return bundle;
    }

    static double latitude(@NonNull Bundle location) {
        return location.getDouble(KEY_LATITUDE);
    }

    static double longitude(@NonNull Bundle location) {
        return location.getDouble(KEY_LONGITUDE);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        MapLibre.getInstance(requireContext()); // Required before a MapView is created.
        binding = FragmentLocationPickerBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.backButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
        CreditsDialog.showOnClick(binding.credits);
        binding.confirmButton.setEnabled(false);
        binding.confirmButton.setOnClickListener(v -> confirm());

        Bundle start = savedInstanceState != null && savedInstanceState.containsKey(KEY_ZOOM)
                ? savedInstanceState : getArguments();
        binding.mapView.onCreate(null); // The position is saved below.
        followLifecycle(binding.mapView);
        binding.mapView.getMapAsync(ready -> {
            if (binding == null) {
                return;
            }
            map = ready;
            MapStyles.setUp(ready);
            if (start != null) {
                ready.setCameraPosition(new CameraPosition.Builder()
                        .target(new LatLng(latitude(start), longitude(start)))
                        .zoom(start.getDouble(KEY_ZOOM, START_ZOOM))
                        .build());
            }
            ready.setStyle(new Style.Builder().fromUri(MapStyles.STYLE_URL));
            binding.confirmButton.setEnabled(true);
        });
    }

    private void confirm() {
        LatLng target = map.getCameraPosition().target;
        getParentFragmentManager().setFragmentResult(RESULT_KEY,
                location(target.getLatitude(), target.getLongitude()));
        NavHostFragment.findNavController(this).popBackStack();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (map != null) {
            CameraPosition camera = map.getCameraPosition();
            outState.putAll(location(camera.target.getLatitude(), camera.target.getLongitude()));
            outState.putDouble(KEY_ZOOM, camera.zoom);
        }
    }

    private void followLifecycle(MapView mapView) {
        getViewLifecycleOwner().getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onStart(@NonNull LifecycleOwner owner) {
                mapView.onStart();
            }

            @Override
            public void onResume(@NonNull LifecycleOwner owner) {
                mapView.onResume();
            }

            @Override
            public void onPause(@NonNull LifecycleOwner owner) {
                mapView.onPause();
            }

            @Override
            public void onStop(@NonNull LifecycleOwner owner) {
                mapView.onStop();
            }

            @Override
            public void onDestroy(@NonNull LifecycleOwner owner) {
                mapView.onDestroy();
            }
        });
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        if (binding != null) {
            binding.mapView.onLowMemory();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        map = null;
        binding = null;
    }
}
