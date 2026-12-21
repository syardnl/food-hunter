package com.example.myapplication.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthError;
import com.example.myapplication.databinding.FragmentSignUpBinding;
import com.example.myapplication.util.AccountInput;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.TextInputLayout;

public class SignUpFragment extends Fragment {

    private FragmentSignUpBinding binding;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentSignUpBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(getViewLifecycleOwner(), this::render);
        binding.signUpButton.setOnClickListener(v -> signUp());
        binding.confirmPassword.setOnEditorActionListener((v, actionId, event) -> {
            signUp();
            return true;
        });
        binding.backToLoginButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
    }

    private void signUp() {
        String name = AccountInput.cleanName(binding.name.getText());
        String email = AccountInput.clean(binding.email.getText());
        String password = String.valueOf(binding.password.getText());
        String confirmation = String.valueOf(binding.confirmPassword.getText());
        // Single & so that every wrong field is marked at once.
        boolean valid = check(binding.nameLayout, AccountInput.isValidName(name),
                R.string.error_name_length)
                & check(binding.emailLayout, AccountInput.isValidEmail(email),
                R.string.error_invalid_email)
                & check(binding.passwordLayout, AccountInput.isValidNewPassword(password),
                R.string.error_password_short)
                & check(binding.confirmPasswordLayout, password.equals(confirmation),
                R.string.error_password_mismatch);
        if (valid) {
            viewModel.register(name, email, password);
        }
    }

    private boolean check(TextInputLayout field, boolean ok, @StringRes int message) {
        field.setError(ok ? null : getString(message));
        return ok;
    }

    private void render(@NonNull AuthViewModel.State state) {
        boolean busy = state.status == AuthViewModel.Status.LOADING;
        binding.progress.setVisibility(busy ? View.VISIBLE : View.INVISIBLE);
        binding.signUpButton.setEnabled(!busy);
        binding.backToLoginButton.setEnabled(!busy);
        if (state.status == AuthViewModel.Status.SUCCESS) {
            openMap();
        } else if (state.error != null) {
            showError(state.error);
            viewModel.errorShown();
        }
    }

    private void showError(@NonNull AuthError error) {
        if (error == AuthError.EMAIL_IN_USE || error == AuthError.INVALID_EMAIL) {
            binding.emailLayout.setError(getString(error.getMessage()));
        } else if (error == AuthError.WEAK_PASSWORD) {
            binding.passwordLayout.setError(getString(error.getMessage()));
        } else {
            Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
        }
    }

    private void openMap() {
        NavHostFragment.findNavController(this).navigate(R.id.mapFragment, null,
                new NavOptions.Builder().setPopUpTo(R.id.nav_graph, true).build());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
