package com.example.myapplication.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.data.CheckInHistoryRepository;
import com.example.myapplication.databinding.FragmentCheckInHistoryBinding;
import com.example.myapplication.databinding.ItemCheckInBinding;
import com.example.myapplication.model.CheckIn;
import com.example.myapplication.ui.EmptyState;
import com.example.myapplication.ui.ErrorText;
import com.example.myapplication.util.MalaysiaTime;

import java.util.List;

/** The signed-in user's own check-ins, newest first. */
public class CheckInHistoryFragment extends Fragment {

    private FragmentCheckInHistoryBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentCheckInHistoryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.backButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
        binding.retryButton.setOnClickListener(v -> load());
        load();
    }

    private void load() {
        String uid = new AuthRepository(requireContext()).getUid();
        if (uid == null) {
            return;
        }
        FragmentCheckInHistoryBinding shown = binding;
        shown.progress.setVisibility(View.VISIBLE);
        shown.message.setVisibility(View.GONE);
        shown.retryButton.setVisibility(View.GONE);
        new CheckInHistoryRepository().load(uid).addOnCompleteListener(task -> {
            if (binding != shown) {
                return; // The screen was closed.
            }
            shown.progress.setVisibility(View.GONE);
            if (task.isSuccessful()) {
                show(task.getResult());
            } else {
                shown.message.setVisibility(View.VISIBLE);
                shown.message.setText(ErrorText.of(task.getException()));
                shown.retryButton.setVisibility(View.VISIBLE);
            }
        });
    }

    private void show(List<CheckIn> checkIns) {
        binding.timeZone.setVisibility(checkIns.isEmpty() ? View.GONE : View.VISIBLE);
        if (checkIns.isEmpty()) {
            EmptyState.show(binding.empty, R.string.history_empty, R.string.history_empty_hint,
                    R.string.action_open_map, () -> NavHostFragment.findNavController(this)
                            .popBackStack(R.id.mapFragment, false));
        } else {
            EmptyState.hide(binding.empty);
        }
        binding.rows.removeAllViews();
        for (CheckIn checkIn : checkIns) {
            ItemCheckInBinding row =
                    ItemCheckInBinding.inflate(getLayoutInflater(), binding.rows, true);
            row.name.setText(checkIn.getSpotName());
            row.details.setText(getString(R.string.history_row,
                    checkIn.getEventAt() == null ? ""
                            : MalaysiaTime.format(checkIn.getEventAt().toDate()),
                    getString(R.string.distance_metres,
                            (int) Math.round(checkIn.getDistanceMetres())),
                    checkIn.getPointsAwarded()));
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
