package com.example.myapplication.service;

import android.util.Log;

import androidx.annotation.NonNull;

import com.example.myapplication.data.NotificationRepository;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.installations.FirebaseInstallations;
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.concurrent.TimeUnit;

/** Saves this phone's push address (FCM token) for the signed-in user, and removes it again. */
public final class DeviceRegistration {

    private static final String TAG = "DeviceRegistration";
    /** Without internet, logging out must not wait for the server. */
    private static final long REMOVAL_SECONDS = 3;

    private DeviceRegistration() {
    }

    /** Works in the background. If it fails, the next app start tries again. */
    public static void register(@NonNull String uid) {
        Task<String> id = FirebaseInstallations.getInstance().getId();
        Task<String> token = FirebaseMessaging.getInstance().getToken();
        Tasks.whenAll(id, token).onSuccessTask(ignored -> {
            if (!uid.equals(FirebaseAuth.getInstance().getUid())) {
                return Tasks.forResult(null); // Logged out meanwhile.
            }
            return new NotificationRepository()
                    .registerDevice(uid, id.getResult(), token.getResult());
        }).addOnFailureListener(e -> // Never log the token itself.
                Log.w(TAG, "Not registered: " + e.getClass().getSimpleName()));
    }

    /**
     * Call it while the user is still signed in. Always succeeds, after a few seconds at most.
     * The token is made useless too, in case its document could not be deleted.
     */
    @NonNull
    public static Task<Void> unregister(@NonNull String uid) {
        Task<Void> removal = FirebaseInstallations.getInstance().getId()
                .onSuccessTask(id -> new NotificationRepository().unregisterDevice(uid, id));
        Task<Void> both = Tasks.whenAll(removal, FirebaseMessaging.getInstance().deleteToken());
        return Tasks.withTimeout(both, REMOVAL_SECONDS, TimeUnit.SECONDS)
                .continueWith(ignored -> null);
    }
}
