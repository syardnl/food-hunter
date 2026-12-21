package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.model.Spot;
import com.example.myapplication.util.DistanceUtils;
import com.google.firebase.firestore.GeoPoint;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class SpotRepositoryNearbyTest {

    private static final double LAT = 3.0698;
    private static final double LNG = 101.5037;

    @Test
    public void onlySpotsWithinThreeKilometresAreKept() {
        List<CommunitySpot> spots = new ArrayList<>();
        for (double metres : new double[]{500, 2_900, 3_100}) {
            Spot spot = new Spot();
            spot.setLocation(new GeoPoint(LAT + metres / 111_194.9, LNG));
            SpotRepository.addIfNearby(spots, "s" + (int) metres, spot, LAT, LNG);
        }
        assertEquals(2, spots.size());
        assertEquals("s500", spots.get(0).id);
        assertEquals(500, spots.get(0).distanceMetres, 1);
        assertEquals("s2900", spots.get(1).id);
    }

    @Test
    public void onlyOtherSimilarSpotsWithinFiftyMetresAreDuplicates() {
        List<CommunitySpot> spots = new ArrayList<>();
        for (double metres : new double[]{20, 60}) {
            Spot spot = new Spot();
            spot.setName(metres < 50 ? "Warung Test" : "Kedai Jauh");
            spot.setLocation(new GeoPoint(LAT + metres / 111_194.9, LNG));
            SpotRepository.addIfNearby(spots, "s" + (int) metres, spot, LAT, LNG);
        }
        assertEquals("Warung Test", SpotRepository.similarName(spots, "new", "warung  test"));
        assertNull(SpotRepository.similarName(spots, "s20", "warung  test"));
        assertNull(SpotRepository.similarName(spots, "new", "Kedai Jauh"));
    }

    @Test
    public void latitudeBandIsNeverTooSmall() {
        double degrees = DistanceUtils.metresToLatitudeDegrees(3_000);
        assertTrue(DistanceUtils.distanceMetres(LAT, LNG, LAT + degrees, LNG) >= 3_000);
        assertEquals(3_000, DistanceUtils.distanceMetres(LAT, LNG, LAT + degrees, LNG), 10);
    }
}
