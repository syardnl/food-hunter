package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.SpotItem;

import java.util.List;

/** Nearby food from both sources, and which parts are old or missing. */
public final class NearbyResult {

    @NonNull
    public final List<SpotItem> items;
    /** Why the last Geoapify search failed, or null if it worked. */
    @Nullable
    public final PlacesException.Reason placesProblem;
    /** When the Geoapify places were found (epoch milliseconds), or 0 if there are none. */
    public final long placesFetchedAt;
    /** True if community spots or ratings could not be loaded from the server. */
    public final boolean communityProblem;

    public NearbyResult(@NonNull List<SpotItem> items,
            @Nullable PlacesException.Reason placesProblem, long placesFetchedAt,
            boolean communityProblem) {
        this.items = items;
        this.placesProblem = placesProblem;
        this.placesFetchedAt = placesFetchedAt;
        this.communityProblem = communityProblem;
    }

    /** False if the list may be old or incomplete. The screen must then say so. */
    public boolean isUpToDate() {
        return placesProblem == null && !communityProblem;
    }
}
