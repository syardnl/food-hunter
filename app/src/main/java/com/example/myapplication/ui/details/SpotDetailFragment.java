package com.example.myapplication.ui.details;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.PopupMenu;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.data.Photo;
import com.example.myapplication.data.PhotoRepository;
import com.example.myapplication.data.RewardRepository;
import com.example.myapplication.databinding.DialogCheckInBinding;
import com.example.myapplication.databinding.FragmentSpotDetailBinding;
import com.example.myapplication.databinding.ItemReviewBinding;
import com.example.myapplication.model.PetMood;
import com.example.myapplication.model.PetStage;
import com.example.myapplication.model.Review;
import com.example.myapplication.model.ReviewItem;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.service.Haptics;
import com.example.myapplication.service.LocationProvider;
import com.example.myapplication.ui.CreditsDialog;
import com.example.myapplication.ui.navigate.NavigateFragment;
import com.example.myapplication.ui.ErrorText;
import com.example.myapplication.ui.Motion;
import com.example.myapplication.ui.PetText;
import com.example.myapplication.ui.PhotoViews;
import com.example.myapplication.ui.RewardText;
import com.example.myapplication.ui.SpotText;
import com.example.myapplication.ui.StackedRow;
import com.example.myapplication.ui.TimeLeft;
import com.example.myapplication.ui.add.AddSpotFragment;
import com.example.myapplication.ui.auth.AccountGate;
import com.example.myapplication.ui.auth.PendingAction;
import com.example.myapplication.ui.qr.QrShareDialog;
import com.example.myapplication.util.CheckInRules;
import com.example.myapplication.util.GameRules;
import com.example.myapplication.util.PermissionHelper;
import com.example.myapplication.util.RankRules;
import com.example.myapplication.util.SpotKeys;
import com.example.myapplication.viewmodel.MapViewModel;
import com.example.myapplication.viewmodel.Outcome;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/** Everything about one spot. Its only argument is the canonical spot key. */
public class SpotDetailFragment extends Fragment {

    private static final String ARG_SPOT_KEY = "spotKey";
    private static final String KEY_REVIEWS_SHOWN = "reviewsShown";
    private static final String KEY_CHECKED_IN = "checkedInDialogShown";
    private static final int REVIEWS_STEP = 10;
    private static final long BUTTON_UPDATE_MILLIS = 15_000;

    private final PermissionHelper permission =
            new PermissionHelper(this, this::onLocationAccess);

