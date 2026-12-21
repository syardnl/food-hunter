package com.example.myapplication.data;

import androidx.annotation.NonNull;

/**
 * Geoapify could not answer. It has no cause on purpose: the original exception can contain the
 * request address, and that includes the API key.
 */
public class PlacesException extends Exception {

    public enum Reason {
        NO_KEY,
        KEY_REJECTED,
        DAILY_LIMIT,
        NETWORK,
        /** Geoapify does not know this place. */
        NOT_FOUND,
        BAD_ANSWER
    }

    @NonNull
    public final Reason reason;

    PlacesException(@NonNull Reason reason) {
        super(reason.name());
        this.reason = reason;
    }
}
