package com.example.myapplication.data;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class GeoapifyClientTest {

    @Test
    public void nearbyRequestHasTheAgreedLimits() {
        assertEquals("places?categories=catering.restaurant,catering.fast_food,catering.cafe,"
                        + "catering.food_court&filter=circle:101.503700,3.069800,3000"
                        + "&bias=proximity:101.503700,3.069800&limit=50&lang=en",
                GeoapifyClient.nearbyPath(3.0698, 101.5037));
    }

    @Test
    public void httpErrorsAreRecognised() {
        assertEquals(PlacesException.Reason.KEY_REJECTED, GeoapifyClient.reasonFor(401));
        assertEquals(PlacesException.Reason.DAILY_LIMIT, GeoapifyClient.reasonFor(429));
        assertEquals(PlacesException.Reason.NOT_FOUND, GeoapifyClient.reasonFor(400));
        assertEquals(PlacesException.Reason.BAD_ANSWER, GeoapifyClient.reasonFor(500));
    }
}
