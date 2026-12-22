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
import com.example.myapplication.model.SpotFilter;
import com.example.myapplication.ui.SpotText;
import com.example.myapplication.ui.StackedRow;
import com.example.myapplication.util.DistanceUtils;
import com.example.myapplication.viewmodel.MapViewModel;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/** Price, halal, distance and sort. Nothing changes until "Show results" is tapped. */
public class FilterSheet extends BottomSheetDialogFragment {

    private static final String TAG = "filters";
    private static final String KEY_CHOICES = "choices";
    private static final int MIN_PRICE_RM = 1;
    private static final int MAX_PRICE_RM = 50;
    private static final int SUGGESTED_PRICE_RM = 7;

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
        binding.priceSlider.setValueFrom(MIN_PRICE_RM);
        binding.priceSlider.setValueTo(MAX_PRICE_RM);
        binding.priceSlider.setLabelFormatter(value -> priceText(Math.round(value)));
        binding.priceSlider.addOnChangeListener((slider, value, fromUser) -> showChoices());
        binding.priceAny.setOnCheckedChangeListener((button, any) -> showChoices());
        binding.distanceSlider.setValueFrom((float) (DistanceUtils.MIN_RADIUS_METRES / 1000));
        binding.distanceSlider.setValueTo((float) (DistanceUtils.MAX_RADIUS_METRES / 1000));
        binding.distanceSlider.setLabelFormatter(value -> distanceText(metres(value)));
        binding.distanceSlider.addOnChangeListener((slider, value, fromUser) -> showChoices());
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
        binding.priceAny.setChecked(filter.maxPriceSen == null);
        int ringgit = filter.maxPriceSen == null ? SUGGESTED_PRICE_RM
                : Math.round(filter.maxPriceSen / 100f);
        binding.priceSlider.setValue(Math.max(MIN_PRICE_RM, Math.min(MAX_PRICE_RM, ringgit)));
        binding.halalChips.check(filter.halal == HalalStatus.HALAL ? R.id.halal_only
                : filter.halal == HalalStatus.NON_HALAL ? R.id.halal_non : R.id.halal_all);
        float km = filter.maxDistanceMetres / 1000f;
        float step = binding.distanceSlider.getStepSize();
        km = Math.round(km / step) * step; // The slider only accepts whole steps.
        binding.distanceSlider.setValue(Math.max(binding.distanceSlider.getValueFrom(),
                Math.min(binding.distanceSlider.getValueTo(), km)));
        binding.sortChips.check(filter.sort == SpotFilter.Sort.CHEAPEST ? R.id.sort_by_cheapest
                : filter.sort == SpotFilter.Sort.BEST_RATED ? R.id.sort_by_rating
                : R.id.sort_by_nearest);
        showChoices();
    }

    /** The values next to the headings, also for TalkBack. */
    private void showChoices() {
        boolean any = binding.priceAny.isChecked();
        binding.priceSlider.setEnabled(!any);
        binding.priceValue.setText(any ? getString(R.string.price_any)
                : priceText(Math.round(binding.priceSlider.getValue())));
        binding.distanceValue.setText(distanceText(metres(binding.distanceSlider.getValue())));
    }

    @NonNull
    private String priceText(int ringgit) {
        return SpotText.maxPrice(requireContext(), ringgit * 100);
    }

    @NonNull
    private String distanceText(int metres) {
        return getString(R.string.filter_within, SpotText.radius(requireContext(), metres));
    }

    private static int metres(float km) {
        return Math.round(km * 1000);
    }

    /** The choices in the sheet, with the search text as it is on the screen behind it. */
    @NonNull
    private SpotFilter selected() {
        return viewModel.getFilter().getValue().withMaxPrice(selectedPrice())
                .withHalal(selectedHalal()).withMaxDistance(selectedDistance())
                .withSort(selectedSort());
    }

    @Nullable
    private Integer selectedPrice() {
        return binding.priceAny.isChecked() ? null
                : Math.round(binding.priceSlider.getValue()) * 100;
    }

    @Nullable
    private HalalStatus selectedHalal() {
        int id = binding.halalChips.getCheckedChipId();
        return id == R.id.halal_only ? HalalStatus.HALAL
                : id == R.id.halal_non ? HalalStatus.NON_HALAL : null;
    }

    private int selectedDistance() {
        return metres(binding.distanceSlider.getValue());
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
