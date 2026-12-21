package com.example.myapplication.ui;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.data.NearbyResult;
import com.example.myapplication.data.PlacesException.Reason;
import com.example.myapplication.model.HalalStatus;
import com.example.myapplication.model.Place;
import com.example.myapplication.model.Spot;
import com.example.myapplication.model.SpotItem;
import com.google.firebase.firestore.GeoPoint;

import org.junit.Test;

import java.util.Collections;
import java.util.List;

public class NearbyMessageTest {

    private static final List<SpotItem> NOTHING = Collections.emptyList();
    private static final List<SpotItem> PLACE = Collections.singletonList(
            SpotItem.fromGeoapify("geoapify_a",
                    new Place("a", "A", 3, 101, null, null, HalalStatus.UNKNOWN), null, 10));

    @Test
    public void emptyAndFailedAreDifferent() {
        assertMessage(NearbyMessage.EMPTY, NOTHING, null, false);
        assertMessage(NearbyMessage.ERROR, NOTHING, Reason.NETWORK, false);
        assertMessage(NearbyMessage.ERROR, NOTHING, null, true);
    }

    @Test
    public void oldOrIncompleteResultsAreNeverShownAsFresh() {
        Spot spot = new Spot();
        spot.setLocation(new GeoPoint(3, 101));
        List<SpotItem> community =
                Collections.singletonList(SpotItem.fromCommunity("community_a", spot, null, 10));
        assertMessage(NearbyMessage.NONE, PLACE, null, false);
        assertMessage(NearbyMessage.OLD_PLACES, PLACE, Reason.NETWORK, false);
        assertMessage(NearbyMessage.OLD_PLACES, PLACE, Reason.NETWORK, true);
        assertMessage(NearbyMessage.PLACES_MISSING, community, Reason.DAILY_LIMIT, false);
        assertMessage(NearbyMessage.COMMUNITY_PROBLEM, PLACE, null, true);
    }

    private static void assertMessage(NearbyMessage expected, List<SpotItem> items,
            Reason placesProblem, boolean communityProblem) {
        assertEquals(expected, NearbyMessage.of(
                new NearbyResult(items, placesProblem, 1, communityProblem)));
    }
}
