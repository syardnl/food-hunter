package com.example.myapplication.ui.auth;

import android.os.Bundle;
import android.os.CancellationSignal;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthError;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.databinding.FragmentLoginBinding;
import com.example.myapplication.util.AccountInput;
import com.google.android.material.snackbar.Snackbar;

public class LoginFragment extends Fragment {

    private FragmentLoginBinding binding;
    private AuthViewModel viewModel;
    /** Not null while the Google account picker is open. */
    @Nullable
    private CancellationSignal googleRequest;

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
            openMap();
        });

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(getViewLifecycleOwner(), this::render);
        binding.signInButton.setOnClickListener(v -> signIn());
        binding.googleButton.setOnClickListener(v -> signInWithGoogle());
        binding.password.setOnEditorActionListener((v, actionId, event) -> {
            signIn();
            return true;
        });
    }

    private void signIn() {
        String email = AccountInput.clean(binding.email.getText());
        // Spaces can be part of a password, so it is not trimmed.
        String password = String.valueOf(binding.password.getText());
        boolean emailOk = AccountInput.isValidEmail(email);
        boolean passwordOk = !password.isEmpty();
        binding.emailLayout.setError(emailOk ? null : getString(R.string.error_invalid_email));
        binding.passwordLayout.setError(
                passwordOk ? null : getString(R.string.error_empty_password));
        if (emailOk && passwordOk) {
            viewModel.signIn(email, password);
        }
    }

    private void signInWithGoogle() {
        if (googleRequest != null) {
            return;
        }
        googleRequest = new CancellationSignal();
        GoogleSignIn.requestIdToken(requireActivity(), googleRequest, new GoogleSignIn.Callback() {
            @Override
            public void onIdToken(@NonNull String idToken) {
                googleRequest = null;
                viewModel.signInWithGoogle(idToken);
            }

            @Override
            public void onCancelled() {
                googleRequest = null;
            }

            @Override
            public void onError(@NonNull AuthError error) {
                googleRequest = null;
                if (binding != null) {
                    showError(error);
                }
            }
        });
    }

    private void render(@NonNull AuthViewModel.State state) {
        boolean busy = state.status == AuthViewModel.Status.LOADING;
        binding.progress.setVisibility(busy ? View.VISIBLE : View.INVISIBLE);
        for (View button : new View[]{binding.signInButton, binding.googleButton,
                binding.forgotPasswordButton, binding.createAccountButton, binding.guestButton}) {
            button.setEnabled(!busy);
        }
        if (state.status == AuthViewModel.Status.SUCCESS) {
            openMap();
        } else if (state.error != null) {
            showError(state.error);
            viewModel.errorShown();
        }
    }

    private void showError(@NonNull AuthError error) {
        if (error == AuthError.WRONG_CREDENTIALS) {
            binding.passwordLayout.setError(getString(error.getMessage()));
        } else if (error == AuthError.INVALID_EMAIL) {
            binding.emailLayout.setError(getString(error.getMessage()));
        } else {
            Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
        }
    }

    /** Clears Login from the back stack, so Back from Map leaves the app. */
    private void openMap() {
        NavHostFragment.findNavController(this).navigate(R.id.mapFragment, null,
                new NavOptions.Builder().setPopUpTo(R.id.nav_graph, true).build());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (googleRequest != null) {
            googleRequest.cancel();
        }
        binding = null;
    }
}
