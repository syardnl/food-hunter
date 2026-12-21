package com.example.myapplication.ui.map;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.ui.PlaceholderFragment;
import com.example.myapplication.ui.auth.AccountGate;
import com.example.myapplication.ui.auth.PendingAction;

public class MapFragment extends PlaceholderFragment {

    public MapFragment() {
        super(R.string.title_map);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Temporary: reach every other destination until the real screens link to each other.
        NavController navController = NavHostFragment.findNavController(this);
        for (NavDestination destination : navController.getGraph()) {
            int id = destination.getId();
            if (id != R.id.mapFragment && id != R.id.splashFragment) {
                addDebugButton(String.valueOf(destination.getLabel()),
                        () -> {
                            PendingAction action = PendingAction.forDestination(id);
                            if (action == null || AccountGate.check(requireActivity(), action)) {
                                navController.navigate(id);
                            }
                        });
            }
        }
    }
}
