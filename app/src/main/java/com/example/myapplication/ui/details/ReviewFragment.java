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

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.databinding.FragmentReviewBinding;
import com.example.myapplication.ui.ErrorText;
import com.example.myapplication.ui.PhotoField;
import com.example.myapplication.util.AccountInput;
import com.example.myapplication.viewmodel.MapViewModel;
import com.example.myapplication.viewmodel.Outcome;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

/** The signed-in user's own review of one spot. Its only argument is the spot key. */
public class ReviewFragment extends Fragment {

    private static final String ARG_SPOT_KEY = "spotKey";
    private static final int MAX_COMMENT_LENGTH = 500;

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
        MapViewModel map = new ViewModelProvider(requireActivity()).get(MapViewModel.class);
        String spotKey = requireArguments().getString(ARG_SPOT_KEY);
        String uid = new AuthRepository(requireContext()).getUid();
        if (spotKey == null || uid == null) {
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        binding.form.setVisibility(View.GONE);
        binding.progress.setVisibility(View.VISIBLE);
        viewModel().getLoaded().observe(getViewLifecycleOwner(), this::showLoaded);
        viewModel().getOutcome().observe(getViewLifecycleOwner(), outcome -> render(outcome, map));
        viewModel().load(spotKey, uid, getResources().getDisplayMetrics().widthPixels);
        binding.submitButton.setOnClickListener(v -> submit(spotKey, uid));
        binding.deleteButton.setOnClickListener(v -> confirmDelete(spotKey, uid));
        binding.rating.setOnRatingBarChangeListener((bar, rating, fromUser) -> showButtons());
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        showButtons();
    }

    private void showLoaded(@NonNull ReviewViewModel.Loaded loaded) {
        if (loaded.problem != null) {
            showMessage(getString(ErrorText.of(loaded.problem)));
            NavHostFragment.findNavController(this).popBackStack();
            return;
        }
        binding.progress.setVisibility(View.GONE);
        binding.form.setVisibility(View.VISIBLE);
        if (loaded.review == null) {
            return;
        }
        binding.title.setText(R.string.title_edit_review);
        binding.deleteButton.setVisibility(View.VISIBLE);
        if (viewModel().mustFillForm()) {
            binding.rating.setRating(loaded.review.getRating());
            binding.comment.setText(loaded.review.getComment());
        }
    }

    private void submit(String spotKey, String uid) {
        String comment = AccountInput.clean(binding.comment.getText());
        boolean tooLong = comment.length() > MAX_COMMENT_LENGTH;
        binding.commentLayout.setError(
                tooLong ? getString(R.string.error_spot_description) : null);
        if (tooLong) {
            return;
        }
        if (viewModel().photo.isWorking()) {
            showMessage(getString(R.string.photo_still_working));
            return;
        }
        viewModel().save(spotKey, uid, (int) binding.rating.getRating(),
                comment.isEmpty() ? null : comment);
    }

    private void confirmDelete(String spotKey, String uid) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.review_delete_title)
                .setMessage(R.string.review_delete_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete,
                        (dialog, which) -> viewModel().delete(spotKey, uid))
                .show();
    }

    private void render(@Nullable Outcome outcome, @NonNull MapViewModel map) {
        showButtons();
        if (outcome == null) {
            return;
        }
        binding.progress.setVisibility(outcome.working ? View.VISIBLE : View.GONE);
        if (outcome.problem != null) {
            showMessage(getString(ErrorText.of(outcome.problem)));
            viewModel().problemShown();
        } else if (!outcome.working) {
            map.reloadCommunity(); // The average rating has changed.
            showMessage(successText());
            NavHostFragment.findNavController(this).popBackStack();
        }
    }

    private String successText() {
        if (viewModel().isDeleting()) {
            return getString(R.string.review_deleted);
        }
        String done = getString(R.string.review_saved);
        int points = viewModel().getPointsAwarded();
        return points > 0 ? getString(R.string.points_awarded, done, points) : done;
    }

    /** Uses the activity's view, so the message stays when this screen closes. */
    private void showMessage(String message) {
        Snackbar.make(requireActivity().findViewById(R.id.nav_host), message,
                Snackbar.LENGTH_LONG).show();
    }

    private void showButtons() {
        boolean rated = binding.rating.getRating() >= 1;
        boolean idle = viewModel().getOutcome().getValue() == null;
        binding.submitButton.setEnabled(rated && idle);
        binding.deleteButton.setEnabled(idle);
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
