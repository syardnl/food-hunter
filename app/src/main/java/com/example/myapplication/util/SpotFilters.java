package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.SpotFilter;
import com.example.myapplication.model.SpotItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Applies a SpotFilter to spots that are already loaded. */
public final class SpotFilters {

    /** Closest first; equally far spots by name. */
    private static final Comparator<SpotItem> CLOSEST_FIRST =
            Comparator.comparingDouble(SpotItem::getDistanceMetres)
                    .thenComparing(SpotItem::getName, String.CASE_INSENSITIVE_ORDER);

    private SpotFilters() {
    }

    @NonNull
    public static List<SpotItem> apply(@NonNull List<SpotItem> spots,
            @NonNull SpotFilter filter) {
        String query = normalise(filter.query);
        List<SpotItem> matches = new ArrayList<>();
        for (SpotItem spot : spots) {
            if (matchesText(spot, query)
                    && (filter.kind == null || filter.kind == spot.getKind())
                    && (!filter.goodRatingOnly || isWellRated(spot))
                    && (filter.isAnywhere()
                            || spot.getDistanceMetres() <= filter.maxDistanceMetres)) {
                matches.add(spot);
            }
        }
        Collections.sort(matches, CLOSEST_FIRST);
        return matches;
    }

    /** Rated by at least one app user, 4 stars or more on average. */
    private static boolean isWellRated(SpotItem spot) {
        return spot.getRatingCount() > 0 && spot.getAverageRating() >= SpotFilter.GOOD_RATING;
    }

    private static boolean matchesText(SpotItem spot, String query) {
        return query.isEmpty() || normalise(spot.getName()).contains(query)
                || normalise(spot.getDescription()).contains(query);
    }

    /** Ignores letter case and extra spaces. */
    private static String normalise(@Nullable String text) {
        return text == null ? ""
                : text.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
    }
}
