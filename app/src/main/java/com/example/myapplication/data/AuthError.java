package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.example.myapplication.R;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuthException;

/** Every account problem the user can be told about, with its message. */
public enum AuthError {
    WRONG_CREDENTIALS(R.string.error_wrong_credentials),
    EMAIL_IN_USE(R.string.error_email_in_use),
    INVALID_EMAIL(R.string.error_invalid_email),
    WEAK_PASSWORD(R.string.error_weak_password),
    NETWORK(R.string.error_network),
    TOO_MANY_REQUESTS(R.string.error_too_many_requests),
    GOOGLE_NOT_CONFIGURED(R.string.error_google_not_configured),
    NO_GOOGLE_ACCOUNT(R.string.error_no_google_account),
    PROFILE_FAILED(R.string.error_profile_failed),
    ACCOUNT_DISABLED(R.string.error_account_disabled),
    NOT_ENABLED(R.string.error_sign_in_not_enabled),
    UNKNOWN(R.string.error_unknown);

    @StringRes
    private final int message;

    AuthError(@StringRes int message) {
        this.message = message;
    }

    @StringRes
    public int getMessage() {
        return message;
    }

    @NonNull
    static AuthError from(@NonNull Exception exception) {
        if (exception instanceof FirebaseNetworkException) {
            return NETWORK;
        }
        if (exception instanceof FirebaseTooManyRequestsException) {
            return TOO_MANY_REQUESTS;
        }
        return exception instanceof FirebaseAuthException
                ? fromCode(((FirebaseAuthException) exception).getErrorCode())
                : UNKNOWN;
    }

    /** Unknown email and wrong password look the same, so nobody can probe for accounts. */
    @NonNull
    static AuthError fromCode(@NonNull String code) {
        switch (code) {
            case "ERROR_INVALID_CREDENTIAL":
            case "ERROR_WRONG_PASSWORD":
            case "ERROR_USER_NOT_FOUND":
                return WRONG_CREDENTIALS;
            case "ERROR_EMAIL_ALREADY_IN_USE":
            case "ERROR_ACCOUNT_EXISTS_WITH_DIFFERENT_CREDENTIAL":
                return EMAIL_IN_USE;
            case "ERROR_INVALID_EMAIL":
                return INVALID_EMAIL;
            case "ERROR_WEAK_PASSWORD":
                return WEAK_PASSWORD;
            case "ERROR_USER_DISABLED":
                return ACCOUNT_DISABLED;
            case "ERROR_OPERATION_NOT_ALLOWED":
                return NOT_ENABLED;
            default:
                return UNKNOWN;
        }
    }
}
