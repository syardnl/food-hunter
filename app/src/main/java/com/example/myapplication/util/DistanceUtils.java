package com.example.myapplication.util;

/** Straight-line distances between coordinates given in degrees. */
public final class DistanceUtils {

    /** The radius that is always loaded, and the default filter. */
    public static final double NEARBY_RADIUS_METRES = 3_000;
    /** The range the user can choose from. Google finds places up to 50 km away. */
    public static final double MIN_RADIUS_METRES = 1_000;
    public static final double MAX_RADIUS_METRES = 50_000;

    private static final double EARTH_RADIUS_METRES = 6_371_000;

    private DistanceUtils() {
    }

    /** Haversine distance in metres. */
    public static double distanceMetres(double lat1, double lng1, double lat2, double lng2) {
        double sinLat = Math.sin(Math.toRadians(lat2 - lat1) / 2);
        double sinLng = Math.sin(Math.toRadians(lng2 - lng1) / 2);
        double a = sinLat * sinLat
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * sinLng * sinLng;
        // Rounding can push a just above 1 for opposite points.
        return 2 * EARTH_RADIUS_METRES * Math.asin(Math.sqrt(Math.min(1, a)));
    }

    /** Rounded up slightly, so an area built from it is never too small. */
    public static double metresToLatitudeDegrees(double metres) {
        return Math.toDegrees(metres / EARTH_RADIUS_METRES) * 1.001;
    }

    /** True if the two points are at most radiusMetres apart. */
    public static boolean isWithinRadius(double lat1, double lng1, double lat2, double lng2,
            double radiusMetres) {
        return distanceMetres(lat1, lng1, lat2, lng2) <= radiusMetres;
    }
}
