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
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.databinding.FragmentSearchBinding;
import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.PriceBand;
import com.example.myapplication.model.SpotFilter;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.ui.CreditsDialog;
import com.example.myapplication.ui.EmptyState;
import com.example.myapplication.ui.NearbyMessage;
import com.example.myapplication.ui.NearbyMessageView;
import com.example.myapplication.ui.auth.AccountGate;
import com.example.myapplication.ui.auth.PendingAction;
import com.example.myapplication.ui.details.SpotDetailFragment;
import com.example.myapplication.util.SpotFilters;
import com.example.myapplication.viewmodel.MapViewModel;

import java.util.Collections;
import java.util.List;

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
            showSelectedChips(filter);
            showResults();
        });
    }

    private void setUpFilters() {
        // The view model remembers the choices, also when they are changed on the map.
        binding.filters.setSaveFromParentEnabled(false);
        setUpChips();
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

    private void setUpChips() {
        showSelectedChips(filter());
        binding.priceChips.setOnCheckedStateChangeListener((group, ids) ->
                viewModel.setFilter(filter().withPrice(selectedPrice())));
        binding.halalChips.setOnCheckedStateChangeListener((group, ids) ->
                viewModel.setFilter(filter().withHalal(selectedHalal())));
        binding.distanceChips.setOnCheckedStateChangeListener((group, ids) ->
                viewModel.setFilter(filter().withMaxDistance(selectedDistance())));
        binding.sortChips.setOnCheckedStateChangeListener((group, ids) ->
                viewModel.setFilter(filter().withSort(selectedSort())));
    }

    /** Does nothing for chips that are already selected, so this cannot loop. */
    private void showSelectedChips(@NonNull SpotFilter filter) {
        binding.priceChips.check(filter.price == PriceBand.UP_TO_RM7 ? R.id.price_up_to_rm7
                : filter.price == PriceBand.RM7_01_TO_RM15 ? R.id.price_middle
                : filter.price == PriceBand.ABOVE_RM15 ? R.id.price_above_rm15
                : R.id.price_any);
        binding.halalChips.check(filter.halal == HalalStatus.HALAL ? R.id.halal_only
                : filter.halal == HalalStatus.NON_HALAL ? R.id.halal_non : R.id.halal_all);
        binding.distanceChips.check(filter.maxDistanceMetres == 500 ? R.id.distance_500
                : filter.maxDistanceMetres == 1000 ? R.id.distance_1000 : R.id.distance_3000);
        binding.sortChips.check(filter.sort == SpotFilter.Sort.CHEAPEST ? R.id.sort_by_cheapest
                : filter.sort == SpotFilter.Sort.BEST_RATED ? R.id.sort_by_rating
                : R.id.sort_by_nearest);
    }

    @Nullable
    private PriceBand selectedPrice() {
        int id = binding.priceChips.getCheckedChipId();
        return id == R.id.price_up_to_rm7 ? PriceBand.UP_TO_RM7
                : id == R.id.price_middle ? PriceBand.RM7_01_TO_RM15
                : id == R.id.price_above_rm15 ? PriceBand.ABOVE_RM15 : null;
    }

    @Nullable
    private HalalStatus selectedHalal() {
        int id = binding.halalChips.getCheckedChipId();
        return id == R.id.halal_only ? HalalStatus.HALAL
                : id == R.id.halal_non ? HalalStatus.NON_HALAL : null;
    }

    private int selectedDistance() {
        int id = binding.distanceChips.getCheckedChipId();
        return id == R.id.distance_500 ? 500 : id == R.id.distance_1000 ? 1000
                : SpotFilter.DEFAULT.maxDistanceMetres;
    }

    @NonNull
    private SpotFilter.Sort selectedSort() {
        int id = binding.sortChips.getCheckedChipId();
        return id == R.id.sort_by_cheapest ? SpotFilter.Sort.CHEAPEST
                : id == R.id.sort_by_rating ? SpotFilter.Sort.BEST_RATED
                : SpotFilter.Sort.NEAREST;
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
