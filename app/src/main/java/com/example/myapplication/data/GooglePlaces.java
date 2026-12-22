package com.example.myapplication.data;

import android.content.Context;

import androidx.annotation.NonNull;

/** The public setup step of the Google Places client. */
public final class GooglePlaces {

    private GooglePlaces() {
    }

    /** Call once in Application.onCreate. */
    public static void useApp(@NonNull Context context) {
        GooglePlacesClient.useApp(context.getApplicationContext());
    }
}
