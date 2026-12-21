package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.PriceBand;

/** Price rules. All prices are whole sen; null means unknown. */
public final class PriceRules {

    public static final int BUDGET_LIMIT_SEN = 700;
    public static final int MID_LIMIT_SEN = 1500;

    private PriceRules() {
    }

    /** False if a known price is negative or the minimum is above the maximum. */
    public static boolean isValidRange(@Nullable Integer minSen, @Nullable Integer maxSen) {
        if ((minSen != null && minSen < 0) || (maxSen != null && maxSen < 0)) {
            return false;
        }
        return minSen == null || maxSen == null || minSen <= maxSen;
    }

    /**
     * Picks the band from the minimum price. Without a known minimum the band is UNKNOWN, even if
     * a maximum is known.
     *
     * @throws IllegalArgumentException if the range is not valid
     */
    @NonNull
    public static PriceBand bandFor(@Nullable Integer minSen, @Nullable Integer maxSen) {
        if (!isValidRange(minSen, maxSen)) {
            throw new IllegalArgumentException("Invalid price range: " + minSen + " to " + maxSen);
        }
        if (minSen == null) {
            return PriceBand.UNKNOWN;
        }
        if (minSen <= BUDGET_LIMIT_SEN) {
            return PriceBand.UP_TO_RM7;
        }
        return minSen <= MID_LIMIT_SEN ? PriceBand.RM7_01_TO_RM15 : PriceBand.ABOVE_RM15;
    }
}
