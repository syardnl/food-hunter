package com.example.myapplication.ui.notifications;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.DebugTools;
import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.data.NotificationRepository;
import com.example.myapplication.databinding.FragmentNotificationsBinding;
import com.example.myapplication.databinding.ItemNotificationBinding;
import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.model.NotificationItem;
import com.example.myapplication.service.Notifier;
import com.example.myapplication.service.PetReminder;
import com.example.myapplication.ui.EmptyState;
import com.example.myapplication.ui.ErrorText;
import com.example.myapplication.util.MalaysiaTime;
import com.example.myapplication.util.NotificationPermission;
import com.example.myapplication.viewmodel.ProfileViewModel;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.snackbar.Snackbar;

import java.util.List;

/** Reminder choices and the history. */
public class NotificationsFragment extends Fragment {

    private static final String KEY_WANTED = "wantedPreference";

    private final NotificationPermission permission =
            new NotificationPermission(this, this::onPermission);

    private FragmentNotificationsBinding binding;
    private ProfileViewModel profiles;
    private NotificationsViewModel viewModel;
    private String uid;
    /** The reminder to turn on after Android's permission question. */
    @Nullable
    private String wantedPreference;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        uid = new AuthRepository(requireContext()).getUid();
        if (savedInstanceState != null) {
            wantedPreference = savedInstanceState.getString(KEY_WANTED);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentNotificationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        binding.backButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
        binding.form.setVisibility(View.GONE);
        if (uid == null) {
            return; // Guests are asked to sign in before they get here.
        }
        profiles = new ViewModelProvider(this).get(ProfileViewModel.class);
        viewModel = new ViewModelProvider(this).get(NotificationsViewModel.class);
        setUpSwitch(binding.petSwitch, NotificationRepository.PET_REMINDER);
        setUpSwitch(binding.reviewSwitch, NotificationRepository.REVIEW_ALERT);
        DebugTools.addPetReminderSwitch(binding.debugPanel, () -> {
            HunterProfile profile = profiles.getProfile().getValue();
            if (profile != null) {
                PetReminder.update(requireContext(), uid, profile);
            }
        });
        binding.settingsButton.setOnClickListener(
                v -> NotificationPermission.openSettings(requireContext()));
        profiles.getProfile().observe(getViewLifecycleOwner(), profile -> render());
        profiles.getProblem().observe(getViewLifecycleOwner(), problem -> {
            int shown = problem == null ? View.GONE : View.VISIBLE;
            binding.message.setVisibility(shown);
            binding.retryButton.setVisibility(shown);
            binding.message.setText(ErrorText.of(problem));
            binding.progress.setVisibility(problem == null
                    && profiles.getProfile().getValue() == null ? View.VISIBLE : View.GONE);
        });
        binding.retryButton.setOnClickListener(v -> profiles.observe(uid));
        viewModel.getSaveProblem().observe(getViewLifecycleOwner(), problem -> {
            if (problem != null) {
                viewModel.saveProblemShown();
                render();
                Snackbar.make(binding.getRoot(), ErrorText.of(problem), Snackbar.LENGTH_LONG)
                        .show();
            }
        });
        profiles.observe(uid);
        binding.historyRetryButton.setOnClickListener(v -> viewModel.observeHistory(uid));
        viewModel.getHistory().observe(getViewLifecycleOwner(), items -> renderHistory());
        viewModel.getHistoryProblem().observe(getViewLifecycleOwner(),
                problem -> renderHistory());
        viewModel.observeHistory(uid);
    }

    private void renderHistory() {
        List<NotificationItem> items = viewModel.getHistory().getValue();
        Exception problem = viewModel.getHistoryProblem().getValue();
        binding.historyRetryButton.setVisibility(problem == null ? View.GONE : View.VISIBLE);
        binding.historyMessage.setVisibility(
                problem != null || items == null ? View.VISIBLE : View.GONE);
        binding.historyMessage.setText(
                problem != null ? ErrorText.of(problem) : R.string.please_wait);
        if (problem == null && items != null && items.isEmpty()) {
            EmptyState.show(binding.empty, R.string.notify_history_empty,
                    R.string.notify_history_empty_hint);
        } else {
            EmptyState.hide(binding.empty);
        }
        binding.rows.removeAllViews();
        if (items == null || problem != null) {
            return;
        }
        for (NotificationItem item : items) {
            ItemNotificationBinding row =
                    ItemNotificationBinding.inflate(getLayoutInflater(), binding.rows, true);
            String time = item.getCreatedAt() == null ? ""
                    : MalaysiaTime.format(item.getCreatedAt().toDate());
            row.title.setText(item.getTitle());
            row.message.setText(item.getMessage());
            row.time.setText(item.getReadAt() != null ? time
                    : getString(R.string.notify_unread, time));
            row.getRoot().setOnClickListener(v -> {
                viewModel.markRead(uid, item);
                NotificationLink.open(NavHostFragment.findNavController(this), item.getType(),
                        item.getSpotKey());
            });
        }
    }

    /** Clicks only, so that showing the saved choice does not count as a new one. */
    private void setUpSwitch(MaterialSwitch view, String preference) {
        view.setOnClickListener(v -> {
            if (view.isChecked()) {
                wantedPreference = preference;
                permission.request();
            } else {
                viewModel.savePreference(uid, preference, false);
            }
        });
    }

    private void onPermission(boolean allowed) {
        String preference = wantedPreference;
        wantedPreference = null;
        if (preference == null || viewModel == null) {
            return;
        }
        if (allowed) {
            viewModel.savePreference(uid, preference, true);
            return;
        }
        render(); // The switch goes back to off.
        if (binding != null) {
            Snackbar.make(binding.getRoot(), R.string.notify_blocked, Snackbar.LENGTH_LONG)
                    .setAction(R.string.action_open_settings,
                            v -> NotificationPermission.openSettings(requireContext())).show();
        }
    }

    private void render() {
        HunterProfile profile = profiles.getProfile().getValue();
        if (binding == null || profile == null) {
            return;
        }
        HunterProfile.Preferences choices = profile.getPreferences() == null
                ? new HunterProfile.Preferences() : profile.getPreferences();
        binding.progress.setVisibility(View.GONE);
        binding.form.setVisibility(View.VISIBLE);
        binding.petSwitch.setChecked(choices.isPetReminder());
        binding.reviewSwitch.setChecked(choices.isReviewAlert());
        int blocked = (choices.isPetReminder() || choices.isReviewAlert())
                && !Notifier.isAllowed(requireContext()) ? View.VISIBLE : View.GONE;
        binding.blocked.setVisibility(blocked);
        binding.settingsButton.setVisibility(blocked);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (uid != null) {
            render(); // The user may come back from the settings.
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_WANTED, wantedPreference);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
