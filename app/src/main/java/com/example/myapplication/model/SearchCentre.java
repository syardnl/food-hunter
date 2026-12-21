package com.example.myapplication.model;

/** The point that nearby food is searched around. */
public final class SearchCentre {

    public enum Kind {
        GPS,
        /** Used when the phone's location is not available. The screen must label it. */
        TEST_AREA,
        PIN
    }

    public static final SearchCentre CAMPUS =
            new SearchCentre(3.0698, 101.5037, Kind.TEST_AREA);

    public final double latitude;
    public final double longitude;
    public final Kind kind;

    public SearchCentre(double latitude, double longitude, Kind kind) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.kind = kind;
    }
}
