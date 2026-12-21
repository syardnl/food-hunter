package com.example.myapplication.util;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.myapplication.R;
import com.example.myapplication.service.Notifier;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.function.Consumer;

/** Asks for the notification permission. Only use it when the user turns on a reminder. */
public final class NotificationPermission {

    private final Fragment fragment;
    private final Consumer<Boolean> onResult;
    private final ActivityResultLauncher<String> launcher;

    /** Create it together with the fragment. */
    public NotificationPermission(@NonNull Fragment fragment,
            @NonNull Consumer<Boolean> onResult) {
        this.fragment = fragment;
        this.onResult = onResult;
        launcher = fragment.registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                ignored -> onResult.accept(Notifier.isAllowed(fragment.requireContext())));
    }

    /** Explains why, then shows Android's dialog. Answers at once if there is nothing to ask. */
    public void request() {
        Context context = fragment.requireContext();
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || Notifier.isAllowed(context)) {
            onResult.accept(Notifier.isAllowed(context));
            return;
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(R.string.notify_reason_title)
                .setMessage(R.string.notify_reason_message)
                .setPositiveButton(R.string.action_continue, (dialog, which) ->
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS))
                .setNegativeButton(R.string.action_not_now,
                        (dialog, which) -> onResult.accept(false))
                .setOnCancelListener(dialog -> onResult.accept(false))
                .show();
    }

    public static void openSettings(@NonNull Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, context.getPackageName()));
        } else {
            PermissionHelper.openAppSettings(context);
        }
    }
}
