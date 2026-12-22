package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.json.JSONObject;
import org.junit.Test;

public class GeoapifyClientTest {

    @Test
    public void googleNearbyRequestHasTheAgreedLimits() throws Exception {
        JSONObject body = new JSONObject(GooglePlacesClient.nearbyBody(3.0698, 101.5037, 3000));
        assertEquals(20, body.getInt("maxResultCount"));
        assertEquals("DISTANCE", body.getString("rankPreference"));
        assertEquals("restaurant", body.getJSONArray("includedTypes").getString(0));
        JSONObject circle = body.getJSONObject("locationRestriction").getJSONObject("circle");
        assertEquals(3000, circle.getInt("radius"));
        assertEquals(3.0698, circle.getJSONObject("center").getDouble("latitude"), 0);
        assertEquals(101.5037, circle.getJSONObject("center").getDouble("longitude"), 0);
        assertTrue(body.toString().contains("food_court"));
    }

    @Test
    public void httpErrorsAreRecognised() {
        assertEquals(PlacesException.Reason.KEY_REJECTED, GeoapifyClient.reasonFor(401));
        assertEquals(PlacesException.Reason.KEY_REJECTED, GeoapifyClient.reasonFor(403));
        assertEquals(PlacesException.Reason.DAILY_LIMIT, GeoapifyClient.reasonFor(429));
        assertEquals(PlacesException.Reason.NOT_FOUND, GeoapifyClient.reasonFor(400));
        assertEquals(PlacesException.Reason.BAD_ANSWER, GeoapifyClient.reasonFor(500));
    }
}
