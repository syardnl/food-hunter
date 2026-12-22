package com.example.myapplication.ui.map;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.Photo;
import com.example.myapplication.data.PhotoRepository;
import com.example.myapplication.databinding.FragmentShakeResultBinding;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.service.Haptics;
import com.example.myapplication.ui.CreditsDialog;
import com.example.myapplication.ui.navigate.NavigateFragment;
import com.example.myapplication.ui.PhotoViews;
import com.example.myapplication.ui.SpotText;
import com.example.myapplication.ui.details.SpotDetailFragment;
import com.example.myapplication.viewmodel.MapViewModel;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;

/** One random spot from the map, shown after a short spin through the nearby names. */
public class ShakeResultFragment extends Fragment {

    private static final String KEY_SPOT = "spotKey";
    private static final long ROLL_MILLIS = 1600;
    /** Names shown during the spin. It slows down towards the end. */
    private static final int ROLL_STEPS = 18;
    private static final float LOGO_TURNS_DEGREES = 720;
    private static final long POP_MILLIS = 350;
    private static final float POP_START_SCALE = 0.85f;

    private final PhotoRepository photos = new PhotoRepository();
    private FragmentShakeResultBinding binding;
    private MapViewModel viewModel;
    private String spotKey;
    /** False until the first pick has been revealed. Survives a visit to Spot detail. */
    private boolean revealed;
    @Nullable
    private ValueAnimator roll;

    @NonNull
    static Bundle arguments(@NonNull String spotKey) {
        Bundle arguments = new Bundle();
        arguments.putString(KEY_SPOT, spotKey);
        return arguments;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentShakeResultBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(MapViewModel.class);
        if (spotKey == null) { // Not null when the user comes back from Spot detail.
            spotKey = (savedInstanceState == null ? requireArguments() : savedInstanceState)
                    .getString(KEY_SPOT);
        }
        // After turning the phone the pick is shown at once.
        revealed |= savedInstanceState != null;
        binding.backButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
        CreditsDialog.showOnClick(binding.credits);
        binding.againButton.setOnClickListener(v -> {
            SpotItem next = viewModel.surprise(spotKey);
            spotKey = next == null ? null : next.getSpotKey();
            reveal(next);
        });
        SpotItem spot = viewModel.findSpot(spotKey);
        if (revealed) {
            show(spot);
        } else {
            revealed = true;
            reveal(spot);
        }
    }

    /** Spins through the nearby names, then shows the pick with a small pop. */
    private void reveal(@Nullable SpotItem spot) {
        cancelRoll();
        List<String> names = new ArrayList<>();
        for (SpotItem item : viewModel.spotsOnMap()) {
            names.add(item.getName());
        }
        if (spot == null || names.size() < 2 || !animationsOn()) {
            show(spot);
            if (spot != null) {
                Haptics.success(requireContext());
            }
            return;
        }
        binding.content.setVisibility(View.GONE);
        binding.gone.setVisibility(View.GONE);
        binding.rolling.setVisibility(View.VISIBLE);
        int start = (int) (Math.random() * names.size());
        roll = ValueAnimator.ofFloat(0, 1);
        roll.setDuration(ROLL_MILLIS);
        roll.setInterpolator(new DecelerateInterpolator(2));
        roll.addUpdateListener(animation -> {
            float done = (float) animation.getAnimatedValue();
            int step = Math.min(ROLL_STEPS, (int) (done * ROLL_STEPS));
            binding.rollingName.setText(step == ROLL_STEPS ? spot.getName()
                    : names.get((start + step) % names.size()));
            binding.rollingLogo.setRotation(done * LOGO_TURNS_DEGREES);
        });
        roll.addListener(new AnimatorListenerAdapter() {
            private boolean cancelled;

            @Override
            public void onAnimationCancel(Animator animation) {
                cancelled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (!cancelled && binding != null) {
                    pop(spot);
                }
            }
        });
        roll.start();
    }

    private void pop(@NonNull SpotItem spot) {
        binding.rolling.setVisibility(View.GONE);
        binding.rollingLogo.setRotation(0);
        show(spot);
        View content = binding.content;
        content.setAlpha(0);
        content.setScaleX(POP_START_SCALE);
        content.setScaleY(POP_START_SCALE);
        content.animate().alpha(1).scaleX(1).scaleY(1).setDuration(POP_MILLIS)
                .setInterpolator(new OvershootInterpolator());
        binding.confetti.burst();
        Haptics.success(requireContext());
    }

    private void show(@Nullable SpotItem spot) {
        binding.rolling.setVisibility(View.GONE);
        // Missing after Android closed the app in the background, because the map is empty then.
        binding.content.setVisibility(spot == null ? View.GONE : View.VISIBLE);
        binding.gone.setVisibility(spot == null ? View.VISIBLE : View.GONE);
        if (spot == null) {
            return;
        }
        Context context = requireContext();
        Photo photo = Photo.ofSpot(spot);
        PhotoViews.showCredit(binding.photoCredit, spot, photo);
        PhotoViews.show(binding.photo, photo, photos,
                getResources().getDisplayMetrics().widthPixels);
        binding.photo.setContentDescription(photo == null ? getString(R.string.spot_no_photo)
                : getString(R.string.spot_photo, spot.getName()));
        binding.name.setText(spot.getName());
        binding.priceDistance.setText(TextUtils.join(" · ", new String[]{
                SpotText.price(context, spot), SpotText.distance(context, spot)}));
        binding.kind.setText(SpotText.kind(context, spot));
        binding.rating.setText(getString(R.string.rating_label,
                SpotText.rating(context, spot, false)));
        binding.rating.setContentDescription(getString(R.string.rating_label,
                SpotText.rating(context, spot, true)));
        binding.source.setText(SpotText.source(context, spot));
        binding.credits.setVisibility(
                spot.getSource() == SpotSource.GEOAPIFY ? View.VISIBLE : View.GONE);
        binding.detailsButton.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.spotDetailFragment,
                        SpotDetailFragment.arguments(spot.getSpotKey())));
        // Inside the app, so the user never has to leave Food Hunter.
        binding.directionsButton.setOnClickListener(v -> NavHostFragment.findNavController(this)
                .navigate(R.id.navigateFragment, NavigateFragment.arguments(spot)));
    }

    /** False when the user turned off animations, for example because motion makes them unwell. */
    private boolean animationsOn() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return ValueAnimator.areAnimatorsEnabled();
        }
        return Settings.Global.getFloat(requireContext().getContentResolver(),
                Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0;
    }

    private void cancelRoll() {
        if (roll != null) {
            roll.cancel();
            roll = null;
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_SPOT, spotKey);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        cancelRoll();
        binding.content.animate().cancel();
        binding = null;
    }
}
