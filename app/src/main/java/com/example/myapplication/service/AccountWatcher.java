package com.example.myapplication.service;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.data.ProfileRepository;
import com.example.myapplication.model.HunterProfile;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Objects;

/** Follows the signed-in user while the app is on the screen. */
public class AccountWatcher {

    private final Context context;
    private final ReviewWatcher reviewWatcher;
    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final FirebaseAuth.AuthStateListener onAccount = this::onAccount;
    /** Whose phone this is. Registering once per start is enough. */
    @Nullable
    private String registeredUid;
    @Nullable
    private String uid;
    @Nullable
    private ListenerRegistration profileListener;

    public AccountWatcher(@NonNull Context context) {
        this.context = context.getApplicationContext();
        reviewWatcher = new ReviewWatcher(this.context);
    }

    public void start() {
        auth.addAuthStateListener(onAccount); // Also reports the current user at once.
    }

    public void stop() {
        auth.removeAuthStateListener(onAccount);
        follow(null);
    }

    private void onAccount(FirebaseAuth changed) {
        String current = changed.getUid();
        if (current != null && !current.equals(registeredUid)) {
            DeviceRegistration.register(current);
        }
        registeredUid = current;
        follow(current);
    }

    private void follow(@Nullable String newUid) {
        if (Objects.equals(uid, newUid)) {
            return;
        }
        uid = newUid;
        reviewWatcher.stop();
        if (profileListener != null) {
            profileListener.remove();
            profileListener = null;
        }
        if (newUid != null) {
            // A problem needs no message here: the screens that show the profile explain it.
            profileListener = new ProfileRepository().observeProfile(newUid,
                    profile -> onProfile(newUid, profile), problem -> { });
        }
    }

    private void onProfile(String owner, HunterProfile profile) {
        PetReminder.update(context, owner, profile);
        if (profile.getPreferences() != null && profile.getPreferences().isReviewAlert()) {
            reviewWatcher.start(owner);
        } else {
            reviewWatcher.forget(owner);
        }
    }
}
