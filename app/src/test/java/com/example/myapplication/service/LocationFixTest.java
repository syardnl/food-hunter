package com.example.myapplication.service;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LocationFixTest {

    private static final long SECOND = 1_000_000_000L;

    @Test
    public void fixIsFreshForSixtySeconds() {
        long fix = 500 * SECOND;
        assertTrue(LocationFix.isFresh(fix, fix));
        assertTrue(LocationFix.isFresh(fix, fix + 60 * SECOND));
        assertFalse(LocationFix.isFresh(fix, fix + 61 * SECOND));
    }
}
