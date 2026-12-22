package com.example.myapplication.ui.profile;

import android.os.Bundle;
import android.view.HapticFeedbackConstants;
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
import com.example.myapplication.data.RewardRepository;
import com.example.myapplication.databinding.FragmentPetBinding;
import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.model.PetStage;
import com.example.myapplication.ui.ErrorText;
import com.example.myapplication.ui.Motion;
import com.example.myapplication.ui.PetText;
import com.example.myapplication.ui.RewardText;
import com.example.myapplication.ui.TimeLeft;
import com.example.myapplication.util.PeriodKeys;
import com.example.myapplication.util.PetCalculator;
import com.example.myapplication.util.RankRules;
import com.example.myapplication.util.StreakCalculator;
import com.example.myapplication.viewmodel.ProfileViewModel;
import com.google.android.material.snackbar.Snackbar;

/** Si Nasi. The stats are calculated when the screen opens, not by a background timer. */
public class PetFragment extends Fragment {


    private FragmentPetBinding binding;
    private ProfileViewModel profiles;
    private PetViewModel actions;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentPetBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.backButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
        profiles = new ViewModelProvider(this).get(ProfileViewModel.class);
        String uid = new AuthRepository(requireContext()).getUid();
        if (uid == null) {
            return; // Guests are asked to sign in before they get here.
        }
        binding.form.setVisibility(View.GONE);
        profiles.getProfile().observe(getViewLifecycleOwner(), this::render);
        profiles.getProblem().observe(getViewLifecycleOwner(), problem -> {
            int shown = problem == null ? View.GONE : View.VISIBLE;
            binding.message.setVisibility(shown);
            binding.retryButton.setVisibility(shown);
            binding.message.setText(ErrorText.of(problem));
            binding.progress.setVisibility(problem == null
                    && profiles.getProfile().getValue() == null ? View.VISIBLE : View.GONE);
        });
        binding.retryButton.setOnClickListener(v -> profiles.observe(uid));
        profiles.observe(uid);
        actions = new ViewModelProvider(this).get(PetViewModel.class);
        binding.snackButton.setOnClickListener(v -> actions.snack(uid));
        binding.tapButton.setOnClickListener(v -> actions.tap(uid));
        // Poking the pet makes it pounce, just for fun.
        binding.pet.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            Motion.pounce(binding.petStage, binding.impact);
        });
        actions.getState().observe(getViewLifecycleOwner(), this::renderAction);
    }

    private void renderAction(@NonNull PetViewModel.State state) {
        binding.snackButton.setEnabled(!state.working);
        binding.tapButton.setEnabled(!state.working);
        if (state.problem == null && state.result == null) {
            return;
        }
        actions.shown();
        String message;
        if (state.problem != null) {
            message = getString(RewardRepository.isRefusedByRules(state.problem)
                    ? R.string.pet_refused : ErrorText.of(state.problem));
        } else if (state.result.refusal != null) {
            message = getString(state.snack ? R.string.pet_snack_wait : R.string.pet_tap_wait,
                    TimeLeft.until(requireContext(), state.result.availableAt));
        } else {
            message = getString(state.snack ? R.string.pet_snack_done : R.string.pet_tap_done);
            Motion.pounce(binding.petStage, binding.impact);
        }
        Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (profiles.getProfile().getValue() != null) {
            render(profiles.getProfile().getValue()); // Hours may have passed.
        }
    }

    private void render(@NonNull HunterProfile profile) {
        PetStage stage = RankRules.petStageFor(profile.getTotalPoints());
        PetCalculator.Result now = PetText.now(profile);
        int streak = StreakCalculator.displayStreak(profile.getLastActiveLocalDate(),
                profile.getCurrentStreak(), PeriodKeys.localDate(System.currentTimeMillis()));
        binding.progress.setVisibility(View.GONE);
        binding.form.setVisibility(View.VISIBLE);
        binding.streak.setText(streak == 0 ? getString(R.string.profile_no_streak)
                : getString(R.string.profile_streak, streak));
        binding.pet.setImageResource(PetText.picture(stage, now.getMood()));
        Motion.stance(binding.pet);
        binding.pet.setContentDescription(
                PetText.describe(requireContext(), stage, now.getMood()));
        binding.mood.setText(getString(R.string.profile_pet,
                getString(RewardText.stage(stage)), getString(PetText.mood(now.getMood()))));
        binding.fullnessLabel.setText(getString(R.string.pet_fullness, now.getFullness()));
        binding.fullnessBar.setProgressCompat(now.getFullness(), true);
        binding.energyLabel.setText(getString(R.string.pet_energy, now.getEnergy()));
        binding.energyBar.setProgressCompat(now.getEnergy(), true);
        binding.happinessLabel.setText(getString(R.string.pet_happiness, now.getHappiness()));
        binding.happinessBar.setProgressCompat(now.getHappiness(), true);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
