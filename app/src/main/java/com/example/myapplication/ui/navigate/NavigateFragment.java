package com.example.myapplication.ui.navigate;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.PlacesException;
import com.example.myapplication.databinding.FragmentNavigateBinding;
import com.example.myapplication.model.Route;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.service.Haptics;
import com.example.myapplication.service.LocationFix;
import com.example.myapplication.service.LocationProvider;
import com.example.myapplication.ui.CreditsDialog;
import com.example.myapplication.ui.MapStyles;
import com.example.myapplication.ui.SpotText;
import com.example.myapplication.util.DistanceUtils;
import com.example.myapplication.util.PermissionHelper;
import com.example.myapplication.util.PermissionHelper.LocationAccess;
import com.example.myapplication.util.RouteProgress;
import com.example.myapplication.util.SpotFormat;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.Circle;
import com.google.android.gms.maps.model.CircleOptions;
import com.google.android.gms.maps.model.JointType;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.gms.maps.model.RoundCap;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Leads the user to a food spot inside the app: the path is drawn on the map, the next turn is
 * shown on top, and the phone's GPS moves the dot until the user arrives.
 */
public class NavigateFragment extends Fragment {

    private static final String ARG_NAME = "name";
    private static final String ARG_LATITUDE = "latitude";
    private static final String ARG_LONGITUDE = "longitude";

    private static final String KEY_MAP_VIEW = "mapView";
    /** Walking further than this suggests a vehicle at first; the user can change it. */
    private static final double WALK_LIMIT_METRES = 1_500;
    private static final float FOLLOW_ZOOM = 17;
    private static final float START_ZOOM = 15;
    private static final int FIT_PADDING_DP = 96;

    private final PermissionHelper permissionHelper =
            new PermissionHelper(this, this::onPermissionResult);

    private FragmentNavigateBinding binding;
    private NavigateViewModel viewModel;
    private LocationProvider locationProvider;
    @Nullable
    private GoogleMap map;
    @Nullable
    private Marker userDot;
    @Nullable
    private Circle accuracy;
    @Nullable
    private Polyline routeCasing;
    @Nullable
    private Polyline routeLine;
    /** The camera stays on the user until they move the map themselves. */
    private boolean following = true;
    /** The route on the map, so it is only redrawn when it changes. */
    @Nullable
    private Route drawnRoute;
    private boolean noLocation;

