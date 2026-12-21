package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class SpotFormatTest {

    @Test
    public void pricesAndDistancesAreReadable() {
        assertEquals("3", SpotFormat.ringgit(300));
        assertEquals("3.50", SpotFormat.ringgit(350));
        assertEquals("3.50", SpotFormat.input(350));
        assertEquals("", SpotFormat.input(null));
        assertEquals("0.05", SpotFormat.ringgit(5));
        assertEquals(450, SpotFormat.roundedMetres(447));
        assertEquals("1.2", SpotFormat.kilometres(1_234));
    }
}
