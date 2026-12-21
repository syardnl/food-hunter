package com.example.myapplication.ui;

import android.content.Context;

import androidx.annotation.NonNull;

import com.example.myapplication.R;
import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.util.SpotFormat;

/** Describes a spot in words. What is not known is always called unknown. */
public final class SpotText {

    private SpotText() {
    }

    @NonNull
    public static String price(@NonNull Context context, @NonNull SpotItem spot) {
        Integer min = spot.getPriceMinSen();
        Integer max = spot.getPriceMaxSen();
        if (min == null && max == null) {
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
    public static String distance(@NonNull Context context, @NonNull SpotItem spot) {
        int metres = SpotFormat.roundedMetres(spot.getDistanceMetres());
        return metres < 1000
                ? context.getString(R.string.distance_metres, metres)
                : context.getString(R.string.distance_kilometres,
                        SpotFormat.kilometres(spot.getDistanceMetres()));
    }

    /** Always names who said so: the app does not certify anything. */
    @NonNull
    public static String halal(@NonNull Context context, @NonNull SpotItem spot) {
        if (spot.getHalalStatus() == HalalStatus.UNKNOWN) {
            return context.getString(R.string.halal_unknown);
        }
        String status = context.getString(spot.getHalalStatus() == HalalStatus.HALAL
                ? R.string.halal_yes : R.string.halal_no);
        return context.getString(
                SpotItem.HALAL_SOURCE_OPENSTREETMAP.equals(spot.getHalalSource())
                        ? R.string.halal_openstreetmap : R.string.halal_reported, status);
    }

    @NonNull
    public static String source(@NonNull Context context, @NonNull SpotItem spot) {
        return context.getString(spot.getSource() == SpotSource.COMMUNITY
                ? R.string.source_community : R.string.source_geoapify);
    }
}
