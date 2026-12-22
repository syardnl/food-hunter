package com.example.myapplication.ui.profile;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.DimenRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.databinding.FragmentLeaderboardBinding;
import com.example.myapplication.databinding.ItemLeaderboardBinding;
import com.example.myapplication.databinding.ItemPodiumBinding;
import com.example.myapplication.model.LeaderboardEntry;
import com.example.myapplication.ui.EmptyState;
import com.example.myapplication.ui.ErrorText;
import com.example.myapplication.ui.Motion;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.tabs.TabLayout;

import java.util.List;

/** The top 50 of this week, this month and all time. */
public class LeaderboardFragment extends Fragment {

    private static final int PODIUM = 3;

    private FragmentLeaderboardBinding binding;
    private LeaderboardViewModel viewModel;
    private String uid;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentLeaderboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.backButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
        uid = new AuthRepository(requireContext()).getUid();
        if (uid == null) {
            return; // Guests are asked to sign in before they get here.
        }
        viewModel = new ViewModelProvider(this).get(LeaderboardViewModel.class);
        binding.retryButton.setOnClickListener(v -> viewModel.load(viewModel.getPeriod(), uid));
        viewModel.getState().observe(getViewLifecycleOwner(), this::render);
        // Selects the tab before listening, so that it loads only once.
        binding.tabs.selectTab(binding.tabs.getTabAt(viewModel.getPeriod().ordinal()));
        binding.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                viewModel.load(LeaderboardViewModel.Period.values()[tab.getPosition()], uid);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        viewModel.load(viewModel.getPeriod(), uid);
    }

    private void render(@NonNull LeaderboardViewModel.State state) {
        List<LeaderboardEntry> top = state.top;
        boolean failed = state.problem != null;
        boolean empty = !state.loading && !failed && top.isEmpty();
        binding.progress.setVisibility(state.loading ? View.VISIBLE : View.INVISIBLE);
        binding.message.setVisibility(failed ? View.VISIBLE : View.GONE);
        binding.message.setText(ErrorText.of(state.problem));
        if (empty) {
            EmptyState.show(binding.empty, R.string.leaderboard_empty,
                    R.string.leaderboard_empty_hint, R.string.action_open_map, this::openMap);
        } else {
            EmptyState.hide(binding.empty);
        }
        binding.retryButton.setVisibility(failed ? View.VISIBLE : View.GONE);

        // A podium with empty places looks broken, so one or two people are normal rows.
        boolean podium = top.size() >= PODIUM;
        binding.podium.setVisibility(podium ? View.VISIBLE : View.GONE);
        if (podium) {
            showPodium(binding.first, top.get(0), 1, R.dimen.podium_first);
            showPodium(binding.second, top.get(1), 2, R.dimen.podium_second);
            showPodium(binding.third, top.get(2), 3, R.dimen.podium_third);
        }
        binding.rows.removeAllViews();
        boolean ownShown = false;
        for (int i = 0; i < top.size(); i++) {
            ownShown |= top.get(i).uid.equals(uid);
            if (!podium || i >= PODIUM) {
                addRow(top.get(i), i + 1);
            }
        }
        // In an empty list the message above already says how to join.
        binding.ownPoints.setVisibility(
                state.loading || failed || empty || ownShown ? View.GONE : View.VISIBLE);
        binding.ownPoints.setText(state.own == null ? getString(R.string.leaderboard_yours_none)
                : getString(R.string.leaderboard_yours, state.own.points));
    }

    private void openMap() {
        NavHostFragment.findNavController(this).popBackStack(R.id.mapFragment, false);
    }

    private void showPodium(ItemPodiumBinding place, LeaderboardEntry entry, int rank,
            @DimenRes int height) {
        place.name.setText(name(entry));
        place.points.setText(getString(R.string.leaderboard_points, entry.points));
        place.rank.setText(getString(R.string.leaderboard_rank, rank));
        place.rank.setMinHeight(getResources().getDimensionPixelSize(height));
        int step = rank == 1 ? R.color.gold : rank == 2 ? R.color.silver : R.color.bronze;
        int soft = rank == 1 ? R.color.gold_soft : rank == 2 ? R.color.silver_soft
                : R.color.bronze_soft;
        place.rank.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(requireContext(), step)));
        place.medal.setImageResource(rank == 1 ? R.drawable.ic_crown : R.drawable.ic_medal);
        place.medal.setBackgroundTintList(
                ColorStateList.valueOf(ContextCompat.getColor(requireContext(), soft)));
        place.medal.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(
                requireContext(), rank == 1 ? R.color.gold_deep : step)));
        Motion.pop(place.medal, rank * 120L);
        place.getRoot().setContentDescription(spoken(entry, rank));
        place.getRoot().setBackgroundColor(background(entry, place.getRoot(),
                android.R.attr.colorBackground));
    }

    private void addRow(LeaderboardEntry entry, int rank) {
        ItemLeaderboardBinding row =
                ItemLeaderboardBinding.inflate(getLayoutInflater(), binding.rows, true);
        row.rank.setText(getString(R.string.leaderboard_rank, rank));
        row.name.setText(name(entry));
        row.points.setText(getString(R.string.leaderboard_points, entry.points));
        row.getRoot().setContentDescription(spoken(entry, rank));
        row.getRoot().setBackgroundColor(background(entry, row.getRoot(),
                com.google.android.material.R.attr.colorSurface));
    }

    /** The own row has another colour and also says so in words. */
    private int background(LeaderboardEntry entry, View view, int normal) {
        return MaterialColors.getColor(view, entry.uid.equals(uid)
                ? com.google.android.material.R.attr.colorPrimaryContainer : normal);
    }

    private String name(LeaderboardEntry entry) {
        return entry.uid.equals(uid) ? getString(R.string.leaderboard_you, entry.displayName)
                : entry.displayName;
    }

    private String spoken(LeaderboardEntry entry, int rank) {
        return getString(R.string.leaderboard_spoken, rank, name(entry), entry.points);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
