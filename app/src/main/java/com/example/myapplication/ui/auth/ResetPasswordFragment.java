package com.example.myapplication.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthError;
import com.example.myapplication.databinding.FragmentResetPasswordBinding;
import com.example.myapplication.ui.Motion;
import com.example.myapplication.util.AccountInput;
import com.google.android.material.snackbar.Snackbar;

public class ResetPasswordFragment extends Fragment {

    private FragmentResetPasswordBinding binding;
    private AuthViewModel viewModel;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentResetPasswordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Motion.stance(binding.heroPet);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);
        viewModel.getState().observe(getViewLifecycleOwner(), this::render);
        binding.sendButton.setOnClickListener(v -> send());
        binding.email.setOnEditorActionListener((v, actionId, event) -> {
            send();
            return true;
        });
        binding.backToLoginButton.setOnClickListener(
                v -> NavHostFragment.findNavController(this).popBackStack());
    }

    private void send() {
        String email = AccountInput.clean(binding.email.getText());
        boolean valid = AccountInput.isValidEmail(email);
        binding.emailLayout.setError(valid ? null : getString(R.string.error_invalid_email));
        if (valid) {
            viewModel.sendPasswordReset(email);
        }
    }

    private void render(@NonNull AuthViewModel.State state) {
        boolean busy = state.status == AuthViewModel.Status.LOADING;
        boolean sent = state.status == AuthViewModel.Status.SUCCESS;
        binding.progress.setVisibility(busy ? View.VISIBLE : View.INVISIBLE);
        binding.sendButton.setEnabled(!busy);
        // Set the text while visible, so that TalkBack announces it.
        binding.status.setVisibility(sent ? View.VISIBLE : View.GONE);
        binding.status.setText(sent ? getString(R.string.reset_neutral_message) : null);
        if (state.error != null) {
            showError(state.error);
            viewModel.errorShown();
        }
    }

    private void showError(@NonNull AuthError error) {
        if (error == AuthError.INVALID_EMAIL) {
            binding.emailLayout.setError(getString(error.getMessage()));
        } else {
            Snackbar.make(binding.getRoot(), error.getMessage(), Snackbar.LENGTH_LONG).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