    @NonNull
    public static Bundle arguments(@NonNull SpotItem spot) {
        Bundle arguments = new Bundle();
        arguments.putString(ARG_NAME, spot.getName());
        arguments.putDouble(ARG_LATITUDE, spot.getLatitude());
        arguments.putDouble(ARG_LONGITUDE, spot.getLongitude());
        return arguments;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(NavigateViewModel.class);
        viewModel.setDestination(latitude(), longitude());
        locationProvider = new LocationProvider(requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentNavigateBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // The user looks at the path while walking, so the screen must not turn off.
        view.setKeepScreenOn(true);
        binding.destination.setText(name());
        binding.closeButton.setOnClickListener(v -> close());
        binding.followButton.setOnClickListener(v -> {
            following = true;
            binding.followButton.setVisibility(View.GONE);
            moveToUser(true);
        });
        binding.modeGroup.addOnButtonCheckedListener((group, id, checked) -> {
            if (checked) {
                viewModel.setMode(id == R.id.mode_walk ? Route.Mode.WALK
                        : id == R.id.mode_motorcycle ? Route.Mode.MOTORCYCLE : Route.Mode.DRIVE);
            }
        });
        CreditsDialog.showOnClick(binding.credits);
        setUpMap(savedInstanceState);
        viewModel.getState().observe(getViewLifecycleOwner(), state -> render());
        viewModel.getPosition().observe(getViewLifecycleOwner(), fix -> {
            drawUser(fix);
            if (following) {
                moveToUser(false);
            }
        });
    }

    // ---------- Map ----------

    private void setUpMap(@Nullable Bundle savedInstanceState) {
        binding.mapView.onCreate(savedInstanceState == null ? null
                : savedInstanceState.getBundle(KEY_MAP_VIEW));
        binding.mapView.getMapAsync(googleMap -> {
            if (binding == null) {
                return;
            }
            map = googleMap;
            Context context = requireContext();
            MapStyles.setUp(context, googleMap);
            googleMap.moveCamera(CameraUpdateFactory.newCameraPosition(new CameraPosition.Builder()
                    .target(new LatLng(latitude(), longitude())).zoom(START_ZOOM).build()));
            googleMap.setOnCameraMoveStartedListener(reason -> {
                if (reason == GoogleMap.OnCameraMoveStartedListener.REASON_GESTURE
                        && binding != null) {
                    following = false;
                    binding.followButton.setVisibility(View.VISIBLE);
                }
            });
            googleMap.setOnMarkerClickListener(marker -> true); // No info windows.
            googleMap.addMarker(new MarkerOptions()
                    .position(new LatLng(latitude(), longitude()))
                    .icon(MapStyles.icon(context, R.drawable.ic_marker_place))
                    .anchor(0.5f, 1f)
                    .title(name()));
            drawnRoute = null;
            render();
            LocationFix fix = viewModel.getPosition().getValue();
            if (fix != null) {
                drawUser(fix);
                moveToUser(false);
            }
        });
    }

    private void drawUser(@NonNull LocationFix fix) {
        if (map == null) {
            return;
        }
        LatLng point = new LatLng(fix.latitude, fix.longitude);
        if (userDot == null) {
            Context context = requireContext();
            int purple = ContextCompat.getColor(context, R.color.purple);
            // The halo shows how exact the GPS fix is.
            accuracy = map.addCircle(new CircleOptions()
                    .center(point)
                    .radius(Math.max(5, fix.accuracyMetres))
                    .fillColor((purple & 0x00FFFFFF) | 0x33000000)
                    .strokeWidth(0)
                    .zIndex(3));
            userDot = map.addMarker(new MarkerOptions()
                    .position(point)
                    .icon(BitmapDescriptorFactory.fromBitmap(MapStyles.dot(context)))
                    .anchor(0.5f, 0.5f)
                    .flat(true)
                    .zIndex(4)
                    .title(getString(R.string.nav_you)));
        } else {
            userDot.setPosition(point);
            if (accuracy != null) {
                accuracy.setCenter(point);
                accuracy.setRadius(Math.max(5, fix.accuracyMetres));
            }
        }
    }

    private void drawRoute(@NonNull Route route) {
        if (map == null || route == drawnRoute) {
            return;
        }
        List<LatLng> points = new ArrayList<>();
        for (int i = 0; i < route.size(); i++) {
            points.add(new LatLng(route.latitudes[i], route.longitudes[i]));
        }
        float density = getResources().getDisplayMetrics().density;
        Context context = requireContext();
        if (routeCasing != null) {
            routeCasing.remove();
            routeLine.remove();
        }
        // A white edge keeps the path visible on purple and dark roads.
        routeCasing = map.addPolyline(new PolylineOptions().addAll(points)
                .color(ContextCompat.getColor(context, R.color.white))
                .width(10 * density).startCap(new RoundCap()).endCap(new RoundCap())
                .jointType(JointType.ROUND).zIndex(1));
        routeLine = map.addPolyline(new PolylineOptions().addAll(points)
                .color(ContextCompat.getColor(context, R.color.purple))
                .width(6 * density).startCap(new RoundCap()).endCap(new RoundCap())
                .jointType(JointType.ROUND).zIndex(2));
        boolean first = drawnRoute == null;
        drawnRoute = route;
        if (first && !following) {
            showWholeRoute(route);
        }
    }

    /** Shows the whole path once, for a user who has moved the map away. */
    private void showWholeRoute(@NonNull Route route) {
        if (map == null) {
            return;
        }
        LatLngBounds.Builder bounds = new LatLngBounds.Builder();
        for (int i = 0; i < route.size(); i++) {
            bounds.include(new LatLng(route.latitudes[i], route.longitudes[i]));
        }
        int padding = (int) (FIT_PADDING_DP * getResources().getDisplayMetrics().density);
        map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), padding));
    }

    private void moveToUser(boolean animate) {
        LocationFix fix = viewModel.getPosition().getValue();
        if (map == null || fix == null) {
            return;
        }
        float zoom = Math.max(map.getCameraPosition().zoom, FOLLOW_ZOOM);
        LatLng target = new LatLng(fix.latitude, fix.longitude);
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(target, zoom),
                animate ? 400 : 600, null);
    }

    // ---------- What the screen says ----------

    private void render() {
        if (binding == null) {
            return;
        }
        NavigateViewModel.State state = viewModel.getState().getValue();
        Context context = requireContext();
        showMode();
        binding.summary.setVisibility(View.VISIBLE);
        if (state.route != null) {
            drawRoute(state.route);
        }
        binding.modeGroup.setVisibility(state.arrived ? View.GONE : View.VISIBLE);
        binding.actionButton.setText(state.arrived ? R.string.action_done : R.string.nav_end);
        binding.actionButton.setOnClickListener(v -> close());

        if (state.arrived) {
            if (!viewModel.arrivalShown) {
                viewModel.arrivalShown = true;
                Haptics.success(context);
                locationProvider.stopUpdates();
            }
            showInstruction(null, getString(R.string.nav_arrived_title));
            binding.summary.setText(getString(R.string.nav_arrived_text, name()));
            return;
        }
        if (noLocation) {
            showInstruction(null, getString(R.string.nav_no_location));
            binding.summary.setText(R.string.nav_no_location_hint);
            binding.actionButton.setText(R.string.action_allow_location);
            binding.actionButton.setOnClickListener(v -> askForLocation());
            return;
        }
        if (state.route == null) {
            if (state.problem != null) {
                showInstruction(null, getString(problemText(state.problem)));
                binding.actionButton.setText(R.string.action_try_again);
                binding.actionButton.setOnClickListener(v -> viewModel.retry());
            } else {
                showInstruction(null, getString(viewModel.getPosition().getValue() == null
                        ? R.string.nav_waiting_gps : R.string.nav_finding));
            }
            binding.summary.setText(null);
            binding.summary.setVisibility(View.GONE);
            return;
        }
        RouteProgress progress = state.progress;
        double remaining = progress == null ? state.route.distanceMetres
                : progress.remainingMetres;
        double seconds = state.route.distanceMetres <= 0 ? 0
                : state.route.durationSeconds * remaining / state.route.distanceMetres;
        String arrive = DateFormat.getTimeInstance(DateFormat.SHORT)
                .format(new Date(System.currentTimeMillis() + (long) (seconds * 1000)));
        binding.summary.setText(getString(R.string.nav_summary, distanceText(remaining),
                durationText(seconds), arrive));

        if (state.loading) {
            showInstruction(null, getString(R.string.nav_rerouting));
        } else if (progress != null && progress.nextStep != null) {
            showInstruction(getString(R.string.nav_in, distanceText(progress.metresToNextStep)),
                    progress.nextStep.instruction);
        } else if (!state.route.steps.isEmpty()) {
            showInstruction(null, state.route.steps.get(0).instruction);
        } else {
            showInstruction(null, getString(R.string.nav_follow_line));
        }
    }

    private void showInstruction(@Nullable String distance, @NonNull String instruction) {
        binding.stepDistance.setVisibility(distance == null ? View.GONE : View.VISIBLE);
        binding.stepDistance.setText(distance);
        binding.instruction.setText(instruction);
    }

    private void showMode() {
        Route.Mode mode = viewModel.getMode();
        if (mode == null) {
            return;
        }
        int id = mode == Route.Mode.WALK ? R.id.mode_walk
                : mode == Route.Mode.MOTORCYCLE ? R.id.mode_motorcycle : R.id.mode_drive;
        if (binding.modeGroup.getCheckedButtonId() != id) {
            binding.modeGroup.check(id);
        }
    }

    @NonNull
    private String distanceText(double metres) {
        return SpotText.radius(requireContext(), SpotFormat.roundedMetres(metres));
    }

    @NonNull
    private String durationText(double seconds) {
        long minutes = Math.max(1, Math.round(seconds / 60));
        return minutes < 60 ? getString(R.string.nav_minutes, minutes)
                : getString(R.string.nav_hours, minutes / 60, minutes % 60);
    }

    @StringRes
    private static int problemText(@NonNull PlacesException.Reason reason) {
        switch (reason) {
            case NETWORK:
                return R.string.route_problem_network;
            case DAILY_LIMIT:
                return R.string.route_problem_limit;
            case NOT_FOUND:
                return R.string.route_problem_none;
            case NO_KEY:
            case KEY_REJECTED:
                return R.string.places_problem_key;
            default:
                return R.string.route_problem_other;
        }
    }

    private void close() {
        NavHostFragment.findNavController(this).popBackStack();
    }

    // ---------- Location ----------

    @Override
    public void onResume() {
        super.onResume();
        binding.mapView.onResume();
        if (viewModel.arrivalShown) {
            return;
        }
        if (PermissionHelper.currentAccess(requireContext()) == LocationAccess.DENIED) {
            noLocation = true;
            render();
            if (!viewModel.permissionAsked) {
                askForLocation();
            }
        } else {
            startLocation();
        }
    }

    private void askForLocation() {
        viewModel.permissionAsked = true;
        permissionHelper.requestLocation();
    }

    private void onPermissionResult(@NonNull LocationAccess access) {
        if (access == LocationAccess.DENIED_PERMANENTLY) {
            PermissionHelper.openAppSettings(requireContext());
        } else if (access != LocationAccess.DENIED && isResumed()) {
            startLocation();
        }
    }

    private void startLocation() {
        noLocation = false;
        render();
        locationProvider.getFreshFix(new LocationProvider.FixCallback() {
            @Override
            public void onFix(@NonNull LocationFix fix) {
                onPosition(fix);
            }

            @Override
            public void onProblem(@NonNull LocationProvider.Problem problem) {
                if (problem != LocationProvider.Problem.NO_FIX && binding != null) {
                    noLocation = true;
                    render();
                }
                // Otherwise the updates below may still find the user.
            }
        });
        locationProvider.startUpdates(this::onPosition, true);
    }

    private void onPosition(@NonNull LocationFix fix) {
        if (binding == null) {
            return;
        }
        noLocation = false;
        boolean firstFix = viewModel.getMode() == null;
        viewModel.onFix(fix);
        if (firstFix) {
            double straight = DistanceUtils.distanceMetres(fix.latitude, fix.longitude,
                    latitude(), longitude());
            viewModel.setMode(straight <= WALK_LIMIT_METRES ? Route.Mode.WALK
                    : Route.Mode.DRIVE);
        }
    }

    // ---------- Arguments ----------

    @NonNull
    private String name() {
        String name = requireArguments().getString(ARG_NAME);
        return name == null ? "" : name;
    }

    private double latitude() {
        return requireArguments().getDouble(ARG_LATITUDE);
    }

    private double longitude() {
        return requireArguments().getDouble(ARG_LONGITUDE);
    }

    // ---------- MapView lifecycle ----------

    @Override
    public void onStart() {
        super.onStart();
        binding.mapView.onStart();
    }

    @Override
    public void onPause() {
        locationProvider.stopUpdates();
        binding.mapView.onPause();
        super.onPause();
    }

    @Override
    public void onStop() {
        binding.mapView.onStop();
        super.onStop();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        if (binding != null) {
            binding.mapView.onLowMemory();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (binding != null) {
            Bundle mapState = new Bundle();
            binding.mapView.onSaveInstanceState(mapState);
            outState.putBundle(KEY_MAP_VIEW, mapState);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.mapView.onDestroy();
        map = null;
        userDot = null;
        accuracy = null;
        routeCasing = null;
        routeLine = null;
        drawnRoute = null;
        binding = null;
    }
}
