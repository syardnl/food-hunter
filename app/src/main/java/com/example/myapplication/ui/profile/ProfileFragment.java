package com.example.myapplication.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.databinding.FragmentProfileBinding;
import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.model.PetMood;
import com.example.myapplication.model.PetStage;
import com.example.myapplication.ui.ErrorText;
import com.example.myapplication.ui.PetText;
import com.example.myapplication.ui.RewardText;
import com.example.myapplication.util.AccountInput;
import com.example.myapplication.util.PeriodKeys;
import com.example.myapplication.util.RankRules;
import com.example.myapplication.util.StreakCalculator;
import com.example.myapplication.viewmodel.ProfileViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseUser;

import java.text.NumberFormat;
import java.util.Locale;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        ProfileViewModel viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        FirebaseUser user = new AuthRepository(requireContext()).getCurrentUser();
        if (user != null) {
            showName(AccountInput.displayNameOrDefault(user.getDisplayName()));
            binding.email.setText(user.getEmail());
            viewModel.getProfile().observe(getViewLifecycleOwner(), this::render);
            viewModel.getProblem().observe(getViewLifecycleOwner(), problem -> {
                binding.problem.setVisibility(problem == null ? View.GONE : View.VISIBLE);
                binding.problem.setText(ErrorText.of(problem));
                binding.retryButton.setVisibility(problem == null ? View.GONE : View.VISIBLE);
                binding.progress.setVisibility(problem == null
                        && viewModel.getProfile().getValue() == null
                        ? View.VISIBLE : View.GONE);
            });
            binding.retryButton.setOnClickListener(v -> viewModel.observe(user.getUid()));
            viewModel.observe(user.getUid());
        }
        opens(binding.petCard, R.id.petFragment);
        opens(binding.petRow, R.id.petFragment);
        opens(binding.leaderboardRow, R.id.leaderboardFragment);
        opens(binding.historyRow, R.id.checkInHistoryFragment);
        opens(binding.notificationsRow, R.id.notificationsFragment);
        binding.logOutRow.setOnClickListener(v ->
                new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.log_out_title)
                .setMessage(R.string.log_out_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_log_out, (dialog, which) ->
                        viewModel.logOut(new AuthRepository(requireContext())))
                .show());
        viewModel.getLoggedOut().observe(getViewLifecycleOwner(), done -> {
            binding.logOutRow.setEnabled(false);
            binding.logOutRow.setText(R.string.logging_out);
            if (done) {
                openLogin();
            }
        });
    }

    private void opens(View button, @IdRes int destination) {
        button.setOnClickListener(
                v -> NavHostFragment.findNavController(this).navigate(destination));
    }

    private void showName(String name) {
        binding.name.setText(name);
        binding.avatar.setText(name.substring(0, name.offsetByCodePoints(0, 1))
                .toUpperCase(Locale.ROOT));
    }

    private void render(@NonNull HunterProfile profile) {
        showName(AccountInput.displayNameOrDefault(profile.getDisplayName()));
        int points = profile.getTotalPoints();
        int streak = StreakCalculator.displayStreak(profile.getLastActiveLocalDate(),
                profile.getCurrentStreak(), PeriodKeys.localDate(System.currentTimeMillis()));
        binding.progress.setVisibility(View.GONE);
        binding.stats.setVisibility(View.VISIBLE);
        binding.points.setText(getString(R.string.profile_points, points));
        binding.rank.setText(getString(R.string.profile_rank,
                getString(PetText.rank(RankRules.rankFor(points)))));
        binding.streak.setText(streak == 0 ? getString(R.string.profile_no_streak)
                : getString(R.string.profile_streak, streak));
        PetStage stage = RankRules.petStageFor(points);
        showStages(points, stage);
        PetMood mood = PetText.now(profile).getMood();
        binding.petImage.setImageResource(PetText.picture(stage, mood));
        binding.petMood.setText(getString(R.string.profile_pet,
                getString(RewardText.stage(stage)), getString(PetText.mood(mood))));
    }

    /** The bars run from 0 to {@code PRO_HUNTER_POINTS} and from there to {@code LEGEND_POINTS}. */
    private void showStages(int points, @NonNull PetStage stage) {
        NumberFormat number = NumberFormat.getIntegerInstance();
        binding.babyPoints.setText(number.format(0));
        binding.hunterPoints.setText(number.format(RankRules.PRO_HUNTER_POINTS));
        binding.legendPoints.setText(number.format(RankRules.LEGEND_POINTS));
        binding.hunterBar.setMax(RankRules.PRO_HUNTER_POINTS);
        binding.hunterBar.setProgress(Math.min(points, RankRules.PRO_HUNTER_POINTS));
        binding.legendBar.setMax(RankRules.LEGEND_POINTS - RankRules.PRO_HUNTER_POINTS);
        binding.legendBar.setProgress(Math.max(0, points - RankRules.PRO_HUNTER_POINTS));
        PetStage next = RankRules.nextStage(stage);
        binding.nextStage.setText(next == null ? getString(R.string.profile_last_stage)
                : getString(R.string.profile_next_stage, RankRules.pointsToNextStage(points),
                        getString(RewardText.stage(next))));
    }

    private void openLogin() {
        // Emptying the back stack also destroys the view models that hold this user's data.
        NavHostFragment.findNavController(this).navigate(R.id.loginFragment, null,
                new NavOptions.Builder().setPopUpTo(R.id.nav_graph, true).build());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