    private FragmentSpotDetailBinding binding;
    private final PhotoRepository photos = new PhotoRepository();
    private MapViewModel mapViewModel;
    /** A few at a time, because every review can have a photo to download. */
    private int reviewsShown = REVIEWS_STEP;
    @Nullable
    private AlertDialog checkedInDialog;
    private boolean checkedInDialogShown;
    private SpotDetailViewModel viewModel;
    private CheckInViewModel checkIn;
    /**
     * Not the button's own postDelayed: the button is already detached in onDestroyView, and a
     * detached view cannot remove its callbacks.
     */
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable updateCheckInButton = this::showCheckInButton;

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
        if (savedInstanceState != null) {
            reviewsShown = savedInstanceState.getInt(KEY_REVIEWS_SHOWN, REVIEWS_STEP);
            checkedInDialogShown = savedInstanceState.getBoolean(KEY_CHECKED_IN);
        }
        viewModel = new ViewModelProvider(this).get(SpotDetailViewModel.class);
        binding.backButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
        CreditsDialog.showOnClick(binding.credits);
        onAccountClick(binding.favouriteButton, PendingAction.FAVOURITE);
        onAccountClick(binding.checkInButton, PendingAction.CHECK_IN);
        onAccountClick(binding.writeReviewButton, PendingAction.WRITE_REVIEW);
        StackedRow.apply(binding.reviewsRow);
        binding.reviewsRetryButton.setOnClickListener(v -> viewModel.loadReviews(spotKey()));
        binding.moreReviewsButton.setOnClickListener(v -> {
            reviewsShown += REVIEWS_STEP;
            showReviews(viewModel.getReviews().getValue());
        });
        viewModel.getReviews().observe(getViewLifecycleOwner(), this::showReviews);
        viewModel.getDeletion().observe(getViewLifecycleOwner(), this::renderDeletion);
        setUpFavourite();
        setUpCheckIn();
        AccountGate.onReturn(this, R.id.spotDetailFragment, action -> {
            if (action == PendingAction.FAVOURITE) {
                setFavourite(true); // The guest asked to save it, so never remove it here.
            } else {
                run(action);
            }
        });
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
        if (action == PendingAction.FAVOURITE) {
            setFavourite(!Boolean.TRUE.equals(viewModel.getFavourite().getValue()));
        } else if (action == PendingAction.WRITE_REVIEW) {
            NavHostFragment.findNavController(this).navigate(R.id.reviewFragment,
                    ReviewFragment.arguments(spotKey()));
        } else if (action == PendingAction.CHECK_IN) {
            startCheckIn();
        }
    }

    private void startCheckIn() {
        if (PermissionHelper.currentAccess(requireContext())
                == PermissionHelper.LocationAccess.PRECISE) {
            checkIn();
        } else {
            permission.requestLocation();
        }
    }

    private void onLocationAccess(@NonNull PermissionHelper.LocationAccess access) {
        if (binding == null) {
            return;
        }
        if (access == PermissionHelper.LocationAccess.PRECISE) {
            checkIn();
        } else {
            showCheckInProblem(getString(access == PermissionHelper.LocationAccess.APPROXIMATE
                    ? R.string.check_in_needs_precise : R.string.check_in_no_location),
                    R.string.action_open_settings,
                    () -> PermissionHelper.openAppSettings(requireContext()));
        }
    }

    private void checkIn() {
        String uid = new AuthRepository(requireContext()).getUid();
        SpotItem spot = viewModel.getState().getValue().spot;
        if (uid != null && spot != null) { // Null only while the spot is still loading.
            checkIn.checkIn(uid, spot);
        }
    }

    private void renderCheckIn(@NonNull CheckInViewModel.State state) {
        showCheckInButton();
        binding.checkInProgress.setVisibility(state.working ? View.VISIBLE : View.GONE);
        if (state.problem != null) {
            checkIn.shown();
            explain(state.problem);
        } else if (state.result != null) {
            showCheckedIn(state.result);
        }
    }

    private void showCheckedIn(@NonNull RewardRepository.Result result) {
        if (result.refusal != null) {
            checkIn.shown();
            Snackbar.make(binding.getRoot(), getString(R.string.check_in_too_early,
                    TimeLeft.until(requireContext(), result.availableAt)),
                    Snackbar.LENGTH_LONG).show();
            return;
        }
        DialogCheckInBinding views = DialogCheckInBinding.inflate(getLayoutInflater());
        PetStage stage = RankRules.petStageFor(result.totalPoints);
        views.pet.setImageResource(PetText.picture(stage, PetMood.HAPPY)); // Just fed.
        Motion.stance(views.pet);
        views.pet.setContentDescription(
                PetText.describe(requireContext(), stage, PetMood.HAPPY));
        views.total.setText(getString(R.string.check_in_total, result.totalPoints));
        views.streak.setText(getString(R.string.check_in_streak, result.streak));
        if (result.evolvedTo != null) {
            views.evolved.setVisibility(View.VISIBLE);
            views.evolved.setText(getString(R.string.pet_evolved,
                    getString(RewardText.stage(result.evolvedTo))));
        }
        int before = result.totalPoints - result.pointsAwarded;
        if (GameRules.levelledUp(before, result.totalPoints)) {
            views.levelUp.setVisibility(View.VISIBLE);
            views.levelUp.setText(getString(R.string.check_in_level_up,
                    GameRules.levelFor(result.totalPoints)));
        }
        boolean again = checkedInDialogShown;
        if (again) {
            views.points.setText(getString(R.string.check_in_points, result.pointsAwarded));
        } else {
            // Celebrate once, not again when the dialog comes back after the phone turns.
            Motion.countUp(views.points, 0, result.pointsAwarded,
                    value -> getString(R.string.check_in_points, value));
            Motion.pop(views.pet, 0);
            Motion.pop(views.levelUp, 350);
            views.confetti.burst();
        }
        checkedInDialogShown = true;
        // Turning the phone closes the dialog without this listener, so it is shown again.
        checkedInDialog = new MaterialAlertDialogBuilder(requireContext())
                .setView(views.getRoot())
                .setPositiveButton(R.string.check_in_done_button, null)
                .setOnDismissListener(dialog -> {
                    checkedInDialogShown = false;
                    checkIn.shown();
                })
                .show();
        if (!again) {
            Haptics.success(requireContext());
        }
        viewModel.loadReviews(spotKey()); // An older review now has the badge.
    }

    private void explain(@NonNull CheckInViewModel.Problem problem) {
        if (problem.location == LocationProvider.Problem.LOCATION_OFF) {
            showCheckInProblem(getString(R.string.location_off), R.string.action_turn_on_location,
                    () -> startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)));
        } else if (problem.position == CheckInRules.Answer.TOO_FAR) {
            showCheckInProblem(getString(R.string.check_in_too_far,
                    SpotText.distance(requireContext(), viewModel.getState().getValue().spot
                            .withDistance(problem.distanceMetres))), 0, null);
        } else if (problem.position == CheckInRules.Answer.TOO_INACCURATE) {
            showCheckInProblem(getString(R.string.check_in_inaccurate,
                    (int) Math.ceil(problem.accuracyMetres)), 0, null);
        } else if (problem.saving != null) {
            showCheckInProblem(getString(RewardRepository.isRefusedByRules(problem.saving)
                    ? R.string.check_in_refused : ErrorText.of(problem.saving)), 0, null);
        } else {
            showCheckInProblem(getString(R.string.location_no_fix), 0, null);
        }
    }

    /** @param settingsLabel 0 if there is no setting that helps */
    private void showCheckInProblem(String message, @StringRes int settingsLabel,
            @Nullable Runnable openSettings) {
        MaterialAlertDialogBuilder dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.check_in_problem_title)
                .setMessage(message)
                .setPositiveButton(R.string.action_retry, (d, which) -> startCheckIn())
                .setNegativeButton(R.string.action_cancel, null);
        if (openSettings != null) {
            dialog.setNeutralButton(settingsLabel, (d, which) -> openSettings.run());
        }
        dialog.show();
    }

    private void setUpFavourite() {
        if (SpotKeys.parse(spotKey()) == null) {
            return;
        }
        String uid = new AuthRepository(requireContext()).getUid();
        viewModel.observeFavourite(spotKey(), uid);
        viewModel.getFavourite().observe(getViewLifecycleOwner(), favourite -> {
            // Guests can always tap it, which asks them to sign in.
            binding.favouriteButton.setEnabled(uid == null || favourite != null);
            boolean saved = Boolean.TRUE.equals(favourite);
            binding.favouriteButton.setImageResource(
                    saved ? R.drawable.ic_heart : R.drawable.ic_heart_outline);
            binding.favouriteButton.setContentDescription(
                    getString(saved ? R.string.favourite_remove : R.string.favourite_add));
        });
        viewModel.getFavouriteProblem().observe(getViewLifecycleOwner(), problem -> {
            if (problem != null) {
                showMessage(ErrorText.of(problem));
                viewModel.favouriteProblemShown();
            }
        });
    }

    private void setUpCheckIn() {
        if (SpotKeys.parse(spotKey()) == null) {
            return;
        }
        checkIn = new ViewModelProvider(this).get(CheckInViewModel.class);
        checkIn.observeCooldown(spotKey(), new AuthRepository(requireContext()).getUid());
        checkIn.getAvailableAt().observe(getViewLifecycleOwner(), time -> showCheckInButton());
        checkIn.getState().observe(getViewLifecycleOwner(), this::renderCheckIn);
    }

    /** Guests see the normal button, which asks them to sign in. */
    private void showCheckInButton() {
        long availableAt = checkIn.getAvailableAt().getValue();
        boolean waiting = System.currentTimeMillis() < availableAt;
        binding.checkInButton.setEnabled(!waiting && !checkIn.getState().getValue().working);
        binding.checkInButton.setText(waiting ? getString(R.string.check_in_cooldown,
                TimeLeft.until(requireContext(), availableAt))
                : getString(R.string.check_in_eligible));
        handler.removeCallbacks(updateCheckInButton);
        if (waiting) {
            handler.postDelayed(updateCheckInButton, BUTTON_UPDATE_MILLIS);
        }
    }

    private void setFavourite(boolean save) {
        String uid = new AuthRepository(requireContext()).getUid();
        if (uid != null) {
            viewModel.setFavourite(spotKey(), uid, save);
            showMessage(save ? R.string.favourite_added : R.string.favourite_removed);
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
        binding.kind.setText(SpotText.kind(context, spot));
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
        binding.moreButton.setVisibility(
                spot.isOwnedBy(new AuthRepository(context).getUid()) ? View.VISIBLE : View.GONE);
        Photo photo = Photo.ofSpot(spot);
        binding.moreButton.setOnClickListener(v -> showOwnerMenu(spot));
        binding.photo.setVisibility(photo == null ? View.GONE : View.VISIBLE);
        binding.photo.setContentDescription(getString(R.string.spot_photo, spot.getName()));
        PhotoViews.showCredit(binding.photoCredit, spot, photo);
        PhotoViews.show(binding.photo, photo, photos,
                getResources().getDisplayMetrics().widthPixels);
        binding.shareButton.setOnClickListener(v -> QrShareDialog.show(
                getChildFragmentManager(), spot.getSpotKey(), spot.getName()));
        // Inside the app, so the user never has to leave Food Hunter.
        binding.directionsButton.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.navigateFragment, NavigateFragment.arguments(spot)));
    }

    private void showReviews(@NonNull SpotDetailViewModel.Reviews reviews) {
        List<ReviewItem> items = reviews.items;
        boolean failed = reviews.problem != null;
        binding.reviewsStatus.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        binding.reviewsStatus.setText(failed ? getString(R.string.reviews_failed,
                getString(ErrorText.of(reviews.problem))) : getString(R.string.reviews_none));
        binding.reviewsRetryButton.setVisibility(failed ? View.VISIBLE : View.GONE);
        binding.moreReviewsButton.setVisibility(
                items.size() > reviewsShown ? View.VISIBLE : View.GONE);

        String uid = new AuthRepository(requireContext()).getUid();
        binding.writeReviewButton.setText(R.string.action_write_review_reward);
        binding.reviewRows.removeAllViews();
        for (int i = 0; i < items.size(); i++) {
            if (i < reviewsShown) {
                addReviewRow(items.get(i));
            }
            if (items.get(i).review.getAuthorId().equals(uid)) {
                binding.writeReviewButton.setText(R.string.title_edit_review);
            }
        }
    }

    private void addReviewRow(ReviewItem item) {
        ItemReviewBinding row =
                ItemReviewBinding.inflate(getLayoutInflater(), binding.reviewRows, true);
        Review review = item.review;
        String author = item.authorName == null
                ? getString(R.string.review_unknown_author) : item.authorName;
        String date = review.getCreatedAt() == null ? "" : " · " + DateUtils.formatDateTime(
                requireContext(), review.getCreatedAt().toDate().getTime(),
                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_YEAR
                        | DateUtils.FORMAT_ABBREV_MONTH);
        row.author.setText(author);
        String stars = getString(R.string.review_stars, review.getRating());
        row.starsDate.setText(TextUtils.concat(stars, date));
        row.starsDate.setContentDescription(
                getString(R.string.review_stars_spoken, review.getRating()) + date);
        row.badge.setVisibility(review.isCheckinBadge() ? View.VISIBLE : View.GONE);
        showOptional(row.comment, review.getComment());
        Photo photo = Photo.ofReview(spotKey(), review);
        if (photo != null) {
            row.photo.setVisibility(View.VISIBLE);
            row.photo.setContentDescription(getString(R.string.review_photo, author));
            PhotoViews.show(row.photo, photo, photos,
                    getResources().getDimensionPixelSize(R.dimen.review_photo_size));
        }
    }

    private void showOwnerMenu(SpotItem spot) {
        PopupMenu menu = new PopupMenu(requireContext(), binding.moreButton);
        menu.inflate(R.menu.spot_owner);
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.edit_spot) {
                NavHostFragment.findNavController(this).navigate(R.id.editSpotFragment,
                        AddSpotFragment.editArguments(spot.getSpotKey()));
            } else {
                confirmDelete(spot);
            }
            return true;
        });
        menu.show();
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
        binding.moreButton.setEnabled(!working);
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

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(KEY_REVIEWS_SHOWN, reviewsShown);
        outState.putBoolean(KEY_CHECKED_IN, checkedInDialogShown);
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
        handler.removeCallbacks(updateCheckInButton);
        if (checkedInDialog != null) {
            checkedInDialog.setOnDismissListener(null);
            checkedInDialog.dismiss();
            checkedInDialog = null;
        }
        binding = null;
    }
}
