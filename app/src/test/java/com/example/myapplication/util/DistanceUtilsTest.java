package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Reference distances were calculated separately with the spherical law of cosines at 50 digits,
 * using the same mean Earth radius of 6,371,000 m.
 */
public class DistanceUtilsTest {

    private static final double LAT = 3.0700;
    private static final double LNG = 101.5000;

    @Test
    public void identicalPointsAreZeroMetresApart() {
        assertEquals(0, DistanceUtils.distanceMetres(LAT, LNG, LAT, LNG), 0);
    }

    @Test
    public void shortDistanceMatchesReference() {
        assertEquals(99.614, DistanceUtils.distanceMetres(LAT, LNG, 3.0706, 101.5006662), 1);
    }

    @Test
    public void longDistanceMatchesReference() {
        // Kuala Lumpur to Penang
        assertEquals(294_404.47,
                DistanceUtils.distanceMetres(3.1390, 101.6869, 5.4141, 100.3288), 1);
    }

    @Test
    public void nearbyRadiusBoundary() {
        // Due north, 2,999 m is 0.0269707 degrees and 3,001 m is 0.0269886 degrees.
        assertTrue(DistanceUtils.isWithinRadius(LAT, LNG, LAT + 0.02697065496, LNG,
                DistanceUtils.NEARBY_RADIUS_METRES));
        assertFalse(DistanceUtils.isWithinRadius(LAT, LNG, LAT + 0.02698864139, LNG,
                DistanceUtils.NEARBY_RADIUS_METRES));
    }

    @Test
    public void worksAcrossTheDateLine() {
        assertEquals(222.39, DistanceUtils.distanceMetres(0, 179.999, 0, -179.999), 1);
    }
}
