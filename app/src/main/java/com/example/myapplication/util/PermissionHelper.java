package com.example.myapplication.util;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.provider.Settings;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.myapplication.R;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.function.Consumer;

/** Asks for location access. Create it as a field of the fragment, before the fragment starts. */
public final class PermissionHelper {

    public enum LocationAccess {
        PRECISE,
        APPROXIMATE,
        /** Refused, but Android will show its dialog again. */
        DENIED,
        /** Android no longer shows its dialog, so only the system settings can change this. */
        DENIED_PERMANENTLY
    }

    private static final String FINE = Manifest.permission.ACCESS_FINE_LOCATION;
    private static final String COARSE = Manifest.permission.ACCESS_COARSE_LOCATION;

    private final Fragment fragment;
    private final Consumer<LocationAccess> onResult;
    private final ActivityResultLauncher<String[]> launcher;

    public PermissionHelper(@NonNull Fragment fragment,
            @NonNull Consumer<LocationAccess> onResult) {
        this.fragment = fragment;
        this.onResult = onResult;
        launcher = fragment.registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(),
                ignored -> onResult.accept(accessAfterRequest()));
    }

    /** Never returns DENIED_PERMANENTLY, because Android only reveals that after a request. */
    @NonNull
    public static LocationAccess currentAccess(@NonNull Context context) {
        if (isGranted(context, FINE)) {
            return LocationAccess.PRECISE;
        }
        return isGranted(context, COARSE) ? LocationAccess.APPROXIMATE : LocationAccess.DENIED;
    }

    /** Explains why, then shows the system dialog. Refusing the explanation counts as DENIED. */
    public void requestLocation() {
        new MaterialAlertDialogBuilder(fragment.requireContext())
                .setTitle(R.string.location_reason_title)
                .setMessage(R.string.location_reason_message)
                .setPositiveButton(R.string.action_continue,
                        (dialog, which) -> launcher.launch(new String[]{FINE, COARSE}))
                .setNegativeButton(R.string.action_not_now,
                        (dialog, which) -> onResult.accept(LocationAccess.DENIED))
                .setOnCancelListener(dialog -> onResult.accept(LocationAccess.DENIED))
                .show();
    }

    public static void openAppSettings(@NonNull Context context) {
        context.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", context.getPackageName(), null)));
    }

    private LocationAccess accessAfterRequest() {
        LocationAccess access = currentAccess(fragment.requireContext());
        return access == LocationAccess.DENIED
                && !fragment.shouldShowRequestPermissionRationale(FINE)
                ? LocationAccess.DENIED_PERMANENTLY
                : access;
    }

    private static boolean isGranted(Context context, String permission) {
        return ContextCompat.checkSelfPermission(context, permission)
                == PackageManager.PERMISSION_GRANTED;
    }
}
