package com.example.myapplication.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.myapplication.R;
import com.example.myapplication.data.PlacesException;
import com.example.myapplication.data.SpotUnavailableException;
import com.google.firebase.firestore.FirebaseFirestoreException;

/** Turns a failed load or save into words. */
public final class ErrorText {

    private ErrorText() {
    }

    @StringRes
    public static int of(@Nullable Exception problem) {
        if (problem instanceof SpotUnavailableException) {
            return R.string.spot_unavailable;
        }
        if (problem instanceof PlacesException) {
            return ofPlaces(((PlacesException) problem).reason);
        }
        if (problem instanceof FirebaseFirestoreException) {
            switch (((FirebaseFirestoreException) problem).getCode()) {
                case UNAVAILABLE:
                case DEADLINE_EXCEEDED:
                    return R.string.error_network;
                case PERMISSION_DENIED:
                case UNAUTHENTICATED:
                    return R.string.error_not_allowed;
                case RESOURCE_EXHAUSTED:
                    return R.string.error_database_limit;
                default:
                    return R.string.error_unknown;
            }
        }
        return R.string.error_unknown;
    }

    @StringRes
    static int ofPlaces(@NonNull PlacesException.Reason reason) {
        switch (reason) {
            case NETWORK:
                return R.string.places_problem_network;
            case DAILY_LIMIT:
                return R.string.places_problem_limit;
            case NO_KEY:
            case KEY_REJECTED:
                return R.string.places_problem_key;
            default:
                return R.string.places_problem_other;
        }
    }
}
