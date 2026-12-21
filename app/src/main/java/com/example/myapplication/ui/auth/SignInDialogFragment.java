package com.example.myapplication.ui.auth;

import android.app.Dialog;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.FragmentManager;
import androidx.navigation.Navigation;

import com.example.myapplication.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/** Tells a guest that the action they chose needs an account. */
public class SignInDialogFragment extends DialogFragment {

    private static final String TAG = "sign_in_dialog";
    private static final String ARG_ACTION = "action";

    static void show(@NonNull FragmentManager fragmentManager, @NonNull PendingAction action) {
        if (fragmentManager.isStateSaved() || fragmentManager.findFragmentByTag(TAG) != null) {
            return;
        }
        Bundle arguments = new Bundle();
        arguments.putString(ARG_ACTION, action.name());
        SignInDialogFragment dialog = new SignInDialogFragment();
        dialog.setArguments(arguments);
        dialog.showNow(fragmentManager, TAG);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        PendingAction action =
                PendingAction.valueOf(requireArguments().getString(ARG_ACTION));
        return new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.sign_in_dialog_title)
                .setMessage(R.string.sign_in_dialog_message)
                .setNegativeButton(R.string.action_not_now, null)
                .setPositiveButton(R.string.action_sign_in, (dialog, which) ->
                        AccountGate.openLogin(Navigation.findNavController(requireActivity(),
                                R.id.nav_host), action))
                .create();
    }
}
