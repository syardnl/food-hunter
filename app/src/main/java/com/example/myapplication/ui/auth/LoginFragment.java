package com.example.myapplication.ui.auth;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.ui.PlaceholderFragment;

public class LoginFragment extends PlaceholderFragment {

    public LoginFragment() {
        super(R.string.title_login);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // Temporary: the way past Login until steps 4.1 and 4.7 build the real buttons.
        addDebugButton(getString(R.string.debug_continue_as_guest), () -> {
            new AuthRepository(requireContext()).setGuest(true);
            NavHostFragment.findNavController(this).navigate(R.id.mapFragment, null,
                    new NavOptions.Builder().setPopUpTo(R.id.nav_graph, true).build());
        });
    }
}
