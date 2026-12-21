package com.example.myapplication.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SpotNamesTest {

    @Test
    public void spacesCaseAndPunctuationDoNotMakeANewName() {
        assertTrue(SpotNames.areSimilar("Warung Test", "warung  test"));
        assertTrue(SpotNames.areSimilar("Ali's Cafe", "ALIS CAFE"));
        assertTrue(SpotNames.areSimilar("Warung Ali", "Warung Ali 2"));
        assertTrue(SpotNames.areSimilar("美食店", "美食店"));
    }

    @Test
    public void differentNamesAreDifferent() {
        assertFalse(SpotNames.areSimilar("Warung Ali", "Warung Abu"));
        assertFalse(SpotNames.areSimilar("Mee", "Mee Goreng Mamak"));
        assertFalse(SpotNames.areSimilar("🍜", "Warung Ali"));
        assertFalse(SpotNames.areSimilar("🍜", "🍕"));
    }
}
