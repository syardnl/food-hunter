package com.example.myapplication.ui.map;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.data.NearbyResult;
import com.example.myapplication.databinding.FragmentMapBinding;
import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.PriceBand;
import com.example.myapplication.model.SearchCentre;
import com.example.myapplication.model.SpotFilter;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.service.Haptics;
import com.example.myapplication.service.LocationFix;
import com.example.myapplication.service.LocationProvider;
import com.example.myapplication.service.ShakeDetector;
import com.example.myapplication.ui.CreditsDialog;
import com.example.myapplication.ui.NearbyMessageView;
import com.example.myapplication.ui.SpotText;
import com.example.myapplication.ui.auth.AccountGate;
import com.example.myapplication.ui.auth.PendingAction;
import com.example.myapplication.ui.details.SpotDetailFragment;
import com.example.myapplication.ui.notifications.NotificationsViewModel;
import com.example.myapplication.util.PermissionHelper;
import com.example.myapplication.util.PermissionHelper.LocationAccess;
import com.example.myapplication.viewmodel.MapViewModel;
import com.example.myapplication.viewmodel.MapViewModel.LocationStatus;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import org.maplibre.android.MapLibre;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MapFragment extends Fragment {

    private static final int MAX_BADGE = 9;

    private final PermissionHelper permissionHelper =
            new PermissionHelper(this, this::onPermissionResult);

    private FragmentMapBinding binding;
    private MapViewModel viewModel;
    private LocationProvider locationProvider;
    private ShakeDetector shakeDetector;
    /** Null until the map engine is ready. */
    @Nullable
    private SpotMapController map;
    private boolean locating;
    /** The map follows a change of centre type, but not every small GPS movement. */
    @Nullable
    private SearchCentre.Kind lastKind;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MapViewModel.class);
        locationProvider = new LocationProvider(requireContext());
        shakeDetector = new ShakeDetector(requireContext(), this::onShake);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        MapLibre.getInstance(requireContext()); // Required before a MapView is created.
        binding = FragmentMapBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setUpMap(savedInstanceState);
        setUpButtons();
        setUpFilterChips();
        viewModel.getLocationStatus().observe(getViewLifecycleOwner(), status -> renderBanner());
        viewModel.getCentre().observe(getViewLifecycleOwner(), this::showCentre);
        viewModel.getNearby().observe(getViewLifecycleOwner(), this::showNearby);
    }

    private void setUpMap(@Nullable Bundle savedInstanceState) {
        MapView mapView = binding.mapView;
        mapView.onCreate(savedInstanceState);
        mapView.addOnDidFailLoadingMapListener(error -> {
            if (binding != null) {
                Snackbar.make(binding.getRoot(), R.string.map_style_failed, Snackbar.LENGTH_LONG)
                        .setAction(R.string.action_try_again, v -> {
                            if (map != null) {
                                map.loadStyle();
                            }
                        }).show();
            }
        });
        mapView.getMapAsync(mapLibreMap -> {
            if (binding == null) {
                return;
            }
            map = new SpotMapController(requireContext(), mapLibreMap, viewModel.camera,
                    this::showSpotCard);
            showNearby(viewModel.getNearby().getValue());
            SearchCentre centre = viewModel.getCentre().getValue();
            if (centre != null) {
                map.setCentre(centre);
                lastKind = centre.kind;
                if (viewModel.camera == null) {
                    map.moveTo(centre);
                }
            }
        });
    }

    private void setUpButtons() {
        binding.recenterButton.setOnClickListener(v -> recenter());
        binding.refreshButton.setOnClickListener(v -> retry());
        binding.searchBar.setOnClickListener(v -> openTab(R.id.searchFragment));
        binding.qrButton.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.qrScannerFragment));
        binding.notificationsButton.setOnClickListener(v -> {
            if (AccountGate.check(requireActivity(), PendingAction.OPEN_NOTIFICATIONS)) {
                openTab(R.id.notificationsFragment);
            }
        });
        binding.pinButton.setOnClickListener(v -> {
            if (map != null) {
                LatLng target = map.getCamera().target;
                viewModel.usePin(target.getLatitude(), target.getLongitude());
            }
        });
        CreditsDialog.showOnClick(binding.credits);
        binding.surpriseButton.setOnClickListener(v -> surprise());
        binding.shakeHint.setText(shakeDetector.isAvailable()
                ? R.string.map_shake_hint : R.string.map_no_shake_hint);
        setUpDebugMenu();
        setUpUnreadBadge();
    }

    private void setUpUnreadBadge() {
        String uid = new AuthRepository(requireContext()).getUid();
        if (uid == null) {
            return;
        }
        NotificationsViewModel notifications =
                new ViewModelProvider(this).get(NotificationsViewModel.class);
        notifications.getHistory().observe(getViewLifecycleOwner(), items -> {
            int unread = notifications.unreadCount();
            binding.unreadBadge.setVisibility(unread == 0 ? View.GONE : View.VISIBLE);
            binding.unreadBadge.setText(unread > MAX_BADGE ? getString(R.string.unread_many)
                    : String.format(Locale.getDefault(), "%d", unread));
            binding.notificationsButton.setContentDescription(unread == 0
                    ? getString(R.string.map_notifications)
                    : getString(R.string.map_notifications_unread, unread));
        });
        notifications.observeHistory(uid);
    }

    private void openTab(@IdRes int destination) {
        NavHostFragment.findNavController(this).navigate(destination, null,
                new NavOptions.Builder().setPopUpTo(R.id.mapFragment, false).build());
    }

    // ---------- Food spots ----------

    private void showNearby(@NonNull MapViewModel.Nearby nearby) {
        binding.refreshButton.setEnabled(!nearby.loading);
        NearbyMessageView.render(binding.nearby, nearby, this::retry, () -> {
            if (AccountGate.check(requireActivity(), PendingAction.OPEN_ADD)) {
                openTab(R.id.addSpotFragment);
            }
        });
        showMarkers();
    }

    private void showMarkers() {
        NearbyResult result = viewModel.getNearby().getValue().result;
        if (result == null) {
            return;
        }
        List<SpotItem> spots = viewModel.spotsOnMap();
        binding.noMatch.setVisibility(
                spots.isEmpty() && !result.items.isEmpty() ? View.VISIBLE : View.GONE);
        if (map != null) {
            map.setSpots(spots);
        }
    }

    private void setUpFilterChips() {
        // The view model remembers the choices, also when they are changed on Search.
        binding.filterChips.setSaveFromParentEnabled(false);
        // Clicks only, so that showing the current choice does not count as a new one.
        binding.chipDistance.setOnClickListener(v -> viewModel.setFilter(filter()
                .withMaxDistance(SpotFilter.DEFAULT.maxDistanceMetres)));
        binding.chipPrice.setOnClickListener(v -> viewModel.setFilter(filter()
                .withPrice(binding.chipPrice.isChecked() ? PriceBand.UP_TO_RM7 : null)));
        binding.chipHalal.setOnClickListener(v -> viewModel.setFilter(filter()
                .withHalal(binding.chipHalal.isChecked() ? HalalStatus.HALAL : null)));
        viewModel.getFilter().observe(getViewLifecycleOwner(), filter -> {
            binding.chipDistance.setChecked(
                    filter.maxDistanceMetres == SpotFilter.DEFAULT.maxDistanceMetres);
            binding.chipPrice.setChecked(filter.price == PriceBand.UP_TO_RM7);
            binding.chipHalal.setChecked(filter.halal == HalalStatus.HALAL);
            binding.spotCard.setVisibility(View.GONE); // Its marker may be gone.
            showMarkers();
        });
    }

    @NonNull
    private SpotFilter filter() {
        return viewModel.getFilter().getValue();
    }

    private void retry() {
        if (map != null && !map.isStyleLoaded()) {
            map.loadStyle();
        }
        viewModel.refresh();
    }

    /** Works like a marker's info window, but TalkBack can read and open it. */
    private void showSpotCard(@Nullable String spotKey) {
        SpotItem spot = viewModel.findSpot(spotKey);
        if (binding == null) {
            return;
        }
        binding.spotCard.setVisibility(spot == null ? View.GONE : View.VISIBLE);
        if (spot == null) {
            return;
        }
        Context context = requireContext();
        binding.spotCardName.setText(spot.getName());
        binding.spotCardDetails.setText(TextUtils.join(" · ", new String[]{
                SpotText.distance(context, spot), SpotText.price(context, spot),
                SpotText.halal(context, spot), SpotText.source(context, spot)}));
        binding.spotCard.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.spotDetailFragment, SpotDetailFragment.arguments(spotKey)));
    }

    // ---------- Shake ----------

    private void onShake() {
        // Not while a dialog or the notification shade is in front of the map.
        if (isResumed() && binding.getRoot().hasWindowFocus()) {
            surprise();
        }
    }

    private void surprise() {
        Haptics.pulse(requireContext());
        NearbyResult result = viewModel.getNearby().getValue().result;
        SpotItem spot = viewModel.surprise(null);
        if (spot != null) {
            NavHostFragment.findNavController(this).navigate(R.id.shakeResultFragment,
                    ShakeResultFragment.arguments(spot.getSpotKey()));
        } else if (result == null || result.items.isEmpty()) {
            Snackbar.make(binding.getRoot(), result == null ? R.string.surprise_wait
                    : R.string.surprise_nothing, Snackbar.LENGTH_LONG).show();
        } else {
            Snackbar.make(binding.getRoot(), R.string.surprise_no_match, Snackbar.LENGTH_LONG)
                    .setAction(R.string.action_clear_filters,
                            v -> viewModel.setFilter(SpotFilter.DEFAULT)).show();
        }
    }

    // ---------- Location ----------

    @Override
    public void onResume() {
        super.onResume();
        binding.mapView.onResume();
        shakeDetector.start();
        if (PermissionHelper.currentAccess(requireContext()) != LocationAccess.DENIED) {
            useLocation(false);
        } else if (!viewModel.permissionAsked) {
            viewModel.permissionAsked = true;
            permissionHelper.requestLocation();
        } else if (viewModel.getLocationStatus().getValue()
                != LocationStatus.DENIED_PERMANENTLY) {
            viewModel.onLocationProblem(LocationStatus.DENIED);
        }
    }

    private void onPermissionResult(@NonNull LocationAccess access) {
        if (access == LocationAccess.DENIED) {
            viewModel.onLocationProblem(LocationStatus.DENIED);
        } else if (access == LocationAccess.DENIED_PERMANENTLY) {
            viewModel.onLocationProblem(LocationStatus.DENIED_PERMANENTLY);
        } else if (isResumed()) {
            useLocation(false);
        }
        // Otherwise onResume follows and starts the location updates.
    }

    /** Gets one good fix, then follows the user until onPause. */
    private void useLocation(boolean replacePin) {
        locationProvider.startUpdates(fix -> onFix(fix, false));
        if (locating) {
            return;
        }
        locating = true;
        SearchCentre centre = viewModel.getCentre().getValue();
        if (centre == null || centre.kind == SearchCentre.Kind.TEST_AREA) {
            viewModel.onLocating();
        }
        locationProvider.getFreshFix(new LocationProvider.FixCallback() {
            @Override
            public void onFix(@NonNull LocationFix fix) {
                locating = false;
                MapFragment.this.onFix(fix, replacePin);
                if (replacePin) {
                    moveToCentre();
                }
            }

            @Override
            public void onProblem(@NonNull LocationProvider.Problem problem) {
                locating = false;
                switch (problem) {
                    case NO_PERMISSION:
                        viewModel.onLocationProblem(LocationStatus.DENIED);
                        break;
                    case LOCATION_OFF:
                        viewModel.onLocationProblem(LocationStatus.OFF);
                        break;
                    default:
                        viewModel.onLocationProblem(LocationStatus.NO_FIX);
                }
            }
        });
    }

    private void onFix(@NonNull LocationFix fix, boolean replacePin) {
        if (isAdded()) {
            viewModel.onFix(fix, PermissionHelper.currentAccess(requireContext())
                    == LocationAccess.PRECISE, replacePin);
        }
    }

    private void recenter() {
        moveToCentre();
        if (PermissionHelper.currentAccess(requireContext()) != LocationAccess.DENIED) {
            useLocation(true);
        }
    }

    private void moveToCentre() {
        SearchCentre centre = viewModel.getCentre().getValue();
        if (map != null && centre != null) {
            map.moveTo(centre);
        }
    }

    private void showCentre(@NonNull SearchCentre centre) {
        renderBanner();
        if (map == null) {
            return;
        }
        map.setCentre(centre);
        if (lastKind != centre.kind) {
            map.moveTo(centre);
        }
        lastKind = centre.kind;
    }

    private void renderBanner() {
        LocationStatus status = viewModel.getLocationStatus().getValue();
        SearchCentre centre = viewModel.getCentre().getValue();
        boolean pinned = centre != null && centre.kind == SearchCentre.Kind.PIN;
        boolean hidden = status == null || (status == LocationStatus.PRECISE && !pinned);
        binding.locationBanner.setVisibility(hidden ? View.GONE : View.VISIBLE);
        if (hidden) {
            binding.pinTarget.setVisibility(View.GONE);
            return;
        }
        switch (status) {
            case LOCATING:
                setBanner(R.string.location_locating, 0, null);
                break;
            case PRECISE:
                setBanner(R.string.location_showing_pin, R.string.map_recenter, this::recenter);
                break;
            case APPROXIMATE:
                setBanner(R.string.location_approximate, R.string.action_use_precise,
                        permissionHelper::requestLocation);
                break;
            case DENIED:
                setBanner(R.string.location_denied, R.string.action_allow_location,
                        permissionHelper::requestLocation);
                break;
            case DENIED_PERMANENTLY:
                setBanner(R.string.location_denied, R.string.action_open_settings,
                        () -> PermissionHelper.openAppSettings(requireContext()));
                break;
            case OFF:
                setBanner(R.string.location_off, R.string.action_turn_on_location,
                        () -> startActivity(
                                new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
                break;
            case NO_FIX:
                setBanner(R.string.location_no_fix, R.string.action_try_again,
                        () -> useLocation(true));
                break;
        }
        boolean noPosition = status == LocationStatus.DENIED
                || status == LocationStatus.DENIED_PERMANENTLY || status == LocationStatus.OFF
                || status == LocationStatus.NO_FIX;
        binding.pinButton.setVisibility(noPosition ? View.VISIBLE : View.GONE);
        binding.pinTarget.setVisibility(noPosition ? View.VISIBLE : View.GONE);
        if (noPosition && centre != null) {
            binding.locationMessage.append(" " + getString(whereText(centre)));
        }
    }

    @StringRes
    private static int whereText(@NonNull SearchCentre centre) {
        switch (centre.kind) {
            case PIN:
                return R.string.location_showing_pin;
            case GPS:
                return R.string.location_showing_last;
            default:
                return R.string.location_showing_test_area;
        }
    }

    private void setBanner(@StringRes int message, @StringRes int action,
            @Nullable Runnable onAction) {
        binding.locationMessage.setText(message);
        binding.locationFixButton.setVisibility(onAction == null ? View.GONE : View.VISIBLE);
        if (onAction != null) {
            binding.locationFixButton.setText(action);
            binding.locationFixButton.setOnClickListener(v -> onAction.run());
        }
    }

    // ---------- Temporary ----------

    /** Debug builds: hold the title to open screens that nothing links to yet. */
    private void setUpDebugMenu() {
        boolean debuggable = (requireContext().getApplicationInfo().flags
                & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        if (!debuggable) {
            return;
        }
        NavController navController = NavHostFragment.findNavController(this);
        List<NavDestination> destinations = new ArrayList<>();
        List<CharSequence> labels = new ArrayList<>();
        for (NavDestination destination : navController.getGraph()) {
            if (destination.getId() != R.id.mapFragment
                    && destination.getId() != R.id.splashFragment) {
                destinations.add(destination);
                labels.add(destination.getLabel());
            }
        }
        binding.title.setOnLongClickListener(v -> {
            new MaterialAlertDialogBuilder(requireContext())
                    .setItems(labels.toArray(new CharSequence[0]), (dialog, which) -> {
                        int id = destinations.get(which).getId();
                        PendingAction action = PendingAction.forDestination(id);
                        if (action == null || AccountGate.check(requireActivity(), action)) {
                            navController.navigate(id);
                        }
                    }).show();
            return true;
        });
    }

    // ---------- MapView lifecycle ----------

    @Override
    public void onStart() {
        super.onStart();
        binding.mapView.onStart();
    }

    @Override
    public void onPause() {
        shakeDetector.stop();
        locationProvider.stopUpdates();
        binding.mapView.onPause();
        super.onPause();
    }

    @Override
    public void onStop() {
        if (map != null) {
            viewModel.camera = map.getCamera();
        }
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
            binding.mapView.onSaveInstanceState(outState);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.mapView.onDestroy();
        map = null;
        binding = null;
    }
}
