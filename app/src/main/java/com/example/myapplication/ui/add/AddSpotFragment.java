package com.example.myapplication.ui.add;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.databinding.FragmentAddSpotBinding;

/** The form for a new community spot. */
public class AddSpotFragment extends Fragment {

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
        binding.priceUnknown.setOnCheckedChangeListener((box, unknown) -> showPriceFields());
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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
