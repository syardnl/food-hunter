package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.PriceBand;
import com.example.myapplication.model.SpotFilter;
import com.example.myapplication.model.SpotItem;

import java.util.ArrayList;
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
            if (matchesText(spot, query) && matchesPrice(spot, filter.price)
                    && (filter.halal == null || filter.halal == spot.getHalalStatus())
                    && spot.getDistanceMetres() <= filter.maxDistanceMetres) {
                matches.add(spot);
            }
        }
        return matches;
    }

    /** Unknown and impossible prices only match "any price". */
    private static boolean matchesPrice(SpotItem spot, @Nullable PriceBand wanted) {
        if (wanted == null) {
            return true;
        }
        Integer min = spot.getPriceMinSen();
        Integer max = spot.getPriceMaxSen();
        return PriceRules.isValidRange(min, max) && PriceRules.bandFor(min, max) == wanted;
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
