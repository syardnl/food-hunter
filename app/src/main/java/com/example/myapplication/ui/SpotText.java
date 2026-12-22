package com.example.myapplication.ui;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.example.myapplication.R;
import com.example.myapplication.model.FoodKind;
import com.example.myapplication.model.SpotFilter;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.util.SpotFormat;

import java.util.Locale;

/** Describes a spot in words. What is not known is always called unknown. */
public final class SpotText {

    private SpotText() {
    }

    @NonNull
    public static String price(@NonNull Context context, @NonNull SpotItem spot) {
        Integer min = spot.getPriceMinSen();
        Integer max = spot.getPriceMaxSen();
        if (!hasPrice(spot)) {
            return context.getString(R.string.price_unknown);
        }
        if (min == null) {
            return context.getString(R.string.price_up_to, SpotFormat.ringgit(max));
        }
        if (max == null) {
            return context.getString(R.string.price_from, SpotFormat.ringgit(min));
        }
        return min.equals(max)
                ? context.getString(R.string.price_exact, SpotFormat.ringgit(min))
                : context.getString(R.string.price_range, SpotFormat.ringgit(min),
                        SpotFormat.ringgit(max));
    }

    @NonNull
    public static String radius(@NonNull Context context, int metres) {
        return metres < 1000 ? context.getString(R.string.distance_metres, metres)
                : context.getString(R.string.distance_kilometres,
                        metres % 1000 == 0 ? String.valueOf(metres / 1000)
                                : SpotFormat.kilometres(metres));
    }

    /** "Within 5 km", or "Anywhere" for no limit. */
    @NonNull
    public static String distanceChoice(@NonNull Context context, int metres) {
        return metres == SpotFilter.ANYWHERE ? context.getString(R.string.distance_anywhere)
                : context.getString(R.string.filter_within, radius(context, metres));
    }

    /** Such as "Café", for a spot. */
    @NonNull
    public static String kind(@NonNull Context context, @NonNull SpotItem spot) {
        return kind(context, spot.getKind());
    }

    @NonNull
    public static String kind(@NonNull Context context, @NonNull FoodKind kind) {
        switch (kind) {
            case CAFE:
                return context.getString(R.string.kind_cafe);
            case FAST_FOOD:
                return context.getString(R.string.kind_fast_food);
            case FOOD_COURT:
                return context.getString(R.string.kind_food_court);
            case BAKERY:
                return context.getString(R.string.kind_bakery);
            default:
                return context.getString(R.string.kind_restaurant);
        }
    }

    @NonNull
    public static String distance(@NonNull Context context, @NonNull SpotItem spot) {
        if (!hasDistance(spot)) {
            return context.getString(R.string.distance_unknown);
        }
        int metres = SpotFormat.roundedMetres(spot.getDistanceMetres());
        return metres < 1000
                ? context.getString(R.string.distance_metres, metres)
                : context.getString(R.string.distance_kilometres,
                        SpotFormat.kilometres(spot.getDistanceMetres()));
    }

    /** A sentence when the distance is not known, or 0. An unknown price is not mentioned. */
    @StringRes
    public static int missing(@NonNull SpotItem spot) {
        return hasDistance(spot) ? 0 : R.string.missing_distance;
    }

    public static boolean hasPrice(@NonNull SpotItem spot) {
        return spot.getPriceMinSen() != null || spot.getPriceMaxSen() != null;
    }

    public static boolean hasDistance(@NonNull SpotItem spot) {
        return !Double.isNaN(spot.getDistanceMetres());
    }

    /** @param spoken true for a wording that TalkBack reads well */
    @NonNull
    public static String rating(@NonNull Context context, @NonNull SpotItem spot,
            boolean spoken) {
        if (spot.getRatingCount() == SpotItem.UNKNOWN_COUNT) {
            return context.getString(R.string.rating_not_loaded);
        }
        if (spot.getRatingCount() <= 0) {
            return context.getString(R.string.rating_none);
        }
        return context.getString(spoken ? R.string.rating_spoken : R.string.rating_value,
                String.format(Locale.ROOT, "%.1f", spot.getAverageRating()),
                spot.getRatingCount());
    }

    @NonNull
    public static String source(@NonNull Context context, @NonNull SpotItem spot) {
        return context.getString(spot.getSource() == SpotSource.COMMUNITY
                ? R.string.source_community : R.string.source_geoapify);
    }
}
