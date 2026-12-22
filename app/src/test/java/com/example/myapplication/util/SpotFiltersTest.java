package com.example.myapplication.util;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import com.example.myapplication.model.FoodKind;
import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.Place;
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
    public void goodRatingOnlyKeepsRatedSpotsOfFourStarsAndUp() {
        assertEquals("ABCD", names(SpotFilter.DEFAULT));
        // A is exactly 4.0, B 4.5, C has no rating and D is 3.0.
        assertEquals("AB", names(SpotFilter.DEFAULT.withGoodRatingOnly(true)));
    }

    @Test
    public void foodTypeComesFromGoogleAndUsersSpotsCountAsRestaurants() {
        Place cafe = new Place("g1", "Kopi Corner", 3, 101, null, null, HalalStatus.UNKNOWN,
                null, null, null, FoodKind.CAFE);
        SpotItem e = SpotItem.fromGeoapify("community_E", cafe, null, 50);
        List<SpotItem> all = Arrays.asList(A, B, C, D, e);
        assertEquals(1, SpotFilters.apply(all, SpotFilter.DEFAULT.withKind(FoodKind.CAFE)).size());
        assertEquals(4, SpotFilters.apply(all,
                SpotFilter.DEFAULT.withKind(FoodKind.RESTAURANT)).size());
        assertEquals(0, SpotFilters.apply(all,
                SpotFilter.DEFAULT.withKind(FoodKind.BAKERY)).size());
    }

    @Test
    public void anywhereHasNoDistanceLimit() {
        SpotItem far = spot("F", "Far Away", null, null, null, HalalStatus.UNKNOWN, 900_000, 0,
                0);
        List<SpotItem> all = Arrays.asList(A, far);
        assertEquals(1, SpotFilters.apply(all, SpotFilter.DEFAULT.withMaxDistance(50_000)).size());
        assertEquals(2, SpotFilters.apply(all,
                SpotFilter.DEFAULT.withMaxDistance(SpotFilter.ANYWHERE)).size());
    }

    @Test
    public void distanceAndTextCombineWithTheOtherFilters() {
        assertEquals("BC", names(SpotFilter.DEFAULT.withMaxDistance(500)));
        assertEquals("ABC", names(SpotFilter.DEFAULT.withMaxDistance(1000)));
        assertEquals("B", names(SpotFilter.DEFAULT.withMaxDistance(500).withQuery("nasi")));
        assertEquals("B", names(SpotFilter.DEFAULT.withGoodRatingOnly(true).withMaxDistance(500)
                .withQuery("nasi")));
    }

    @Test
    public void resultsAreAlwaysClosestFirst() {
        assertEquals("CBAD", order(SpotFilter.DEFAULT.withMaxDistance(SpotFilter.ANYWHERE)));
    }

    @Test
    public void equalSpotsAreOrderedByName() {
        SpotItem second = spot("2", "banana", null, 500, null, HalalStatus.UNKNOWN, 10, 0, 0);
        SpotItem first = spot("1", "Apple", null, 500, null, HalalStatus.UNKNOWN, 10, 0, 0);
        assertEquals("Apple", SpotFilters.apply(Arrays.asList(second, first),
                SpotFilter.DEFAULT).get(0).getName());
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
    public void onlyFoodTypeRatingAndDistanceCountAsActiveFilters() {
        assertEquals(0, SpotFilter.DEFAULT.activeCount());
        assertEquals(0, SpotFilter.DEFAULT.withQuery("nasi")
                .activeCount());
        assertEquals(1, SpotFilter.DEFAULT.withMaxDistance(500).activeCount());
        assertEquals(3, SpotFilter.DEFAULT.withKind(FoodKind.CAFE).withGoodRatingOnly(true)
                .withMaxDistance(SpotFilter.ANYWHERE).activeCount());
    }

    @Test
    public void savedFilterComesBackUnchanged() {
        SpotFilter filter = SpotFilter.DEFAULT.withQuery("nasi")
                .withKind(FoodKind.FOOD_COURT).withGoodRatingOnly(true)
                .withMaxDistance(SpotFilter.ANYWHERE);
        assertArrayEquals(filter.toSaved(), SpotFilter.fromSaved(filter.toSaved()).toSaved());
        assertArrayEquals(SpotFilter.DEFAULT.toSaved(),
                SpotFilter.fromSaved(SpotFilter.DEFAULT.toSaved()).toSaved());
        assertEquals(SpotFilter.DEFAULT, SpotFilter.fromSaved(null));
    }

    @Test
    public void priceAndHalalSavedByAnOlderVersionAreDropped() {
        String[] old = {"nasi", "700", "HALAL", "5000", "CHEAPEST"};
        SpotFilter loaded = SpotFilter.fromSaved(old);
        assertEquals("nasi", loaded.query);
        assertEquals(null, loaded.kind);
        assertEquals(false, loaded.goodRatingOnly);
        assertEquals(5000, loaded.maxDistanceMetres);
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
