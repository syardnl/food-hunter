package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.Route;

/** Where the user is along a route. Pure maths, so it can be tested without a phone. */
public final class RouteProgress {

    /** Closer than this to the spot counts as arrived. */
    public static final double ARRIVAL_METRES = 30;
    /** Further than this from the path means the user took another way. */
    public static final double OFF_ROUTE_METRES = 45;

    private static final double METRES_PER_DEGREE = 111_320;

    /** Distance still to travel along the path. */
    public final double remainingMetres;
    /** Distance from the user to the path. */
    public final double offRouteMetres;
    /** The next instruction, or null if the route has none. */
    @Nullable
    public final Route.Step nextStep;
    /** Distance along the path to where nextStep starts. */
    public final double metresToNextStep;
    public final boolean arrived;
    /** The segment the user is on, so the next check does not jump back on a loop. */
    public final int segment;

    private RouteProgress(double remainingMetres, double offRouteMetres,
            @Nullable Route.Step nextStep, double metresToNextStep, boolean arrived,
            int segment) {
        this.remainingMetres = remainingMetres;
        this.offRouteMetres = offRouteMetres;
        this.nextStep = nextStep;
        this.metresToNextStep = metresToNextStep;
        this.arrived = arrived;
        this.segment = segment;
    }

    /**
     * @param accuracyMetres the GPS accuracy; a vague fix is not called off the route
     * @param lastSegment the segment of the previous check, or 0
     */
    @NonNull
    public static RouteProgress of(@NonNull Route route, double latitude, double longitude,
            double accuracyMetres, int lastSegment) {
        int last = route.size() - 1;
        double[] along = cumulative(route);

        int bestSegment = 0;
        double bestFraction = 0;
        double bestDistance = Double.MAX_VALUE;
        // Only small steps back are allowed, so a path that passes the same road twice
        // does not send the user back to the first pass.
        int start = Math.max(0, Math.min(lastSegment, last - 1) - 2);
        for (int i = start; i < last; i++) {
            double[] hit = project(route, i, latitude, longitude);
            if (hit[1] < bestDistance) {
                bestDistance = hit[1];
                bestFraction = hit[0];
                bestSegment = i;
            }
        }
        double segmentLength = along[bestSegment + 1] - along[bestSegment];
        double travelled = along[bestSegment] + bestFraction * segmentLength;
        double remaining = Math.max(0, along[last] - travelled);

        Route.Step next = null;
        double toNext = 0;
        for (Route.Step step : route.steps) {
            double stepAt = along[Math.min(step.fromIndex, last)];
            if (stepAt > travelled + 1) {
                next = step;
                toNext = stepAt - travelled;
                break;
            }
        }
        if (next == null && !route.steps.isEmpty()) {
            next = route.steps.get(route.steps.size() - 1);
            toNext = remaining;
        }
        double toSpot = DistanceUtils.distanceMetres(latitude, longitude,
                route.latitudes[last], route.longitudes[last]);
        boolean arrived = toSpot <= ARRIVAL_METRES
                || (remaining <= ARRIVAL_METRES && bestDistance <= OFF_ROUTE_METRES);
        double offRoute = Math.max(0, bestDistance - Math.max(0, accuracyMetres));
        return new RouteProgress(remaining, offRoute, next, toNext, arrived, bestSegment);
    }

    public boolean isOffRoute() {
        return !arrived && offRouteMetres > OFF_ROUTE_METRES;
    }

    /** Path length from the start to each point. */
    private static double[] cumulative(Route route) {
        double[] along = new double[route.size()];
        for (int i = 1; i < route.size(); i++) {
            along[i] = along[i - 1] + DistanceUtils.distanceMetres(route.latitudes[i - 1],
                    route.longitudes[i - 1], route.latitudes[i], route.longitudes[i]);
        }
        return along;
    }

    /**
     * The closest point of segment i to the user, on a flat map around the user, which is
     * exact enough for the few hundred metres of one segment.
     *
     * @return {fraction along the segment, distance in metres}
     */
    private static double[] project(Route route, int i, double latitude, double longitude) {
        double scale = Math.cos(Math.toRadians(latitude));
        double ax = (route.longitudes[i] - longitude) * scale * METRES_PER_DEGREE;
        double ay = (route.latitudes[i] - latitude) * METRES_PER_DEGREE;
        double bx = (route.longitudes[i + 1] - longitude) * scale * METRES_PER_DEGREE;
        double by = (route.latitudes[i + 1] - latitude) * METRES_PER_DEGREE;
        double dx = bx - ax;
        double dy = by - ay;
        double lengthSquared = dx * dx + dy * dy;
        double fraction = lengthSquared == 0 ? 0
                : Math.max(0, Math.min(1, -(ax * dx + ay * dy) / lengthSquared));
        double px = ax + fraction * dx;
        double py = ay + fraction * dy;
        return new double[]{fraction, Math.sqrt(px * px + py * py)};
    }
}
