package com.example.myapplication.data;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ConfirmedTest {

    @Test
    public void onlyAnEmptyCopyOnThePhoneIsUncertain() {
        assertFalse(Confirmed.isCertain(true, true));
        assertTrue(Confirmed.isCertain(true, false));
        assertTrue(Confirmed.isCertain(false, true));
        assertTrue(Confirmed.isCertain(false, false));
    }
}
