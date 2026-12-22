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
import com.example.myapplication.model.FoodKind;
import com.example.myapplication.model.SpotFilter;
import com.example.myapplication.ui.SpotText;
import com.example.myapplication.ui.StackedRow;
import com.example.myapplication.util.DistanceUtils;
import com.example.myapplication.viewmodel.MapViewModel;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/** Food type, rating and distance. Nothing changes until "Show results" is tapped. */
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
        binding.distanceAnywhere.setOnCheckedChangeListener((button, any) -> showChoices());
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
        binding.kindChips.check(chipFor(filter.kind));
        binding.ratingGood.setChecked(filter.goodRatingOnly);
        binding.distanceAnywhere.setChecked(filter.isAnywhere());
        float km = filter.isAnywhere() ? SpotFilter.DEFAULT.maxDistanceMetres / 1000f
                : filter.maxDistanceMetres / 1000f;
        float step = binding.distanceSlider.getStepSize();
        km = Math.round(km / step) * step; // The slider only accepts whole steps.
        binding.distanceSlider.setValue(Math.max(binding.distanceSlider.getValueFrom(),
                Math.min(binding.distanceSlider.getValueTo(), km)));
        showChoices();
    }

    /** The values next to the headings, also for TalkBack. */
    private void showChoices() {
        boolean anywhere = binding.distanceAnywhere.isChecked();
        binding.distanceSlider.setEnabled(!anywhere);
        binding.distanceValue.setText(distanceText(selectedDistance()));
    }

    @NonNull
    private String distanceText(int metres) {
        return SpotText.distanceChoice(requireContext(), metres);
    }

    private static int metres(float km) {
        return Math.round(km * 1000);
    }

    /** The choices in the sheet, with the search text as it is on the screen behind it. */
    @NonNull
    private SpotFilter selected() {
        return viewModel.getFilter().getValue().withKind(selectedKind())
                .withGoodRatingOnly(binding.ratingGood.isChecked())
                .withMaxDistance(selectedDistance());
    }

    private static int chipFor(@Nullable FoodKind kind) {
        if (kind == null) {
            return R.id.kind_all;
        }
        switch (kind) {
            case CAFE:
                return R.id.kind_cafe;
            case FAST_FOOD:
                return R.id.kind_fast_food;
            case FOOD_COURT:
                return R.id.kind_food_court;
            case BAKERY:
                return R.id.kind_bakery;
            default:
                return R.id.kind_restaurant;
        }
    }

    @Nullable
    private FoodKind selectedKind() {
        int id = binding.kindChips.getCheckedChipId();
        for (FoodKind kind : FoodKind.values()) {
            if (chipFor(kind) == id) {
                return kind;
            }
        }
        return null;
    }

    private int selectedDistance() {
        return binding.distanceAnywhere.isChecked() ? SpotFilter.ANYWHERE
                : metres(binding.distanceSlider.getValue());
    }


    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
