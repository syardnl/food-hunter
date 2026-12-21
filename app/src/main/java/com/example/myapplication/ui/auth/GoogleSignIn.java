package com.example.myapplication.ui.auth;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.os.CancellationSignal;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;

import com.example.myapplication.data.AuthError;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;

/** Opens the Google account picker and returns the ID token that Firebase needs. */
final class GoogleSignIn {

    interface Callback {

        void onIdToken(@NonNull String idToken);

        void onCancelled();

        void onError(@NonNull AuthError error);
    }

    private static final String TAG = "GoogleSignIn";

    private GoogleSignIn() {
    }

    static void requestIdToken(@NonNull Activity activity, @NonNull CancellationSignal cancel,
            @NonNull Callback callback) {
        String webClientId = webClientId(activity);
        if (webClientId == null) {
            callback.onError(AuthError.GOOGLE_NOT_CONFIGURED);
            return;
        }
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(new GetSignInWithGoogleOption.Builder(webClientId).build())
                .build();
        CredentialManager.create(activity).getCredentialAsync(activity, request, cancel,
                ContextCompat.getMainExecutor(activity),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        Credential credential = response.getCredential();
                        if (GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                                .equals(credential.getType())) {
                            callback.onIdToken(GoogleIdTokenCredential
                                    .createFrom(credential.getData()).getIdToken());
                        } else {
                            callback.onError(AuthError.UNKNOWN);
                        }
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        // A missing SHA-1 fingerprint can also arrive here as "cancelled".
                        Log.w(TAG, "No credential: " + e.getClass().getSimpleName() + ", " + e.getMessage());
                        if (e instanceof GetCredentialCancellationException) {
                            callback.onCancelled();
                        } else if (e instanceof NoCredentialException) {
                            callback.onError(AuthError.NO_GOOGLE_ACCOUNT);
                        } else {
                            callback.onError(AuthError.UNKNOWN);
                        }
                    }
                });
    }

    /**
     * The google-services plugin only creates this string once Google sign-in is turned on and a new
     * google-services.json is downloaded, so it cannot be a normal R.string reference.
     */
    @Nullable
    @SuppressLint("DiscouragedApi")
    private static String webClientId(@NonNull Context context) {
        int id = context.getResources()
                .getIdentifier("default_web_client_id", "string", context.getPackageName());
        return id == 0 ? null : context.getString(id);
    }
}
