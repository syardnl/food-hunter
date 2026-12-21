package com.example.myapplication.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.databinding.FragmentLoginBinding;

public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentLoginBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        NavController navController = NavHostFragment.findNavController(this);
        // Single top: a quick double tap must not open the screen twice.
        NavOptions once = new NavOptions.Builder().setLaunchSingleTop(true).build();
        binding.forgotPasswordButton.setOnClickListener(
                v -> navController.navigate(R.id.resetPasswordFragment, null, once));
        binding.createAccountButton.setOnClickListener(
                v -> navController.navigate(R.id.signUpFragment, null, once));
        binding.guestButton.setOnClickListener(v -> {
            new AuthRepository(requireContext()).setGuest(true);
            navController.navigate(R.id.mapFragment, null,
                    new NavOptions.Builder().setPopUpTo(R.id.nav_graph, true).build());
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
