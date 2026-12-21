package com.example.myapplication.ui.search;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import com.example.myapplication.R;
import com.example.myapplication.databinding.SheetFiltersBinding;
import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.PriceBand;
import com.example.myapplication.model.SpotFilter;
import com.example.myapplication.ui.StackedRow;
import com.example.myapplication.viewmodel.MapViewModel;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/** Price, halal, distance and sort. Nothing changes until "Show results" is tapped. */
public class FilterSheet extends BottomSheetDialogFragment {

    private static final String TAG = "filters";
    private static final String KEY_CHOICES = "choices";

    private SheetFiltersBinding binding;
    private MapViewModel viewModel;

    public static void show(@NonNull FragmentManager manager) {
        if (manager.findFragmentByTag(TAG) == null) { // Two quick taps.
            new FilterSheet().showNow(manager, TAG);
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        // Opens fully, because the buttons are at the bottom.
        dialog.getBehavior().setSkipCollapsed(true);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = SheetFiltersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MapViewModel.class);
        StackedRow.apply(binding.buttons);
        binding.resetButton.setOnClickListener(v -> select(SpotFilter.DEFAULT));
        binding.showResultsButton.setOnClickListener(v -> {
            viewModel.setFilter(selected());
            dismiss();
        });
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        String[] choices = savedInstanceState == null ? null
                : savedInstanceState.getStringArray(KEY_CHOICES);
        select(choices == null ? viewModel.getFilter().getValue()
                : SpotFilter.fromSaved(choices));
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (binding != null) {
            outState.putStringArray(KEY_CHOICES, selected().toSaved());
        }
    }

    private void select(@NonNull SpotFilter filter) {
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

    /** The choices in the sheet, with the search text as it is on the screen behind it. */
    @NonNull
    private SpotFilter selected() {
        return viewModel.getFilter().getValue().withPrice(selectedPrice())
                .withHalal(selectedHalal()).withMaxDistance(selectedDistance())
                .withSort(selectedSort());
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
