package com.example.myapplication.ui;

import android.content.Context;
import android.text.format.DateUtils;

import androidx.annotation.NonNull;

import com.example.myapplication.R;
import com.example.myapplication.data.NearbyResult;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotSource;

/** What Map and Search must tell the user about the nearby results. */
public enum NearbyMessage {
    /** Everything is up to date. */
    NONE,
    /** Both sources answered, but there is nothing nearby. */
    EMPTY,
    /** There is nothing to show because a source failed. */
    ERROR,
    /** The Geoapify places come from an earlier search. */
    OLD_PLACES,
    /** Only community spots could be loaded. */
    PLACES_MISSING,
    COMMUNITY_PROBLEM;

    @NonNull
    public static NearbyMessage of(@NonNull NearbyResult result) {
        if (result.items.isEmpty()) {
            return result.isUpToDate() ? EMPTY : ERROR;
        }
        if (result.placesProblem != null) {
            return hasPlaces(result) ? OLD_PLACES : PLACES_MISSING;
        }
        return result.communityProblem ? COMMUNITY_PROBLEM : NONE;
    }

    /** Empty for NONE. */
    @NonNull
    public String text(@NonNull Context context, @NonNull NearbyResult result) {
        switch (this) {
            case EMPTY:
                return context.getString(R.string.nearby_empty);
            case ERROR:
                return context.getString(result.placesProblem == null
                        ? R.string.nearby_community_problem
                        : ErrorText.ofPlaces(result.placesProblem));
            case OLD_PLACES:
                return context.getString(R.string.nearby_old_places,
                        context.getString(ErrorText.ofPlaces(result.placesProblem)),
                        DateUtils.formatDateTime(context, result.placesFetchedAt,
                                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_TIME
                                        | DateUtils.FORMAT_ABBREV_MONTH));
            case PLACES_MISSING:
                return context.getString(R.string.nearby_places_missing,
                        context.getString(ErrorText.ofPlaces(result.placesProblem)));
            case COMMUNITY_PROBLEM:
                return context.getString(R.string.nearby_community_problem);
            default:
                return "";
        }
    }

    private static boolean hasPlaces(NearbyResult result) {
        for (SpotItem item : result.items) {
            if (item.getSource() == SpotSource.GEOAPIFY) {
                return true;
            }
        }
        return false;
    }
}
