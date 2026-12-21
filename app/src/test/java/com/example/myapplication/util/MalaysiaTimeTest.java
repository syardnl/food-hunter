package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Date;

public class MalaysiaTimeTest {

    @Test
    public void usesMalaysianTimeZone() {
        // 2026-12-31T16:05:00Z
        assertEquals("1 Jan 2027, 12:05 AM", MalaysiaTime.format(new Date(1_798_733_100_000L)));
    }
}
