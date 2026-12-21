package com.example.myapplication.ui.map;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.ui.PlaceholderFragment;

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
                        () -> navController.navigate(id));
            }
        }
        addDebugButton(getString(R.string.debug_clear_guest), () -> {
            new AuthRepository(requireContext()).setGuest(false);
            navController.navigate(R.id.loginFragment, null,
                    new NavOptions.Builder().setPopUpTo(R.id.nav_graph, true).build());
        });
    }
}
