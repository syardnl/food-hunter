package com.example.myapplication.ui;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class StackedRowTest {

    @Test
    public void onlyLargeTextOrANarrowScreenStacksARow() {
        assertFalse(StackedRow.needed(375, 1f));
        assertFalse(StackedRow.needed(375, 1.15f));
        assertTrue(StackedRow.needed(375, 1.3f));
        assertTrue(StackedRow.needed(375, 2f));
        assertFalse(StackedRow.needed(320, 1f));
        assertTrue(StackedRow.needed(320, 1.15f));
        assertFalse(StackedRow.needed(800, 2f)); // A tablet has room for both.
    }
}
