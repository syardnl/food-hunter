package com.example.myapplication.data;

import androidx.annotation.NonNull;

/** Called on the main thread with exactly one of the two outcomes. */
public interface ResultCallback<T> {

    void onSuccess(T result);

    void onError(@NonNull AuthError error);
}
