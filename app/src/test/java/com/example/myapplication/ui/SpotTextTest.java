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
    public void onlyAnUnknownDistanceIsMentioned() {
        double unknown = Double.NaN;
        // Most places have no price, so an unknown price is not called out on every card.
        assertEquals(0, missing(300, 100));
        assertEquals(0, missing(null, 100));
        assertEquals(R.string.missing_distance, missing(300, unknown));
        assertEquals(R.string.missing_distance, missing(null, unknown));
    }

    private static int missing(Integer maxSen, double distance) {
        Spot spot = new Spot();
        spot.setName("Warung");
        spot.setLocation(new GeoPoint(3, 101));
        spot.setPriceMaxSen(maxSen);
        spot.setHalalStatus(HalalStatus.UNKNOWN);
        return SpotText.missing(SpotItem.fromCommunity("community_1", spot, null, distance));
    }
}
