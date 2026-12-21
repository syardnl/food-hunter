package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RatingTotalsTest {

    @Test
    public void totalsFollowCreateEditAndDelete() {
        RatingTotals totals = new RatingTotals(0, 0).change(null, 5).change(null, 4)
                .change(null, 3);
        assertTotals(12, 3, totals);
        assertTotals(8, 3, totals.change(5, 1));
        assertTotals(12, 3, totals.change(4, 4));
        assertTotals(7, 2, totals.change(5, null));
        assertTotals(0, 0, new RatingTotals(2, 1).change(2, null));
    }

    private static void assertTotals(int sum, int count, RatingTotals totals) {
        assertEquals(sum, totals.sum);
        assertEquals(count, totals.count);
    }
}
