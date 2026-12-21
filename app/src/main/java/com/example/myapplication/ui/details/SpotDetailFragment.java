package com.example.myapplication.ui.details;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.example.myapplication.R;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.ui.PlaceholderFragment;
import com.example.myapplication.ui.auth.AccountGate;
import com.example.myapplication.ui.auth.PendingAction;
import com.example.myapplication.util.Directions;
import com.example.myapplication.viewmodel.MapViewModel;
import com.google.android.material.snackbar.Snackbar;

public class SpotDetailFragment extends PlaceholderFragment {

    private static final String ARG_SPOT_KEY = "spotKey";

    @NonNull
    public static Bundle arguments(@NonNull String spotKey) {
        Bundle arguments = new Bundle();
        arguments.putString(ARG_SPOT_KEY, spotKey);
        return arguments;
    }

    public SpotDetailFragment() {
        super(R.string.title_spot_detail);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Temporary: step 9.2 loads the spot itself, also when it is not nearby.
        SpotItem spot = new ViewModelProvider(requireActivity()).get(MapViewModel.class)
                .findSpot(getArguments() == null ? null : getArguments().getString(ARG_SPOT_KEY));
        setTitle(spot == null ? getString(R.string.spot_not_loaded) : spot.getName());
        if (spot != null) {
            addDebugButton(getString(R.string.action_directions), () -> {
                if (!Directions.open(requireContext(), spot.getLatitude(), spot.getLongitude(),
                        spot.getName())) {
                    Snackbar.make(requireView(), R.string.no_maps_app, Snackbar.LENGTH_LONG)
                            .show();
                }
            });
        }
        // Temporary: phases 9, 11, 12 and 15 replace these with the real buttons.
        for (PendingAction action : new PendingAction[]{PendingAction.FAVOURITE,
                PendingAction.CHECK_IN, PendingAction.WRITE_REVIEW, PendingAction.EDIT_SPOT}) {
            addDebugButton(getString(R.string.debug_action, action.name()), () -> {
                if (AccountGate.check(requireActivity(), action)) {
                    run(action);
                }
            });
        }
        AccountGate.onReturn(this, R.id.spotDetailFragment, this::run);
    }

    private void run(@NonNull PendingAction action) {
        Snackbar.make(requireView(), getString(R.string.debug_action_done, action.name()),
                Snackbar.LENGTH_LONG).show();
    }
}
