package com.example.myapplication.ui;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class TimeLeftTest {

    @Test
    public void minutesAreRoundedUp() {
        assertEquals(24 * 60, TimeLeft.minutes(24 * 3_600_000L));
        assertEquals(312, TimeLeft.minutes(311 * 60_000L + 1));
        assertEquals(1, TimeLeft.minutes(1));
        assertEquals(1, TimeLeft.minutes(-5));
    }
}
