package com.example.myapplication.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.auth.UserProfileChangeRequest;

/** Signs users in and out, and remembers whether somebody chose to browse as a guest. */
public class AuthRepository {

    private static final String PREFS_NAME = "session";
    private static final String KEY_GUEST = "guest";

    private final FirebaseAuth auth;
    private final SharedPreferences prefs;

    public AuthRepository(@NonNull Context context) {
        this(context, FirebaseAuth.getInstance());
    }

    @VisibleForTesting
    AuthRepository(@NonNull Context context, @NonNull FirebaseAuth auth) {
        this.auth = auth;
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isSignedIn() {
        return auth.getCurrentUser() != null;
    }

    @Nullable
    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    public boolean isGuest() {
        return prefs.getBoolean(KEY_GUEST, false);
    }

    public void setGuest(boolean guest) {
        prefs.edit().putBoolean(KEY_GUEST, guest).apply();
    }

    public void signInWithEmail(@NonNull String email, @NonNull String password,
            @NonNull ResultCallback<FirebaseUser> callback) {
        finishSignIn(auth.signInWithEmailAndPassword(email, password), callback);
    }

    public void register(@NonNull String name, @NonNull String email, @NonNull String password,
            @NonNull ResultCallback<FirebaseUser> callback) {
        Task<AuthResult> registration = auth.createUserWithEmailAndPassword(email, password)
                .onSuccessTask(result -> result.getUser()
                        .updateProfile(new UserProfileChangeRequest.Builder()
                                .setDisplayName(name).build())
                        // The account exists by now, so a failed name update is not a failure.
                        .continueWith(ignored -> result));
        finishSignIn(registration, callback);
    }

    public void signInWithGoogle(@NonNull String idToken,
            @NonNull ResultCallback<FirebaseUser> callback) {
        finishSignIn(auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)),
                callback);
    }

    public void sendPasswordReset(@NonNull String email, @NonNull ResultCallback<Void> callback) {
        auth.sendPasswordResetEmail(email)
                .addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(e -> callback.onError(AuthError.from(e)));
    }

    public void signOut() {
        auth.signOut();
        setGuest(false);
    }

    private void finishSignIn(@NonNull Task<AuthResult> task,
            @NonNull ResultCallback<FirebaseUser> callback) {
        task.addOnSuccessListener(result -> {
            setGuest(false);
            callback.onSuccess(result.getUser());
        }).addOnFailureListener(e -> callback.onError(AuthError.from(e)));
    }
}
