package com.example.myapplication.data;

import com.example.myapplication.util.DistanceUtils;

/**
 * Decides when Geoapify may be asked again: the first time in a session, when the user refreshes,
 * or after moving more than 500 m. A failed search counts too, so a bad connection cannot cause a
 * request for every GPS update.
 */
public final class SearchThrottle {

    static final double MIN_MOVE_METRES = 500;

    private boolean searched;
    private double latitude;
    private double longitude;

    public boolean maySearch(double newLatitude, double newLongitude, boolean refresh) {
        return !searched || refresh || hasMoved(newLatitude, newLongitude);
    }

    /** True if the last search was somewhere else. */
    boolean hasMoved(double newLatitude, double newLongitude) {
        return searched && !DistanceUtils.isWithinRadius(latitude, longitude, newLatitude,
                newLongitude, MIN_MOVE_METRES);
    }

    public void onSearch(double newLatitude, double newLongitude) {
        searched = true;
        latitude = newLatitude;
        longitude = newLongitude;
    }
}
