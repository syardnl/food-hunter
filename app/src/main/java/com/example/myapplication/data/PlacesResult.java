package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.Place;

import java.util.List;

/** Places plus how trustworthy they are. */
public final class PlacesResult {

    @NonNull
    public final List<Place> places;
    /** Epoch milliseconds of the search that found these places. */
    public final long fetchedAt;
    /** Why these are older results, or null if the last search worked. */
    @Nullable
    public final PlacesException.Reason problem;

    PlacesResult(@NonNull List<Place> places, long fetchedAt,
            @Nullable PlacesException.Reason problem) {
        this.places = places;
        this.fetchedAt = fetchedAt;
        this.problem = problem;
    }
}
