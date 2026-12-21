package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.Place;
import com.example.myapplication.model.Spot;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotMeta;
import com.example.myapplication.model.SpotSource;
import com.google.firebase.firestore.GeoPoint;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SpotMergerTest {

    private static final double LAT = 3.07;
    private static final double LNG = 101.5;

    private final Place placeX = place("X", LAT + 0.001);
    private final Place placeY = place("Y", LAT + 0.002);

    @Test
    public void linkedSpotAndPlaceBecomeOneItem() {
        List<SpotItem> items = merge(Arrays.asList(community("linked", "X"),
                community("alone", null)), Arrays.asList(placeX, placeY));
        assertEquals(3, items.size());

        SpotItem merged = find(items, "community_linked");
        assertEquals("Place X", merged.getName());
        assertEquals("Address X", merged.getAddress());
        assertEquals(111, merged.getDistanceMetres(), 1);
        assertEquals(Integer.valueOf(300), merged.getPriceMinSen());
        assertEquals(HalalStatus.HALAL, merged.getHalalStatus());
        assertEquals(SpotSource.COMMUNITY, merged.getSource());

        assertEquals("Spot alone", find(items, "community_alone").getName());
        assertEquals(SpotSource.GEOAPIFY, find(items, "geoapify_Y").getSource());
    }

    @Test
    public void linkedSpotStaysWhenThePlaceIsNotInTheResults() {
        List<SpotItem> items = merge(Collections.singletonList(community("linked", "X")),
                Collections.emptyList());
        assertEquals(1, items.size());
        assertEquals("Spot linked", items.get(0).getName());
    }

    @Test
    public void metadataIsAttachedByKeyAndUnknownStaysUnknown() {
        SpotMeta meta = new SpotMeta();
        meta.setRatingSum(9);
        meta.setRatingCount(2);
        Map<String, SpotMeta> metaByKey = new HashMap<>();
        metaByKey.put("geoapify_Y", meta);
        List<SpotItem> items = SpotMerger.merge(Collections.emptyList(),
                Arrays.asList(placeX, placeY), metaByKey, LAT, LNG);
        assertEquals(9, find(items, "geoapify_Y").getRatingSum());
        assertEquals(0, find(items, "geoapify_X").getRatingCount());
        assertNull(find(items, "geoapify_X").getPriceMinSen());
        assertEquals(HalalStatus.UNKNOWN, find(items, "geoapify_X").getHalalStatus());
    }

    @Test
    public void placesOfAnOldSearchElsewhereAreLeftOut() {
        assertTrue(merge(Collections.emptyList(),
                Collections.singletonList(place("Far", LAT + 0.03))).isEmpty());
    }

    @Test
    public void keysCoverEveryItemWhateverItsDistance() {
        assertEquals(Arrays.asList("community_linked", "geoapify_Y"),
                sorted(SpotMerger.keys(Collections.singletonList(community("linked", "X")),
                        Arrays.asList(placeX, placeY))));
    }

    private static List<String> sorted(List<String> keys) {
        Collections.sort(keys);
        return keys;
    }

    private static List<SpotItem> merge(List<CommunitySpot> community, List<Place> places) {
        return SpotMerger.merge(community, places, Collections.emptyMap(), LAT, LNG);
    }

    private static SpotItem find(List<SpotItem> items, String key) {
        for (SpotItem item : items) {
            if (item.getSpotKey().equals(key)) {
                return item;
            }
        }
        throw new AssertionError("Missing " + key);
    }

    private static Place place(String id, double latitude) {
        return new Place(id, "Place " + id, latitude, LNG, "Address " + id, null,
                HalalStatus.UNKNOWN);
    }

    private static CommunitySpot community(String id, String linkedPlaceId) {
        Spot spot = new Spot();
        spot.setName("Spot " + id);
        spot.setLocation(new GeoPoint(LAT, LNG));
        spot.setPriceMinSen(300);
        spot.setPriceMaxSen(700);
        spot.setHalalStatus(HalalStatus.HALAL);
        spot.setLinkedGeoapifyPlaceId(linkedPlaceId);
        return new CommunitySpot(id, spot, 0);
    }
}
