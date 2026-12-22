package com.example.myapplication.ui.map;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.LinearLayout;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.data.NearbyResult;
import com.example.myapplication.databinding.DialogShakeBinding;
import com.example.myapplication.databinding.FragmentMapBinding;
import com.example.myapplication.model.HalalStatus;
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
import com.example.myapplication.ui.search.FilterSheet;
import com.example.myapplication.ui.StackedRow;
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

import java.util.List;
import java.util.Locale;

public class MapFragment extends Fragment {

    private static final int MAX_BADGE = 9;
    private static final int SHORT_SCREEN_DP = 480;
    private static final int WIDE_SCREEN_DP = 640;
    /** How long the phone listens after "Shake" is tapped. */
    private static final long LISTEN_MILLIS = 20_000;
    private static final float WOBBLE_DEGREES = 14;
    private static final long WOBBLE_MILLIS = 140;
    /** Waits until the user stops typing before the markers change. */
    private static final long TYPING_PAUSE_MILLIS = 400;

    private final PermissionHelper permissionHelper =
            new PermissionHelper(this, this::onPermissionResult);

    private FragmentMapBinding binding;
    private MapViewModel viewModel;
    private LocationProvider locationProvider;
    private ShakeDetector shakeDetector;
    /** Not a view's postDelayed: a view is already detached in onDestroyView. */
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable shakeTimeout = this::onShakeTimeout;
    private final Runnable applyQuery = () -> applyQuery(false);
    /** Open while the phone listens for a shake. */
    @Nullable
    private AlertDialog shakeDialog;
    @Nullable
    private ObjectAnimator wobble;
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
            map = new SpotMapController(requireContext(), mapLibreMap, viewModel.getCamera(),
                    this::showSpotCard);
            map.setRadius(filter().maxDistanceMetres);
            showNearby(viewModel.getNearby().getValue());
            SearchCentre centre = viewModel.getCentre().getValue();
            if (centre != null) {
                map.setCentre(centre);
                lastKind = centre.kind;
                if (viewModel.getCamera() == null) {
                    map.moveTo(centre);
                }
            }
        });
    }

    private void setUpButtons() {
        binding.recenterButton.setOnClickListener(v -> recenter());
        binding.refreshButton.setOnClickListener(v -> retry());
        setUpSearchField();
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
        boolean canShake = shakeDetector.isAvailable();
        binding.surpriseButton.setOnClickListener(v -> onShakeButton());
        binding.surpriseButton.setText(canShake ? R.string.action_shake : R.string.action_surprise);
        if (!canShake) {
            binding.surpriseButton.setIcon(null);
        }
        binding.shakeHint.setText(canShake ? R.string.map_shake_hint : R.string.map_no_shake_hint);
        Configuration screen = getResources().getConfiguration();
        if (screen.screenHeightDp < SHORT_SCREEN_DP
                && screen.screenWidthDp / screen.fontScale > WIDE_SCREEN_DP) {
            sideBySide(binding.topPair);
            sideBySide(binding.filterPair);
            sideBySide(binding.bottomPair);
        }
        if (StackedRow.needed(requireContext())) {
            binding.shakePicture.setVisibility(View.GONE); // Leaves more room for the words.
        }
        setUpUnreadBadge();
    }

    /** On its side, a phone would otherwise have no height left for the map. */
    private static void sideBySide(LinearLayout pair) {
        pair.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < pair.getChildCount(); i++) {
            ViewGroup.LayoutParams old = pair.getChildAt(i).getLayoutParams();
            LinearLayout.LayoutParams half = new LinearLayout.LayoutParams(
                    (ViewGroup.MarginLayoutParams) old);
            half.width = 0;
            half.weight = 1;
            pair.getChildAt(i).setLayoutParams(half);
        }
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

    /** Typing shows the matching spots on this map instead of opening Search. */
    private void setUpSearchField() {
        binding.mapQuery.setText(filter().query);
        binding.mapQuery.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence text, int start, int count, int after) {
                // Only the final text matters.
            }

            @Override
            public void onTextChanged(CharSequence text, int start, int before, int count) {
                // Only the final text matters.
            }

            @Override
            public void afterTextChanged(Editable text) {
                handler.removeCallbacks(applyQuery);
                if (!text.toString().equals(filter().query)) {
                    handler.postDelayed(applyQuery, TYPING_PAUSE_MILLIS);
                }
            }
        });
        binding.mapQuery.setOnEditorActionListener((field, action, event) -> {
            if (action != EditorInfo.IME_ACTION_SEARCH) {
                return false;
            }
            handler.removeCallbacks(applyQuery);
            applyQuery(true);
            InputMethodManager keyboard = (InputMethodManager) requireContext()
                    .getSystemService(Context.INPUT_METHOD_SERVICE);
            keyboard.hideSoftInputFromWindow(field.getWindowToken(), 0);
            field.clearFocus();
            return true;
        });
    }

    /** @param always also moves the map if the words did not change */
    private void applyQuery(boolean always) {
        if (binding == null) {
            return;
        }
        Editable text = binding.mapQuery.getText();
        String query = text == null ? "" : text.toString().trim();
        boolean changed = !query.equals(filter().query);
        if (changed) {
            viewModel.setFilter(filter().withQuery(query));
        }
        List<SpotItem> matches = viewModel.spotsOnMap();
        if (map != null && !query.isEmpty() && !matches.isEmpty() && (changed || always)) {
            map.fitTo(matches);
        }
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
        String query = filter().query;
        binding.noMatch.setText(query.isEmpty() ? getString(R.string.map_no_match)
                : getString(R.string.map_no_match_query, query));
        if (map != null) {
            map.setSpots(spots);
        }
    }

    private void setUpFilterChips() {
        // The view model remembers the choices, also when they are changed on Search.
        binding.filterChips.setSaveFromParentEnabled(false);
        // Clicks only, so that showing the current choice does not count as a new one.
        // Distance and price can be any value, so both open the sheet to choose one.
        binding.chipDistance.setOnClickListener(v -> openFilters());
        binding.chipPrice.setOnClickListener(v -> openFilters());
        binding.chipHalal.setOnClickListener(v -> viewModel.setFilter(filter()
                .withHalal(binding.chipHalal.isChecked() ? HalalStatus.HALAL : null)));
        viewModel.getFilter().observe(getViewLifecycleOwner(), filter -> {
            Context context = requireContext();
            binding.chipDistance.setChecked(true);
            binding.chipDistance.setText(getString(R.string.filter_within,
                    SpotText.radius(context, filter.maxDistanceMetres)));
            binding.chipPrice.setChecked(filter.maxPriceSen != null);
            binding.chipPrice.setText(filter.maxPriceSen == null
                    ? getString(R.string.price_any)
                    : SpotText.maxPrice(context, filter.maxPriceSen));
            Editable shown = binding.mapQuery.getText();
            if (shown == null || !shown.toString().trim().equals(filter.query)) {
                binding.mapQuery.setText(filter.query); // Changed on Search.
            }
            if (map != null) {
                map.setRadius(filter.maxDistanceMetres);
            }
            binding.chipHalal.setChecked(filter.halal == HalalStatus.HALAL);
            showCardRoom(false); // Its marker may be gone.
            showMarkers();
        });
    }

    /** A tap must not toggle the chip; the sheet decides what it shows. */
    private void openFilters() {
        showFilterChips();
        FilterSheet.show(getChildFragmentManager());
    }

    private void showFilterChips() {
        SpotFilter current = filter();
        binding.chipDistance.setChecked(true);
        binding.chipPrice.setChecked(current.maxPriceSen != null);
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
        showCardRoom(spot != null);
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

    /** With large text the card needs the height of the row below the map. */
    private void showCardRoom(boolean cardShown) {
        binding.spotCard.setVisibility(cardShown ? View.VISIBLE : View.GONE);
        binding.shakeRow.setVisibility(
                cardShown && StackedRow.needed(requireContext()) ? View.GONE : View.VISIBLE);
    }

    // ---------- Shake ----------

    /**
     * The phone only listens for a shake after "Shake" is tapped, so walking around with the map
     * open never picks a spot by accident.
     */
    private void onShakeButton() {
        if (!shakeDetector.isAvailable()) {
            surprise();
        } else if (viewModel.spotsOnMap().isEmpty()) {
            showSurpriseProblem();
        } else {
            startListening();
        }
    }

    private void startListening() {
        if (shakeDialog != null) {
            return; // Two quick taps.
        }
        DialogShakeBinding views = DialogShakeBinding.inflate(getLayoutInflater());
        // Animators follow the "Remove animations" setting by themselves.
        wobble = ObjectAnimator.ofFloat(views.shakePhone, View.ROTATION,
                -WOBBLE_DEGREES, WOBBLE_DEGREES);
        wobble.setDuration(WOBBLE_MILLIS);
        wobble.setRepeatCount(ValueAnimator.INFINITE);
        wobble.setRepeatMode(ValueAnimator.REVERSE);
        wobble.start();
        shakeDialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(views.getRoot())
                .setNegativeButton(R.string.action_cancel, null)
                .setOnDismissListener(dialog -> stopListening())
                .show();
        shakeDetector.start();
        handler.postDelayed(shakeTimeout, LISTEN_MILLIS);
    }

    private void stopListening() {
        shakeDetector.stop();
        handler.removeCallbacks(shakeTimeout);
        if (wobble != null) {
            wobble.cancel();
            wobble = null;
        }
        shakeDialog = null;
    }

    private void onShakeTimeout() {
        if (shakeDialog != null) {
            shakeDialog.dismiss();
        }
        if (binding != null) {
            Snackbar.make(binding.getRoot(), R.string.shake_prompt_timeout,
                    Snackbar.LENGTH_LONG).show();
        }
    }

    private void onShake() {
        if (shakeDialog == null || !isResumed()) {
            return;
        }
        shakeDialog.dismiss();
        surprise();
    }

    private void surprise() {
        Haptics.pulse(requireContext());
        SpotItem spot = viewModel.surprise(null);
        if (spot != null) {
            NavHostFragment.findNavController(this).navigate(R.id.shakeResultFragment,
                    ShakeResultFragment.arguments(spot.getSpotKey()));
        } else {
            showSurpriseProblem();
        }
    }

    private void showSurpriseProblem() {
        NearbyResult result = viewModel.getNearby().getValue().result;
        if (result == null || result.items.isEmpty()) {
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

    // ---------- MapView lifecycle ----------

    @Override
    public void onStart() {
        super.onStart();
        binding.mapView.onStart();
    }

    @Override
    public void onPause() {
        if (shakeDialog != null) {
            shakeDialog.dismiss(); // Also stops listening.
        }
        locationProvider.stopUpdates();
        binding.mapView.onPause();
        super.onPause();
    }

    @Override
    public void onStop() {
        if (map != null) {
            viewModel.setCamera(map.getCamera());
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
        if (shakeDialog != null) {
            shakeDialog.setOnDismissListener(null);
            shakeDialog.dismiss();
        }
        stopListening();
        handler.removeCallbacks(applyQuery);
        binding.mapView.onDestroy();
        map = null;
        binding = null;
    }
}
