package com.example.myapplication.ui.details;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.data.Photo;
import com.example.myapplication.data.PhotoRepository;
import com.example.myapplication.databinding.FragmentSpotDetailBinding;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.ui.CreditsDialog;
import com.example.myapplication.ui.ErrorText;
import com.example.myapplication.ui.PhotoViews;
import com.example.myapplication.ui.SpotText;
import com.example.myapplication.ui.add.AddSpotFragment;
import com.example.myapplication.ui.auth.AccountGate;
import com.example.myapplication.ui.auth.PendingAction;
import com.example.myapplication.util.Directions;
import com.example.myapplication.viewmodel.MapViewModel;
import com.example.myapplication.viewmodel.Outcome;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

/** Everything about one spot. Its only argument is the canonical spot key. */
public class SpotDetailFragment extends Fragment {

    private static final String ARG_SPOT_KEY = "spotKey";

    private FragmentSpotDetailBinding binding;
    private final PhotoRepository photos = new PhotoRepository();
    private MapViewModel mapViewModel;
    private SpotDetailViewModel viewModel;

    @NonNull
    public static Bundle arguments(@NonNull String spotKey) {
        Bundle arguments = new Bundle();
        arguments.putString(ARG_SPOT_KEY, spotKey);
        return arguments;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentSpotDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        mapViewModel = new ViewModelProvider(requireActivity()).get(MapViewModel.class);
        viewModel = new ViewModelProvider(this).get(SpotDetailViewModel.class);
        binding.backButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
        CreditsDialog.showOnClick(binding.credits);
        binding.shareButton.setOnClickListener(v -> showMessage(R.string.coming_later));
        binding.shareQrButton.setOnClickListener(v -> showMessage(R.string.coming_later));
        onAccountClick(binding.favouriteButton, PendingAction.FAVOURITE);
        onAccountClick(binding.checkInButton, PendingAction.CHECK_IN);
        onAccountClick(binding.writeReviewButton, PendingAction.WRITE_REVIEW);
        binding.editButton.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.editSpotFragment, AddSpotFragment.editArguments(spotKey())));
        viewModel.getDeletion().observe(getViewLifecycleOwner(), this::renderDeletion);
        AccountGate.onReturn(this, R.id.spotDetailFragment, this::run);
        binding.retryButton.setOnClickListener(v -> viewModel.load(spotKey()));
        viewModel.getState().observe(getViewLifecycleOwner(), this::render);
        viewModel.load(spotKey());
    }

    @Nullable
    private String spotKey() {
        return getArguments() == null ? null : getArguments().getString(ARG_SPOT_KEY);
    }

    private void onAccountClick(View button, PendingAction action) {
        button.setOnClickListener(v -> {
            if (AccountGate.check(requireActivity(), action)) {
                run(action);
            }
        });
    }

    /** Runs right after the tap, or after a guest has signed in to do it. */
    private void run(@NonNull PendingAction action) {
        if (action == PendingAction.WRITE_REVIEW) {
            NavHostFragment.findNavController(this).navigate(R.id.reviewFragment,
                    ReviewFragment.arguments(spotKey()));
        } else {
            showMessage(R.string.coming_later);
        }
    }

    private void render(@NonNull SpotDetailViewModel.State state) {
        // What the map already knows is shown until the full answer arrives.
        SpotItem spot = state.spot == null && state.loading
                ? mapViewModel.findSpot(spotKey()) : state.spot;
        binding.progress.setVisibility(state.loading ? View.VISIBLE : View.GONE);
        binding.messagePanel.setVisibility(state.problem == null ? View.GONE : View.VISIBLE);
        binding.content.setVisibility(spot == null ? View.GONE : View.VISIBLE);
        binding.shareButton.setVisibility(spot == null ? View.INVISIBLE : View.VISIBLE);
        if (state.problem != null) {
            binding.message.setText(ErrorText.of(state.problem));
            binding.retryButton.setVisibility(state.isUnavailable() ? View.GONE : View.VISIBLE);
        }
        if (spot != null) {
            showSpot(mapViewModel.withDistance(spot));
        }
    }

    private void showSpot(@NonNull SpotItem spot) {
        Context context = requireContext();
        binding.name.setText(spot.getName());
        binding.priceDistance.setText(TextUtils.join(" · ", new String[]{
                SpotText.price(context, spot), SpotText.distance(context, spot)}));
        binding.halal.setText(SpotText.halal(context, spot));
        binding.rating.setText(getString(R.string.rating_label,
                SpotText.rating(context, spot, false)));
        binding.rating.setContentDescription(getString(R.string.rating_label,
                SpotText.rating(context, spot, true)));
        showOptional(binding.description, spot.getDescription());
        showOptional(binding.address, spot.getAddress());
        showOptional(binding.openingHours, spot.getOpeningHours() == null ? null
                : getString(R.string.spot_opening_hours, spot.getOpeningHours()));
        binding.source.setText(SpotText.source(context, spot));
        binding.credits.setVisibility(
                spot.getSource() == SpotSource.GEOAPIFY ? View.VISIBLE : View.GONE);
        binding.ownerActions.setVisibility(
                spot.isOwnedBy(new AuthRepository(context).getUid()) ? View.VISIBLE : View.GONE);
        Photo photo = Photo.ofSpot(spot);
        binding.deleteButton.setOnClickListener(v -> confirmDelete(spot));
        binding.photo.setContentDescription(photo == null ? getString(R.string.spot_no_photo)
                : getString(R.string.spot_photo, spot.getName()));
        PhotoViews.show(binding.photo, photo, photos,
                getResources().getDisplayMetrics().widthPixels);
        binding.directionsButton.setOnClickListener(v -> {
            if (!Directions.open(context, spot.getLatitude(), spot.getLongitude(),
                    spot.getName())) {
                showMessage(R.string.no_maps_app);
            }
        });
    }

    private void confirmDelete(SpotItem spot) {
        String uid = new AuthRepository(requireContext()).getUid();
        if (uid == null) {
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.spot_delete_title, spot.getName()))
                .setMessage(R.string.spot_delete_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_delete,
                        (dialog, which) -> viewModel.delete(spot.getSpotKey(), uid))
                .show();
    }

    private void renderDeletion(@Nullable Outcome deletion) {
        boolean working = deletion != null && deletion.working;
        binding.deleteButton.setEnabled(!working);
        binding.editButton.setEnabled(!working);
        if (deletion == null || working) {
            return;
        }
        if (deletion.problem != null) {
            showMessage(ErrorText.of(deletion.problem));
            viewModel.deletionProblemShown();
            return;
        }
        mapViewModel.reloadCommunity();
        Snackbar.make(requireActivity().findViewById(R.id.nav_host), R.string.spot_deleted,
                Snackbar.LENGTH_LONG).show();
        NavHostFragment.findNavController(this).popBackStack();
    }

    private static void showOptional(TextView view, @Nullable String text) {
        view.setText(text);
        view.setVisibility(TextUtils.isEmpty(text) ? View.GONE : View.VISIBLE);
    }

    private void showMessage(@StringRes int message) {
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
