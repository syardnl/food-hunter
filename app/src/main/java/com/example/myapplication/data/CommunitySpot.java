package com.example.myapplication.data;

import androidx.annotation.NonNull;

import com.example.myapplication.model.Spot;

/** A community spot with its document ID and its distance from the search centre. */
final class CommunitySpot {

    @NonNull
    final String id;
    @NonNull
    final Spot spot;
    final double distanceMetres;

    CommunitySpot(@NonNull String id, @NonNull Spot spot, double distanceMetres) {
        this.id = id;
        this.spot = spot;
        this.distanceMetres = distanceMetres;
    }
}
