package com.example.myapplication.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.databinding.FragmentProfileBinding;
import com.example.myapplication.util.AccountInput;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseUser;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        FirebaseUser user = new AuthRepository(requireContext()).getCurrentUser();
        if (user != null) {
            binding.name.setText(AccountInput.displayNameOrDefault(user.getDisplayName()));
            binding.email.setText(user.getEmail());
        }
        binding.logOutButton.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.log_out_title)
                .setMessage(R.string.log_out_message)
                .setNegativeButton(R.string.action_cancel, null)
                .setPositiveButton(R.string.action_log_out, (dialog, which) -> logOut())
                .show());
    }

    private void logOut() {
        new AuthRepository(requireContext()).signOut();
        // Emptying the back stack also destroys the view models that hold this user's data.
        NavHostFragment.findNavController(this).navigate(R.id.loginFragment, null,
                new NavOptions.Builder().setPopUpTo(R.id.nav_graph, true).build());
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
