package com.example.myapplication.ui;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.R;
import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.Spot;
import com.example.myapplication.model.SpotItem;
import com.google.firebase.firestore.GeoPoint;

import org.junit.Test;

public class SpotTextTest {

    @Test
    public void everythingMissingIsNamedInOneLine() {
        double unknown = Double.NaN;
        assertEquals(0, missing(300, HalalStatus.HALAL, 100));
        assertEquals(0, missing(300, HalalStatus.NON_HALAL, 100));
        assertEquals(R.string.missing_price, missing(null, HalalStatus.HALAL, 100));
        assertEquals(R.string.missing_halal, missing(300, HalalStatus.UNKNOWN, 100));
        assertEquals(R.string.missing_distance, missing(300, HalalStatus.HALAL, unknown));
        assertEquals(R.string.missing_price_halal, missing(null, HalalStatus.UNKNOWN, 100));
        assertEquals(R.string.missing_price_distance,
                missing(null, HalalStatus.HALAL, unknown));
        assertEquals(R.string.missing_distance_halal,
                missing(300, HalalStatus.UNKNOWN, unknown));
        assertEquals(R.string.missing_all, missing(null, HalalStatus.UNKNOWN, unknown));
    }

    private static int missing(Integer maxSen, HalalStatus halal, double distance) {
        Spot spot = new Spot();
        spot.setName("Warung");
        spot.setLocation(new GeoPoint(3, 101));
        spot.setPriceMaxSen(maxSen);
        spot.setHalalStatus(halal);
        return SpotText.missing(SpotItem.fromCommunity("community_1", spot, null, distance));
    }
}
