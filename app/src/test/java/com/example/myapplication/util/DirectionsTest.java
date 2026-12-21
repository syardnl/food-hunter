package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Locale;

public class DirectionsTest {

    @Test
    public void linksUseADecimalPointInEveryLanguage() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.GERMANY);
            assertEquals("https://www.google.com/maps/dir/?api=1&destination=3.069800,101.503700",
                    Directions.webUrl(3.0698, 101.5037));
            assertEquals("geo:0,0?q=-3.069800,101.503700(Warung%20A)",
                    Directions.geoUri(-3.0698, 101.5037, "Warung%20A"));
        } finally {
            Locale.setDefault(original);
        }
    }
}
