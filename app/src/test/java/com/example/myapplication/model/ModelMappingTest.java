package com.example.myapplication.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.util.CustomClassMapper;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Runs the models through Firestore's own object mapper without a server. This checks the stored
 * field names against blueprint section 7.3. The real round trip is FirestoreModelRoundTripTest.
 */
public class ModelMappingTest {

    private static final Place PLACE =
            new Place("b", "Kedai", 3.07, 101.5, null, null, HalalStatus.UNKNOWN);

    @Test
    public void spotUsesSchemaFields() {
        assertMapping(ModelSamples.spot(), "ownerId", "name", "description", "location", "geohash",
                "priceMinSen", "priceMaxSen", "halalStatus", "halalSource", "hasPhoto",
                "createdAt", "updatedAt", "linkedGeoapifyPlaceId", "status", "demoOnly");
    }

    @Test
    public void spotMetaUsesSchemaFields() {
        assertMapping(ModelSamples.spotMeta(), "source", "communityId", "geoapifyPlaceId",
                "appPriceMinSen", "appPriceMaxSen", "halalStatus", "halalSource",
                "metadataContributorId", "ratingSum", "ratingCount", "updatedAt");
    }

    @Test
    public void reviewUsesSchemaFields() {
        assertMapping(ModelSamples.review(), "authorId", "rating", "comment", "hasPhoto",
                "checkinBadge", "createdAt", "updatedAt", "status");
    }

    @Test
    public void hunterProfileUsesSchemaFields() {
        Map<?, ?> stored = assertMapping(ModelSamples.hunterProfile(), "displayName", "avatarKey",
                "createdAt", "updatedAt", "totalPoints", "weekKey", "weeklyPoints", "monthKey",
                "monthlyPoints", "lastActiveLocalDate", "currentStreak", "lastEventId", "pet",
                "preferences");
        assertEquals(setOf("fullnessAtUpdate", "energyAtUpdate", "happinessAtUpdate",
                "statsUpdatedAt", "lastFedAt", "lastSnackDate", "lastPetAt"),
                ((Map<?, ?>) stored.get("pet")).keySet());
        assertEquals(setOf("petReminder", "nearbyFavouriteAlert", "reviewAlert"),
                ((Map<?, ?>) stored.get("preferences")).keySet());
    }

    @Test
    public void checkInUsesSchemaFields() {
        assertMapping(ModelSamples.checkIn(), "spotKey", "spotName", "eventAt", "method",
                "distanceMetres", "pointsAwarded");
    }

    @Test
    public void pointEventUsesSchemaFields() {
        assertMapping(ModelSamples.pointEvent(), "uid", "action", "spotKey", "points", "eventAt",
                "weekKey", "monthKey");
    }

    @Test
    public void unknownPriceAndHalalStayUnknown() {
        Spot spot = new Spot();
        spot.setName("Gerai");
        spot.setLocation(new GeoPoint(3.07, 101.5));

        SpotItem community = SpotItem.fromCommunity("community_a", spot, null, 10);
        SpotItem geoapify = SpotItem.fromGeoapify("geoapify_b", PLACE, null, 10);

        for (SpotItem item : Arrays.asList(community, geoapify)) {
            assertNull(item.getPriceMinSen());
            assertNull(item.getPriceMaxSen());
            assertEquals(HalalStatus.UNKNOWN, item.getHalalStatus());
        }
    }

    @Test
    public void metadataFillsUnknownsButNeverReplacesOwnerValues() {
        SpotItem geoapify = SpotItem.fromGeoapify("geoapify_b", PLACE, ModelSamples.spotMeta(), 10);
        assertEquals(Integer.valueOf(400), geoapify.getPriceMinSen());
        assertEquals(HalalStatus.NON_HALAL, geoapify.getHalalStatus());
        assertEquals(9, geoapify.getRatingSum());

        SpotItem community = SpotItem.fromCommunity("community_a", ModelSamples.spot(),
                ModelSamples.spotMeta(), 10);
        assertEquals(Integer.valueOf(300), community.getPriceMinSen());
        assertEquals(HalalStatus.HALAL, community.getHalalStatus());
        assertEquals(2, community.getRatingCount());
    }

    private static Map<?, ?> assertMapping(Object model, String... fields) {
        Map<?, ?> stored = (Map<?, ?>) CustomClassMapper.convertToPlainJavaTypes(model);
        assertNotNull(stored);
        assertEquals(setOf(fields), stored.keySet());
        Object readBack = CustomClassMapper.convertToCustomClass(stored, model.getClass(), null);
        assertEquals(stored, CustomClassMapper.convertToPlainJavaTypes(readBack));
        return stored;
    }

    private static Set<String> setOf(String... values) {
        return new HashSet<>(Arrays.asList(values));
    }
}
