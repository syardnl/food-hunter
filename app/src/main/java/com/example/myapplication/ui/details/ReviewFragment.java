package com.example.myapplication.ui.details;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.databinding.FragmentReviewBinding;
import com.example.myapplication.ui.PhotoField;

/** The signed-in user's own review of one spot. Its only argument is the spot key. */
public class ReviewFragment extends Fragment {

    private static final String ARG_SPOT_KEY = "spotKey";

    private final PhotoField photoField = new PhotoField(this, () -> viewModel().photo);

    private FragmentReviewBinding binding;

    @NonNull
    static Bundle arguments(@NonNull String spotKey) {
        Bundle arguments = new Bundle();
        arguments.putString(ARG_SPOT_KEY, spotKey);
        return arguments;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentReviewBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.backButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
        photoField.bind(binding.photoField);
        binding.rating.setOnRatingBarChangeListener((bar, rating, fromUser) -> showButtons());
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        showButtons();
    }

    private void showButtons() {
        boolean rated = binding.rating.getRating() >= 1;
        binding.submitButton.setEnabled(rated);
        binding.ratingHint.setVisibility(rated ? View.INVISIBLE : View.VISIBLE);
    }

    @NonNull
    private ReviewViewModel viewModel() {
        return new ViewModelProvider(this).get(ReviewViewModel.class);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
