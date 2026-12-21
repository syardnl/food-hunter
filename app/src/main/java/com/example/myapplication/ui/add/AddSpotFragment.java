package com.example.myapplication.ui.add;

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
import com.example.myapplication.databinding.FragmentAddSpotBinding;
import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.SpotDraft;
import com.example.myapplication.ui.PhotoField;
import com.example.myapplication.util.AccountInput;
import com.example.myapplication.util.SpotInput;
import com.google.android.material.textfield.TextInputLayout;

/** The form for a new community spot. */
public class AddSpotFragment extends Fragment {

    private final PhotoField photoField = new PhotoField(this, () -> viewModel().photo);

    private FragmentAddSpotBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentAddSpotBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.backButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
        photoField.bind(binding.photoField);
        binding.saveButton.setOnClickListener(v -> readForm(null));
        binding.priceUnknown.setOnCheckedChangeListener((box, unknown) -> showPriceFields());
    }

    @NonNull
    private AddSpotViewModel viewModel() {
        return new ViewModelProvider(this).get(AddSpotViewModel.class);
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        showPriceFields();
    }

    private void showPriceFields() {
        boolean known = !binding.priceUnknown.isChecked();
        binding.priceMinLayout.setEnabled(known);
        binding.priceMaxLayout.setEnabled(known);
        if (!known) {
            binding.priceMinLayout.setError(null);
            binding.priceMaxLayout.setError(null);
        }
    }

    /** Returns null after marking what is wrong. */
    @Nullable
    private SpotDraft readForm(@Nullable double[] location) {
        String name = AccountInput.cleanName(binding.name.getText());
        String description = AccountInput.clean(binding.description.getText());
        SpotInput.Result result = SpotInput.check(name, description,
                binding.priceUnknown.isChecked(), String.valueOf(binding.priceMin.getText()),
                String.valueOf(binding.priceMax.getText()), location != null);
        showError(binding.nameLayout, result.nameError);
        showError(binding.descriptionLayout, result.descriptionError);
        showError(binding.priceMinLayout, result.priceMinError);
        showError(binding.priceMaxLayout, result.priceMaxError);
        if (result.locationError != 0) {
            binding.locationText.setText(result.locationError);
            binding.locationText.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.error));
        }
        if (!result.isValid()) {
            return null;
        }
        return new SpotDraft(name, description.isEmpty() ? null : description,
                result.priceMinSen, result.priceMaxSen, selectedHalal(), location[0],
                location[1]);
    }

    private void showError(TextInputLayout field, @StringRes int message) {
        field.setError(message == 0 ? null : getString(message));
    }

    @NonNull
    private HalalStatus selectedHalal() {
        int id = binding.halal.getCheckedRadioButtonId();
        return id == R.id.halal_yes ? HalalStatus.HALAL
                : id == R.id.halal_no ? HalalStatus.NON_HALAL : HalalStatus.UNKNOWN;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
