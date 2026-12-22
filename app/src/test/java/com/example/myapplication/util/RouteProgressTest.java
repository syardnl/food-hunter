package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.model.Route;

import org.junit.Test;

import java.util.Arrays;

public class RouteProgressTest {

    // About 111 m north, 111 m north, then about 111 m east.
    private static final Route ROUTE = new Route(
            new double[]{3.000, 3.001, 3.002, 3.002},
            new double[]{101.000, 101.000, 101.000, 101.001},
            333, 240, Arrays.asList(
                    new Route.Step("Walk north.", 0),
                    new Route.Step("Turn right.", 2),
                    new Route.Step("You have arrived.", 3)));

    @Test
    public void atTheStartTheWholeRouteRemains() {
        RouteProgress progress = RouteProgress.of(ROUTE, 3.000, 101.000, 5, 0);
        assertEquals(333, progress.remainingMetres, 3);
        assertEquals("Turn right.", progress.nextStep.instruction);
        assertEquals(222, progress.metresToNextStep, 3);
        assertFalse(progress.isOffRoute());
        assertFalse(progress.arrived);
    }

    @Test
    public void halfwayAlongTheFirstRoad() {
        RouteProgress progress = RouteProgress.of(ROUTE, 3.0005, 101.000, 5, 0);
        assertEquals(278, progress.remainingMetres, 3);
        assertEquals(167, progress.metresToNextStep, 3);
    }

    @Test
    public void afterTheTurnTheArrivalIsNext() {
        RouteProgress progress = RouteProgress.of(ROUTE, 3.002, 101.0003, 5, 0);
        assertEquals("You have arrived.", progress.nextStep.instruction);
        assertEquals(78, progress.remainingMetres, 3);
        assertEquals(2, progress.segment);
    }

    @Test
    public void walkingAwayFromThePathIsOffRoute() {
        // About 110 m west of the first road.
        assertTrue(RouteProgress.of(ROUTE, 3.0005, 100.999, 5, 0).isOffRoute());
        // A vague fix of 100 m is not enough to say so.
        assertFalse(RouteProgress.of(ROUTE, 3.0005, 100.999, 100, 0).isOffRoute());
    }

    @Test
    public void nearTheSpotCountsAsArrived() {
        RouteProgress progress = RouteProgress.of(ROUTE, 3.002, 100.99985 + 0.001, 5, 2);
        assertTrue(progress.arrived);
        assertFalse(progress.isOffRoute());
    }
}
