package com.example.myapplication.ui.auth;

import android.os.Bundle;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.SavedStateHandle;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.example.myapplication.R;
import com.example.myapplication.data.AuthRepository;

import java.util.function.Consumer;

/** Asks guests to sign in, then takes them back to what they wanted to do. */
public final class AccountGate {

    private static final String KEY_ACTION = "pendingAction";

    private AccountGate() {
    }

    /** Returns true if signed in. Otherwise shows the sign-in dialog and returns false. */
    public static boolean check(@NonNull FragmentActivity activity,
            @NonNull PendingAction action) {
        if (new AuthRepository(activity).isSignedIn()) {
            return true;
        }
        SignInDialogFragment.show(activity.getSupportFragmentManager(), action);
        return false;
    }

    /** Call from onViewCreated: runs the action once if the user has just signed in to do it. */
    public static void onReturn(@NonNull Fragment screen, @IdRes int destination,
            @NonNull Consumer<PendingAction> onAction) {
        SavedStateHandle state = NavHostFragment.findNavController(screen)
                .getBackStackEntry(destination).getSavedStateHandle();
        state.<String>getLiveData(KEY_ACTION).observe(screen.getViewLifecycleOwner(), name -> {
            if (name != null) {
                state.set(KEY_ACTION, null);
                onAction.accept(PendingAction.valueOf(name));
            }
        });
    }

    static void openLogin(@NonNull NavController navController, @NonNull PendingAction action) {
        Bundle arguments = new Bundle();
        arguments.putString(KEY_ACTION, action.name());
        navController.navigate(R.id.loginFragment, arguments,
                new NavOptions.Builder().setLaunchSingleTop(true).build());
    }

    /** Leaves Login or Sign up after a successful sign-in. */
    static void finishSignIn(@NonNull NavController navController) {
        PendingAction action = pendingAction(navController);
        if (action == null) {
            openMap(navController);
            return;
        }
        navController.popBackStack(R.id.loginFragment, true);
        NavBackStackEntry previous = navController.getCurrentBackStackEntry();
        if (action.tab != 0) {
            navController.navigate(action.tab, null,
                    new NavOptions.Builder().setPopUpTo(R.id.mapFragment, false).build());
        } else if (previous != null) {
            previous.getSavedStateHandle().set(KEY_ACTION, action.name());
        }
    }

    /** Leaves Login without signing in, back to where the guest was. */
    static void continueAsGuest(@NonNull NavController navController) {
        if (pendingAction(navController) == null) {
            openMap(navController);
        } else {
            navController.popBackStack(R.id.loginFragment, true);
        }
    }

    /** Clears the whole back stack, so Back from Map leaves the app. */
    private static void openMap(@NonNull NavController navController) {
        navController.navigate(R.id.mapFragment, null,
                new NavOptions.Builder().setPopUpTo(R.id.nav_graph, true).build());
    }

    @Nullable
    private static PendingAction pendingAction(@NonNull NavController navController) {
        // Login stays below Sign up, so both read the action from Login's arguments.
        Bundle arguments = navController.getBackStackEntry(R.id.loginFragment).getArguments();
        String name = arguments == null ? null : arguments.getString(KEY_ACTION);
        return name == null ? null : PendingAction.valueOf(name);
    }
}
