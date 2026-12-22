package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.model.Route;

import org.json.JSONException;
import org.junit.Test;

public class RouteParserTest {

    // Shortened from a real Geoapify answer.
    private static final String ANSWER = "{\"type\":\"FeatureCollection\",\"features\":[{"
            + "\"type\":\"Feature\",\"properties\":{\"mode\":\"walk\",\"distance\":1556,"
            + "\"time\":1709.4,\"legs\":[{\"distance\":1556,\"time\":1709.4,\"steps\":["
            + "{\"from_index\":0,\"to_index\":1,\"instruction\":{\"text\":\"Walk north.\"}},"
            + "{\"from_index\":1,\"to_index\":2,"
            + "\"instruction\":{\"text\":\"Bear right onto Jalan Cemerlang.\"}},"
            + "{\"from_index\":2,\"to_index\":2,"
            + "\"instruction\":{\"text\":\"You have arrived.\"}}]}]},"
            + "\"geometry\":{\"type\":\"MultiLineString\",\"coordinates\":"
            + "[[[101.500053,3.07001],[101.500003,3.070265],[101.505,3.075]]]}}]}";

    @Test
    public void readsPathDistanceTimeAndSteps() throws JSONException {
        Route route = RouteParser.parse(ANSWER);
        assertEquals(3, route.size());
        assertEquals(3.07001, route.latitudes[0], 1e-9);
        assertEquals(101.500053, route.longitudes[0], 1e-9);
        assertEquals(1556, route.distanceMetres, 0.1);
        assertEquals(1709.4, route.durationSeconds, 0.1);
        assertEquals(3, route.steps.size());
        assertEquals("Bear right onto Jalan Cemerlang.", route.steps.get(1).instruction);
        assertEquals(2, route.steps.get(2).fromIndex);
    }

    @Test(expected = JSONException.class)
    public void noRouteIsABadAnswer() throws JSONException {
        RouteParser.parse("{\"features\":[]}");
    }

    @Test
    public void routingAddressPutsLatitudeFirst() {
        assertEquals("routing?waypoints=3.070000,101.500000|3.075000,101.505000"
                        + "&mode=walk&lang=en",
                GeoapifyClient.routePath(3.07, 101.5, 3.075, 101.505, "walk"));
    }
}
