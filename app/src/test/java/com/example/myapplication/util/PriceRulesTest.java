package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

import com.example.myapplication.model.PriceBand;

import org.junit.Test;

public class PriceRulesTest {

    @Test
    public void rangesFromThePlan() {
        assertEquals(PriceBand.UP_TO_RM7, PriceRules.bandFor(300, 700));
        assertEquals(PriceBand.RM7_01_TO_RM15, PriceRules.bandFor(701, 900));
        assertEquals(PriceBand.ABOVE_RM15, PriceRules.bandFor(1600, null));
        assertEquals(PriceBand.UNKNOWN, PriceRules.bandFor(null, null));
    }

    @Test
    public void bandBoundaries() {
        assertEquals(PriceBand.UP_TO_RM7, PriceRules.bandFor(0, null));
        assertEquals(PriceBand.UP_TO_RM7, PriceRules.bandFor(700, 2000));
        assertEquals(PriceBand.RM7_01_TO_RM15, PriceRules.bandFor(1500, 1500));
        assertEquals(PriceBand.ABOVE_RM15, PriceRules.bandFor(1501, 1501));
    }

    @Test
    public void maximumAloneStaysUnknown() {
        assertEquals(PriceBand.UNKNOWN, PriceRules.bandFor(null, 700));
    }

    @Test
    public void negativeOrInvertedRangesAreRejected() {
        assertInvalid(-1, 700);
        assertInvalid(-5, null);
        assertInvalid(null, -1);
        assertInvalid(900, 300);
    }

    private static void assertInvalid(Integer min, Integer max) {
        assertFalse(PriceRules.isValidRange(min, max));
        assertThrows(IllegalArgumentException.class, () -> PriceRules.bandFor(min, max));
    }
}
