package com.example.myapplication.ui.profile;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.databinding.FragmentProfileBinding;
import com.example.myapplication.databinding.ItemBadgeBinding;
import com.example.myapplication.databinding.ItemQuestBinding;
import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.model.PetMood;
import com.example.myapplication.model.PetStage;
import com.example.myapplication.ui.Appearance;
import com.example.myapplication.ui.ErrorText;
import com.example.myapplication.ui.GameText;
import com.example.myapplication.ui.Motion;
import com.example.myapplication.ui.PetText;
import com.example.myapplication.ui.RewardText;
import com.example.myapplication.util.AccountInput;
import com.example.myapplication.util.GameRules;
import com.example.myapplication.util.PeriodKeys;
import com.example.myapplication.util.RankRules;
import com.example.myapplication.util.StreakCalculator;
import com.example.myapplication.viewmodel.ProfileViewModel;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseUser;

import java.text.NumberFormat;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

/** The hunter's home base: level, stats, pet, daily quests and badges. */
public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    /** The points shown last, or -1 before the first time, so changes can be animated. */
    private int shownPoints = -1;
    @Nullable
    private Set<GameRules.Badge> shownBadges;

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
        binding.darkModeSwitch.setChecked(Appearance.isDark(requireContext()));
        // A click, not a change listener, so that showing the saved choice does nothing.
        binding.darkModeSwitch.setOnClickListener(v -> Appearance.setDark(requireContext(),
                binding.darkModeSwitch.isChecked()));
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
        long now = System.currentTimeMillis();
        String today = PeriodKeys.localDate(now);
        int points = profile.getTotalPoints();
        int streak = StreakCalculator.displayStreak(profile.getLastActiveLocalDate(),
                profile.getCurrentStreak(), today);
        PetMood mood = PetText.now(profile).getMood();
        GameRules.Snapshot snapshot = new GameRules.Snapshot(points,
                GameRules.currentPeriodPoints(profile.getWeekKey(), profile.getWeeklyPoints(),
                        PeriodKeys.weekKey(now)),
                GameRules.currentPeriodPoints(profile.getMonthKey(), profile.getMonthlyPoints(),
                        PeriodKeys.monthKey(now)),
                streak, today.equals(profile.getLastActiveLocalDate()), mood == PetMood.HAPPY);
        boolean first = shownPoints < 0;
        binding.progress.setVisibility(View.GONE);
        binding.stats.setVisibility(View.VISIBLE);
        showLevel(points, first);
        showTiles(snapshot);
        PetStage stage = RankRules.petStageFor(points);
        showStage(points, stage);
        binding.petImage.setImageResource(PetText.picture(stage, mood));
        binding.petMood.setText(getString(R.string.profile_pet,
                getString(RewardText.stage(stage)), getString(PetText.mood(mood))));
        Motion.stance(binding.petImage);
        showQuests(snapshot);
        showBadges(snapshot);
        shownPoints = points;
    }

    private void showLevel(int points, boolean first) {
        int level = GameRules.levelFor(points);
        String rank = getString(PetText.rank(RankRules.rankFor(points)));
        binding.levelChip.setVisibility(View.VISIBLE);
        binding.levelChip.setText(getString(R.string.level_number, level));
        binding.levelChip.setContentDescription(getString(R.string.level_description, level, rank));
        binding.rank.setText(getString(R.string.level_rank, level, rank));
        int size = GameRules.levelSize(points);
        if (size == 0) {
            binding.xpBar.setMax(1);
            binding.xpBar.setProgressCompat(1, !first);
            binding.xpText.setText(R.string.level_top);
        } else {
            binding.xpBar.setMax(size);
            binding.xpBar.setProgressCompat(GameRules.pointsIntoLevel(points), true);
            binding.xpText.setText(getString(R.string.level_progress,
                    GameRules.pointsIntoLevel(points), size, level + 1));
        }
        if (first || GameRules.levelledUp(shownPoints, points)) {
            Motion.pop(binding.levelChip, first ? 150 : 0);
        }
    }

    private void showTiles(@NonNull GameRules.Snapshot snapshot) {
        NumberFormat number = NumberFormat.getIntegerInstance();
        Motion.countUp(binding.pointsValue, Math.max(0, shownPoints), snapshot.totalPoints,
                number::format);
        binding.streakValue.setText(number.format(snapshot.streak));
        int earned = GameRules.badgesEarned(snapshot);
        int all = GameRules.Badge.values().length;
        binding.badgesValue.setText(getString(R.string.stat_badges_value, earned, all));
        binding.streakTile.setContentDescription(getString(R.string.stat_description,
                number.format(snapshot.streak), getString(R.string.stat_streak_label)));
        binding.pointsTile.setContentDescription(getString(R.string.stat_description,
                number.format(snapshot.totalPoints), getString(R.string.stat_points_label)));
        binding.badgesTile.setContentDescription(getString(R.string.badges_count, earned, all));
        binding.badgesCount.setText(getString(R.string.badges_count, earned, all));
    }

    /** One bar from the start of this pet stage to the next one. */
    private void showStage(int points, @NonNull PetStage stage) {
        PetStage next = RankRules.nextStage(stage);
        if (next == null) {
            binding.stageBar.setMax(1);
            binding.stageBar.setProgressCompat(1, true);
            binding.nextStage.setText(R.string.profile_last_stage);
            return;
        }
        int start = stage == PetStage.BABY_NASI ? 0 : RankRules.PRO_HUNTER_POINTS;
        int end = next == PetStage.HUNTER_NASI ? RankRules.PRO_HUNTER_POINTS
                : RankRules.LEGEND_POINTS;
        binding.stageBar.setMax(end - start);
        binding.stageBar.setProgressCompat(points - start, true);
        binding.nextStage.setText(getString(R.string.profile_next_stage,
                RankRules.pointsToNextStage(points), getString(RewardText.stage(next))));
    }

    private void showQuests(@NonNull GameRules.Snapshot snapshot) {
        binding.questList.removeAllViews();
        boolean allDone = true;
        for (GameRules.Quest quest : GameRules.Quest.values()) {
            ItemQuestBinding row = ItemQuestBinding.inflate(getLayoutInflater(),
                    binding.questList, true);
            boolean done = quest.done(snapshot);
            allDone &= done;
            String title;
            switch (quest) {
                case CHECK_IN_TODAY:
                    title = getString(R.string.quest_check_in);
                    row.questHint.setText(R.string.quest_check_in_hint);
                    break;
                case HAPPY_PET:
                    title = getString(R.string.quest_happy_pet);
                    row.questHint.setText(R.string.quest_happy_pet_hint);
                    break;
                default:
                    title = getString(R.string.quest_weekly, quest.target());
                    row.questHint.setText(getString(R.string.quest_weekly_hint,
                            snapshot.weeklyPoints, quest.target()));
                    row.questBar.setVisibility(View.VISIBLE);
                    row.questBar.setMax(quest.target());
                    row.questBar.setProgressCompat(quest.progress(snapshot), true);
                    break;
            }
            row.questTitle.setText(title);
            row.questIcon.setImageResource(done ? R.drawable.ic_check_circle
                    : R.drawable.ic_circle_outline);
            row.questIcon.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(
                    requireContext(), done ? R.color.mint : R.color.line)));
            row.questDone.setVisibility(done ? View.VISIBLE : View.GONE);
            row.getRoot().setContentDescription(getString(done
                    ? R.string.quest_done_description : R.string.quest_open_description, title)
                    + ". " + row.questHint.getText());
        }
        binding.questsSubtitle.setText(allDone ? R.string.quests_all_done
                : R.string.quests_subtitle);
    }

    private void showBadges(@NonNull GameRules.Snapshot snapshot) {
        binding.badgeGrid.removeAllViews();
        Set<GameRules.Badge> earnedNow = EnumSet.noneOf(GameRules.Badge.class);
        int delay = 0;
        for (GameRules.Badge badge : GameRules.Badge.values()) {
            ItemBadgeBinding item = ItemBadgeBinding.inflate(getLayoutInflater(),
                    binding.badgeGrid, true);
            boolean earned = badge.earned(snapshot);
            String name = getString(GameText.name(badge));
            item.badgeName.setText(name);
            item.medal.setImageResource(GameText.icon(badge));
            item.medal.setBackgroundResource(earned ? R.drawable.bg_medal_on
                    : R.drawable.bg_medal_off);
            item.medal.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(
                    requireContext(), earned ? R.color.gold_deep : R.color.line)));
            item.lock.setVisibility(earned ? View.GONE : View.VISIBLE);
            item.badgeName.setTextColor(ContextCompat.getColor(requireContext(),
                    earned ? R.color.ink : R.color.ink_soft));
            int value = Math.max(0, Math.min(badge.value(snapshot), badge.target()));
            item.getRoot().setContentDescription(earned
                    ? getString(R.string.badge_earned_description, name)
                    : getString(R.string.badge_locked_description, name, value, badge.target()));
            item.getRoot().setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                    .setTitle(name)
                    .setMessage(getString(GameText.how(badge)) + "\n\n" + (earned
                            ? getString(R.string.badge_earned)
                            : getString(R.string.badge_progress, value, badge.target())))
                    .setPositiveButton(android.R.string.ok, null)
                    .show());
            if (earned) {
                earnedNow.add(badge);
                // Every earned badge the first time, then only ones earned while it is open.
                if (shownBadges == null || !shownBadges.contains(badge)) {
                    Motion.pop(item.medal, delay);
                    delay += 80;
                }
            }
        }
        shownBadges = earnedNow;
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
        shownPoints = -1; // A new view starts its animations again.
        shownBadges = null;
    }
}
