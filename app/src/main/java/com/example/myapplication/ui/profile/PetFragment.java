package com.example.myapplication.ui.profile;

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
import com.example.myapplication.databinding.FragmentPetBinding;
import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.model.PetStage;
import com.example.myapplication.ui.ErrorText;
import com.example.myapplication.ui.PetText;
import com.example.myapplication.ui.RewardText;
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
        binding.progress.setVisibility(View.VISIBLE);
        profiles.getProfile().observe(getViewLifecycleOwner(), this::render);
        profiles.getProblem().observe(getViewLifecycleOwner(), problem -> {
            if (problem != null) {
                binding.progress.setVisibility(View.GONE);
                Snackbar.make(binding.getRoot(), ErrorText.of(problem),
                                Snackbar.LENGTH_INDEFINITE)
                        .setAction(R.string.action_retry, v -> profiles.observe(uid)).show();
            }
        });
        profiles.observe(uid);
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
        binding.pet.setContentDescription(
                PetText.describe(requireContext(), stage, now.getMood()));
        binding.mood.setText(getString(R.string.pet_mood_line,
                getString(RewardText.stage(stage)), getString(PetText.mood(now.getMood()))));
        binding.fullnessLabel.setText(getString(R.string.pet_fullness, now.getFullness()));
        binding.fullnessBar.setProgress(now.getFullness());
        binding.energyLabel.setText(getString(R.string.pet_energy, now.getEnergy()));
        binding.energyBar.setProgress(now.getEnergy());
        binding.happinessLabel.setText(getString(R.string.pet_happiness, now.getHappiness()));
        binding.happinessBar.setProgress(now.getHappiness());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
