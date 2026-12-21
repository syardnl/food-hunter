package com.example.myapplication.ui.auth;

import androidx.annotation.IdRes;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;

/** Draws nothing: it picks the first screen while the system splash screen is still showing. */
public class SplashFragment extends Fragment {

    @Override
    public void onStart() {
        super.onStart();
        AuthRepository auth = new AuthRepository(requireContext());
        auth.repairProfile();
        @IdRes int next = auth.isSignedIn() || auth.isGuest()
                ? R.id.mapFragment
                : R.id.loginFragment;
        NavController navController = NavHostFragment.findNavController(this);
        navController.navigate(next, null, new NavOptions.Builder()
                .setPopUpTo(R.id.splashFragment, true)
                .build());
    }
}
