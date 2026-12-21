package com.example.myapplication.ui.details;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.R;
import com.example.myapplication.ui.PlaceholderFragment;
import com.example.myapplication.ui.auth.AccountGate;
import com.example.myapplication.ui.auth.PendingAction;
import com.google.android.material.snackbar.Snackbar;

public class SpotDetailFragment extends PlaceholderFragment {

    public SpotDetailFragment() {
        super(R.string.title_spot_detail);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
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
