package com.example.myapplication.ui.search;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.databinding.FragmentSearchBinding;
import com.example.myapplication.databinding.ItemFilterChipBinding;
import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.PriceBand;
import com.example.myapplication.model.SpotFilter;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.ui.CreditsDialog;
import com.example.myapplication.ui.EmptyState;
import com.example.myapplication.ui.NearbyMessage;
import com.example.myapplication.ui.NearbyMessageView;
import com.example.myapplication.ui.StackedRow;
import com.example.myapplication.ui.auth.AccountGate;
import com.example.myapplication.ui.auth.PendingAction;
import com.example.myapplication.ui.details.SpotDetailFragment;
import com.example.myapplication.util.SpotFilters;
import com.example.myapplication.viewmodel.MapViewModel;
import com.google.android.material.chip.Chip;

import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/** Lists the spots that the map has loaded. It never starts a search by itself. */
public class SearchFragment extends Fragment {

    private static final long TYPING_PAUSE_MILLIS = 300;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable applyQuery = this::applyQuery;

    private FragmentSearchBinding binding;
    private MapViewModel viewModel;
    private SpotAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentSearchBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MapViewModel.class);
        adapter = new SpotAdapter(spot -> NavHostFragment.findNavController(this).navigate(
                R.id.spotDetailFragment, SpotDetailFragment.arguments(spot.getSpotKey())));
        binding.results.setAdapter(adapter);
        binding.results.setItemAnimator(null);
        setUpFilters();
        CreditsDialog.showOnClick(binding.credits);
        viewModel.getNearby().observe(getViewLifecycleOwner(), nearby -> {
            NearbyMessageView.render(binding.nearby, nearby, viewModel::refresh, this::addSpot);
            showResults();
        });
        viewModel.getFilter().observe(getViewLifecycleOwner(), filter -> {
            showFilter(filter);
            showResults();
        });
    }

    private void setUpFilters() {
        // The view model remembers the choices, also when they are changed on the map.
        binding.filters.setSaveFromParentEnabled(false);
        StackedRow.apply(binding.filterRow);
        View.OnClickListener openSheet = v -> FilterSheet.show(getChildFragmentManager());
        binding.filtersButton.setOnClickListener(openSheet);
        binding.sortButton.setOnClickListener(openSheet);
        binding.query.setText(filter().query);
        binding.query.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                // Only the final text matters.
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                // Only the final text matters.
            }

            @Override
            public void afterTextChanged(Editable text) {
                handler.removeCallbacks(applyQuery);
                handler.postDelayed(applyQuery, TYPING_PAUSE_MILLIS);
            }
        });
    }

    private void showFilter(@NonNull SpotFilter filter) {
        int active = filter.activeCount();
        binding.filtersButton.setText(active == 0 ? getString(R.string.filters)
                : getString(R.string.filters_active, active));
        binding.filtersButton.setContentDescription(active == 0 ? null
                : getString(R.string.filters_active_spoken, active));
        binding.sortButton.setText(getString(R.string.sort_current, getString(
                filter.sort == SpotFilter.Sort.CHEAPEST ? R.string.sort_cheapest
                        : filter.sort == SpotFilter.Sort.BEST_RATED ? R.string.sort_best_rated
                        : R.string.sort_nearest)));
        binding.activeFilters.removeAllViews();
        binding.activeFilters.setVisibility(active == 0 ? View.GONE : View.VISIBLE);
        if (filter.price != null) {
            addChip(getString(filter.price == PriceBand.UP_TO_RM7
                    ? R.string.price_band_up_to_rm7
                    : filter.price == PriceBand.RM7_01_TO_RM15 ? R.string.price_band_middle
                    : R.string.price_band_above_rm15), () -> filter().withPrice(null));
        }
        if (filter.halal != null) {
            addChip(getString(filter.halal == HalalStatus.HALAL ? R.string.halal_filter_halal
                    : R.string.halal_filter_non_halal), () -> filter().withHalal(null));
        }
        if (filter.maxDistanceMetres != SpotFilter.DEFAULT.maxDistanceMetres) {
            addChip(getString(R.string.filter_within, getString(
                            filter.maxDistanceMetres == 500 ? R.string.distance_500m
                                    : R.string.distance_1km)),
                    () -> filter().withMaxDistance(SpotFilter.DEFAULT.maxDistanceMetres));
        }
    }

    /** The whole chip removes the filter, because its cross alone is too small to hit. */
    private void addChip(String text, Supplier<SpotFilter> without) {
        Chip chip = ItemFilterChipBinding.inflate(getLayoutInflater(), binding.activeFilters,
                true).getRoot();
        chip.setText(text);
        chip.setCloseIconContentDescription(getString(R.string.filter_remove, text));
        View.OnClickListener remove = v -> viewModel.setFilter(without.get());
        chip.setOnClickListener(remove);
        chip.setOnCloseIconClickListener(remove);
        ViewCompat.replaceAccessibilityAction(chip, AccessibilityActionCompat.ACTION_CLICK,
                getString(R.string.filter_remove, text), null);
    }

    private void applyQuery() {
        viewModel.setFilter(filter().withQuery(String.valueOf(binding.query.getText())));
    }

    @NonNull
    private SpotFilter filter() {
        return viewModel.getFilter().getValue();
    }

    private void clearFilters() {
        binding.query.setText("");
        viewModel.setFilter(SpotFilter.DEFAULT);
    }

    private void addSpot() {
        if (AccountGate.check(requireActivity(), PendingAction.OPEN_ADD)) {
            NavHostFragment.findNavController(this).navigate(R.id.addSpotFragment, null,
                    new NavOptions.Builder().setPopUpTo(R.id.mapFragment, false).build());
        }
    }

    private void showResults() {
        MapViewModel.Nearby nearby = viewModel.getNearby().getValue();
        binding.resultsButton.setVisibility(View.GONE);
        binding.resultsCount.setVisibility(View.VISIBLE);
        binding.emptyScroll.setVisibility(View.GONE);
        if (nearby.result == null) {
            adapter.submitList(Collections.emptyList());
            binding.resultsCount.setText(nearby.loading ? "" : getString(
                    R.string.search_open_map_first));
            if (!nearby.loading) {
                showButton(R.string.action_open_map, () -> NavHostFragment
                        .findNavController(this).popBackStack(R.id.mapFragment, false));
            }
            return;
        }
        List<SpotItem> all = nearby.result.items;
        List<SpotItem> shown = SpotFilters.apply(all, filter());
        adapter.submitList(shown);
        if (shown.isEmpty()) {
            binding.resultsCount.setVisibility(View.GONE);
            showEmpty(nearby);
            return;
        }
        binding.resultsCount.setText(
                getString(R.string.search_count, shown.size(), all.size()));
    }

    private void showEmpty(@NonNull MapViewModel.Nearby nearby) {
        if (!nearby.result.items.isEmpty()) {
            binding.emptyScroll.setVisibility(View.VISIBLE);
            EmptyState.show(binding.empty, R.string.search_no_match,
                    R.string.search_no_match_hint, R.string.action_clear_filters,
                    this::clearFilters);
        } else if (!nearby.loading
                && NearbyMessage.of(nearby.result) == NearbyMessage.EMPTY) {
            // Takes the place of the short message that the map shows.
            binding.nearby.nearbyMessage.setVisibility(View.GONE);
            binding.emptyScroll.setVisibility(View.VISIBLE);
            EmptyState.show(binding.empty, R.string.nearby_empty, R.string.nearby_empty_hint,
                    R.string.action_add_hidden_gem, this::addSpot);
        }
        // Otherwise the nearby message says what went wrong, or the search is still running.
    }

    private void showButton(int text, @NonNull Runnable onClick) {
        binding.resultsButton.setVisibility(View.VISIBLE);
        binding.resultsButton.setText(text);
        binding.resultsButton.setOnClickListener(v -> onClick.run());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        handler.removeCallbacks(applyQuery);
        binding = null;
    }
}
