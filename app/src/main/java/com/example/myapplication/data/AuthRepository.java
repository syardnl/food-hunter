package com.example.myapplication.data;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.exceptions.ClearCredentialException;

import com.example.myapplication.service.DeviceRegistration;
import com.example.myapplication.service.PetReminder;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserProfileChangeRequest;

/**
 * Signs users in and out, and remembers whether somebody chose to browse as a guest. Every sign-in
 * makes sure the user has a profile before it reports success.
 */
public class AuthRepository {

    private static final String TAG = "AuthRepository";
    private static final String PREFS_NAME = "session";
    private static final String KEY_GUEST = "guest";

    private final Context context;
    private final FirebaseAuth auth;
    private final ProfileRepository profiles;
    private final SharedPreferences prefs;

    public AuthRepository(@NonNull Context context) {
        this(context, FirebaseAuth.getInstance(), new ProfileRepository());
    }

    @VisibleForTesting
    AuthRepository(@NonNull Context context, @NonNull FirebaseAuth auth,
            @NonNull ProfileRepository profiles) {
        this.auth = auth;
        this.profiles = profiles;
        this.context = context.getApplicationContext();
        prefs = this.context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isSignedIn() {
        return auth.getCurrentUser() != null;
    }

    @Nullable
    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    /** Returns null for guests. */
    @Nullable
    public String getUid() {
        return auth.getUid();
    }

    public boolean isGuest() {
        return prefs.getBoolean(KEY_GUEST, false);
    }

    public void setGuest(boolean guest) {
        prefs.edit().putBoolean(KEY_GUEST, guest).apply();
    }

    public void signInWithEmail(@NonNull String email, @NonNull String password,
            @NonNull ResultCallback<FirebaseUser> callback) {
        finishSignIn(auth.signInWithEmailAndPassword(email, password), null, callback);
    }

    public void register(@NonNull String name, @NonNull String email, @NonNull String password,
            @NonNull ResultCallback<FirebaseUser> callback) {
        Task<AuthResult> registration = auth.createUserWithEmailAndPassword(email, password)
                .onSuccessTask(result -> result.getUser()
                        .updateProfile(new UserProfileChangeRequest.Builder()
                                .setDisplayName(name).build())
                        // The account exists by now, so a failed name update is not a failure.
                        .continueWith(ignored -> result));
        finishSignIn(registration, name, callback);
    }

    public void signInWithGoogle(@NonNull String idToken,
            @NonNull ResultCallback<FirebaseUser> callback) {
        finishSignIn(auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)),
                null, callback);
    }

    /** Reports success for unknown accounts too, so the screen cannot reveal who is registered. */
    public void sendPasswordReset(@NonNull String email, @NonNull ResultCallback<Void> callback) {
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(e -> {
                    AuthError error = AuthError.from(e);
                    if (error == AuthError.WRONG_CREDENTIALS
                            || error == AuthError.ACCOUNT_DISABLED) {
                        callback.onSuccess(null);
                    } else {
                        callback.onError(error);
                    }
                });
    }

    /** Removes this phone's push address first, which needs the account. */
    @NonNull
    public Task<Void> logOut() {
        String uid = getUid();
        Task<Void> removal =
                uid == null ? Tasks.forResult(null) : DeviceRegistration.unregister(uid);
        return removal.continueWith(ignored -> {
            signOut();
            return null;
        });
    }

    /** Also cancels the reminder and removes notifications, which belong to this user. */
    public void signOut() {
        PetReminder.cancel(context);
        NotificationManagerCompat.from(context).cancelAll();
        auth.signOut();
        setGuest(false);
        forgetGoogleAccount();
    }

    /** Lets the next person choose a Google account instead of reusing this one. */
    private void forgetGoogleAccount() {
        CredentialManager.create(context).clearCredentialStateAsync(
                new ClearCredentialStateRequest(), null, ContextCompat.getMainExecutor(context),
                new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override
                    public void onResult(Void result) {
                        // Nothing to do.
                    }

                    @Override
                    public void onError(@NonNull ClearCredentialException e) {
                        // The user is signed out of the app either way.
                        Log.w(TAG, "Google account state not cleared: "
                                + e.getClass().getSimpleName());
                    }
                });
    }

    /**
     * Creates the profile in the background for somebody who is already signed in. This repairs an
     * account whose first sign-up was interrupted. If it fails, the next app start tries again.
     */
    public void repairProfile() {
        FirebaseUser user = auth.getCurrentUser();
        if (user != null) {
            profiles.ensureProfile(user.getUid(), user.getDisplayName());
        }
    }

    /** @param newName the name typed at sign-up, or null to use the one stored in the account */
    private void finishSignIn(@NonNull Task<AuthResult> task, @Nullable String newName,
            @NonNull ResultCallback<FirebaseUser> callback) {
        task.addOnFailureListener(e -> callback.onError(AuthError.from(e)));
        task.addOnSuccessListener(result -> {
            FirebaseUser user = result.getUser();
            profiles.ensureProfile(user.getUid(), newName != null ? newName : user.getDisplayName())
                    .addOnSuccessListener(ignored -> {
                        setGuest(false);
                        callback.onSuccess(user);
                    })
                    .addOnFailureListener(e -> {
                        // Nothing works without a profile, so do not stay half signed in.
                        auth.signOut();
                        callback.onError(AuthError.PROFILE_FAILED);
                    });
        });
    }
}
