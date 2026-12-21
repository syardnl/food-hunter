package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import com.example.myapplication.model.Spot;
import com.example.myapplication.model.SpotItem;
import com.google.firebase.firestore.GeoPoint;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class RandomSpotTest {

    private final Random random = new Random(1);

    private static SpotItem spot(int number) {
        Spot spot = new Spot();
        spot.setName("Spot " + number);
        spot.setLocation(new GeoPoint(3, 101));
        return SpotItem.fromCommunity("community_" + number, spot, null, 0);
    }

    @Test
    public void emptyListGivesNothing() {
        assertNull(RandomSpot.pick(Collections.emptyList(), null, random));
    }

    @Test
    public void onlySpotIsPickedAgain() {
        SpotItem only = spot(1);
        assertEquals(only, RandomSpot.pick(Collections.singletonList(only), only.getSpotKey(),
                random));
    }

    @Test
    public void everySpotCanBePickedButNeverTwiceInARow() {
        List<SpotItem> spots = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            spots.add(spot(i));
        }
        Set<String> picked = new HashSet<>();
        String last = null;
        for (int i = 0; i < 200; i++) {
            String next = RandomSpot.pick(spots, last, random).getSpotKey();
            assertNotEquals(last, next);
            picked.add(next);
            last = next;
        }
        assertEquals(4, picked.size());
    }
}
