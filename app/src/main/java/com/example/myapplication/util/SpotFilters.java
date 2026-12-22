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

    private SpotFilters() {
    }

    @NonNull
    public static List<SpotItem> apply(@NonNull List<SpotItem> spots,
            @NonNull SpotFilter filter) {
        String query = normalise(filter.query);
        List<SpotItem> matches = new ArrayList<>();
        for (SpotItem spot : spots) {
            if (matchesText(spot, query) && matchesPrice(spot, filter.maxPriceSen)
                    && (filter.halal == null || filter.halal == spot.getHalalStatus())
                    && spot.getDistanceMetres() <= filter.maxDistanceMetres) {
                matches.add(spot);
            }
        }
        Collections.sort(matches, comparator(filter.sort));
        return matches;
    }

    /** Equal spots are ordered by name. */
    private static Comparator<SpotItem> comparator(SpotFilter.Sort sort) {
        Comparator<SpotItem> order;
        switch (sort) {
            case CHEAPEST:
                order = Comparator.comparingInt(spot -> spot.getPriceMinSen() == null
                        ? Integer.MAX_VALUE : spot.getPriceMinSen());
                break;
            case BEST_RATED:
                // No rating counts as 0, which is below every real rating.
                order = Comparator.comparingDouble(spot -> -spot.getAverageRating());
                break;
            default:
                order = Comparator.comparingDouble(SpotItem::getDistanceMetres);
        }
        return order.thenComparing(SpotItem::getName, String.CASE_INSENSITIVE_ORDER);
    }

    /**
     * A spot matches if its cheapest food costs at most the chosen price.
     * Unknown and impossible prices only match "any price".
     */
    private static boolean matchesPrice(SpotItem spot, @Nullable Integer maxSen) {
        if (maxSen == null) {
            return true;
        }
        Integer min = spot.getPriceMinSen();
        Integer max = spot.getPriceMaxSen();
        return min != null && PriceRules.isValidRange(min, max) && min <= maxSen;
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
