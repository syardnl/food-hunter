package com.example.myapplication.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.Spot;
import com.example.myapplication.model.SpotFilter;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotMeta;
import com.google.firebase.firestore.GeoPoint;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class SpotFiltersTest {

    // The test data of step 8.3.
    private static final SpotItem A =
            spot("A", "Nasi  Lemak Ali", null, 300, 600, HalalStatus.HALAL, 900, 4, 1);
    private static final SpotItem B =
            spot("B", "Western Corner", "Ada NASI goreng", 800, 1200, HalalStatus.NON_HALAL, 400,
                    9, 2);
    private static final SpotItem C =
            spot("C", "Gerai Tepi", null, null, null, HalalStatus.UNKNOWN, 100, 0, 0);
    private static final SpotItem D =
            spot("D", "Steak House", "Mee", 2000, null, HalalStatus.HALAL, 2_500, 6, 2);
    private static final List<SpotItem> ALL = Arrays.asList(A, B, C, D);

    @Test
    public void textMatchesNameOrDescription() {
        assertEquals("AB", names(SpotFilter.DEFAULT.withQuery("nasi")));
        assertEquals("AB", names(SpotFilter.DEFAULT.withQuery("  NaSi ")));
        assertEquals("A", names(SpotFilter.DEFAULT.withQuery("nasi   lemak")));
        assertEquals("", names(SpotFilter.DEFAULT.withQuery("pizza")));
    }

    @Test
    public void priceAndHalalFiltersNeverGuessUnknownValues() {
        SpotFilter any = SpotFilter.DEFAULT;
        assertEquals("ABCD", names(any));
        assertEquals("A", names(any.withMaxPrice(700).withHalal(HalalStatus.HALAL)));
        assertEquals("A", names(any.withMaxPrice(700)));
        assertEquals("AB", names(any.withMaxPrice(800)));
        assertEquals("AB", names(any.withMaxPrice(1000)));
        assertEquals("ABD", names(any.withMaxPrice(2500)));
        assertEquals("", names(any.withMaxPrice(200)));
        assertEquals("AD", names(any.withHalal(HalalStatus.HALAL)));
        assertEquals("B", names(any.withHalal(HalalStatus.NON_HALAL)));
    }

    @Test
    public void distanceAndTextCombineWithTheOtherFilters() {
        assertEquals("BC", names(SpotFilter.DEFAULT.withMaxDistance(500)));
        assertEquals("ABC", names(SpotFilter.DEFAULT.withMaxDistance(1000)));
        assertEquals("B", names(SpotFilter.DEFAULT.withMaxDistance(500).withQuery("nasi")));
        assertEquals("A", names(SpotFilter.DEFAULT.withHalal(HalalStatus.HALAL)
                .withQuery("nasi")));
    }

    @Test
    public void sortingPutsUnknownValuesLast() {
        assertEquals("CBAD", order(SpotFilter.DEFAULT));
        assertEquals("ABDC", order(SpotFilter.DEFAULT.withSort(SpotFilter.Sort.CHEAPEST)));
        assertEquals("BADC", order(SpotFilter.DEFAULT.withSort(SpotFilter.Sort.BEST_RATED)));
    }

    @Test
    public void equalSpotsAreOrderedByName() {
        SpotItem second = spot("2", "banana", null, 500, null, HalalStatus.UNKNOWN, 10, 0, 0);
        SpotItem first = spot("1", "Apple", null, 500, null, HalalStatus.UNKNOWN, 10, 0, 0);
        for (SpotFilter.Sort sort : SpotFilter.Sort.values()) {
            assertEquals("Apple", SpotFilters.apply(Arrays.asList(second, first),
                    SpotFilter.DEFAULT.withSort(sort)).get(0).getName());
        }
    }

    /** The matching spots as sorted letters, because these tests are not about the order. */
    private static String names(SpotFilter filter) {
        char[] letters = order(filter).toCharArray();
        Arrays.sort(letters);
        return new String(letters);
    }

    private static String order(SpotFilter filter) {
        StringBuilder letters = new StringBuilder();
        for (SpotItem item : SpotFilters.apply(ALL, filter)) {
            letters.append(item.getSpotKey().substring("community_".length()));
        }
        return letters.toString();
    }

    @Test
    public void onlyPriceHalalAndDistanceCountAsActiveFilters() {
        assertEquals(0, SpotFilter.DEFAULT.activeCount());
        assertEquals(0, SpotFilter.DEFAULT.withQuery("nasi")
                .withSort(SpotFilter.Sort.CHEAPEST).activeCount());
        assertEquals(1, SpotFilter.DEFAULT.withMaxDistance(500).activeCount());
        assertEquals(3, SpotFilter.DEFAULT.withMaxPrice(1500)
                .withHalal(HalalStatus.NON_HALAL).withMaxDistance(1000).activeCount());
    }

    @Test
    public void savedFilterComesBackUnchanged() {
        SpotFilter filter = SpotFilter.DEFAULT.withQuery("nasi")
                .withMaxPrice(700).withHalal(HalalStatus.HALAL)
                .withMaxDistance(500).withSort(SpotFilter.Sort.CHEAPEST);
        assertArrayEquals(filter.toSaved(), SpotFilter.fromSaved(filter.toSaved()).toSaved());
        assertArrayEquals(SpotFilter.DEFAULT.toSaved(),
                SpotFilter.fromSaved(SpotFilter.DEFAULT.toSaved()).toSaved());
        assertEquals(SpotFilter.DEFAULT, SpotFilter.fromSaved(null));
    }

    @Test
    public void priceBandSavedByAnOlderVersionStillLoads() {
        String[] old = {"", "UP_TO_RM7", "", "3000", "NEAREST"};
        assertEquals(Integer.valueOf(700), SpotFilter.fromSaved(old).maxPriceSen);
        old[1] = "ABOVE_RM15";
        assertEquals(null, SpotFilter.fromSaved(old).maxPriceSen);
    }

    private static SpotItem spot(String id, String name, String description, Integer minSen,
            Integer maxSen, HalalStatus halal, double distance, int ratingSum, int ratingCount) {
        Spot spot = new Spot();
        spot.setName(name);
        spot.setDescription(description);
        spot.setLocation(new GeoPoint(3, 101));
        spot.setPriceMinSen(minSen);
        spot.setPriceMaxSen(maxSen);
        spot.setHalalStatus(halal);
        SpotMeta meta = new SpotMeta();
        meta.setRatingSum(ratingSum);
        meta.setRatingCount(ratingCount);
        return SpotItem.fromCommunity("community_" + id, spot, meta, distance);
    }
}
