package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GoogleBudgetTest {

    @Test
    public void blocksNeverPassTheLimit() {
        assertEquals(10, GoogleBudget.blockSize(0, 900));
        assertEquals(5, GoogleBudget.blockSize(895, 900));
        assertEquals(0, GoogleBudget.blockSize(900, 900));
        assertEquals(0, GoogleBudget.blockSize(950, 900));
    }

    @Test
    public void limitsStayBelowGooglesFreeAmounts() {
        assertTrue(GoogleBudget.Kind.NEARBY.limit < 5_000);
        assertTrue(GoogleBudget.Kind.TEXT.limit < 5_000);
        assertTrue(GoogleBudget.Kind.DETAILS.limit < 5_000);
        assertTrue(GoogleBudget.Kind.PHOTO.limit < 1_000);
    }

    @Test
    public void monthFollowsGooglesPacificTime() {
        // 1 January 2027 05:00 in Malaysia is still 31 December 2026 in California.
        assertEquals("2026-12", GoogleBudget.monthKey(1_798_750_800_000L));
        // 1 January 2027 12:00 in California.
        assertEquals("2027-01", GoogleBudget.monthKey(1_798_833_600_000L));
    }
}
