package com.example.myapplication.model;

import androidx.annotation.NonNull;

import java.util.Collections;
import java.util.List;

/** A path from the user to a food spot, as Geoapify planned it. */
public final class Route {

    /** How the user travels. The names are Geoapify's routing modes. */
    public enum Mode {
        WALK("walk"), MOTORCYCLE("motorcycle"), DRIVE("drive");

        @NonNull
        public final String apiName;

        Mode(@NonNull String apiName) {
            this.apiName = apiName;
        }
    }

    /** One instruction, such as "Turn right onto Jalan Pintar". */
    public static final class Step {

        @NonNull
        public final String instruction;
        /** The point of the path where this step starts. */
        public final int fromIndex;

        public Step(@NonNull String instruction, int fromIndex) {
            this.instruction = instruction;
            this.fromIndex = fromIndex;
        }
    }

    public final double[] latitudes;
    public final double[] longitudes;
    public final double distanceMetres;
    public final double durationSeconds;
    @NonNull
    public final List<Step> steps;

    public Route(@NonNull double[] latitudes, @NonNull double[] longitudes,
            double distanceMetres, double durationSeconds, @NonNull List<Step> steps) {
        if (latitudes.length != longitudes.length || latitudes.length < 2) {
            throw new IllegalArgumentException("A route needs at least two points");
        }
        this.latitudes = latitudes;
        this.longitudes = longitudes;
        this.distanceMetres = distanceMetres;
        this.durationSeconds = durationSeconds;
        this.steps = Collections.unmodifiableList(steps);
    }

    public int size() {
        return latitudes.length;
    }
}
