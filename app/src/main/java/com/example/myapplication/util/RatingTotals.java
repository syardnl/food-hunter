package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Rating sum and count of one spot. firestore.rules allows exactly these changes. */
public final class RatingTotals {

    public final int sum;
    public final int count;

    public RatingTotals(int sum, int count) {
        this.sum = sum;
        this.count = count;
    }

    /**
     * The totals after one user's review changed.
     *
     * @param before the old rating, or null if there was no review
     * @param after the new rating, or null if the review is deleted
     */
    @NonNull
    public RatingTotals change(@Nullable Integer before, @Nullable Integer after) {
        return new RatingTotals(
                sum - (before == null ? 0 : before) + (after == null ? 0 : after),
                count - (before == null ? 0 : 1) + (after == null ? 0 : 1));
    }
}
