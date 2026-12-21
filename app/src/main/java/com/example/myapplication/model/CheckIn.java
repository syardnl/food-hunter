package com.example.myapplication.model;

import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;

/** One successful check-in, stored at {@code users/{uid}/checkinHistory/{eventId}}. */
public class CheckIn {

    private String spotKey;
    /** As it was at the time, because the spot may be deleted later. */
    private String spotName;
    @Nullable
    private Timestamp eventAt;
    private String method;
    private double distanceMetres;
    private int pointsAwarded;

    public CheckIn() {
        // Required by Firestore.
    }

    public String getSpotKey() {
        return spotKey;
    }

    public void setSpotKey(String spotKey) {
        this.spotKey = spotKey;
    }

    public String getSpotName() {
        return spotName;
    }

    public void setSpotName(String spotName) {
        this.spotName = spotName;
    }

    @Nullable
    public Timestamp getEventAt() {
        return eventAt;
    }

    public void setEventAt(@Nullable Timestamp eventAt) {
        this.eventAt = eventAt;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public double getDistanceMetres() {
        return distanceMetres;
    }

    public void setDistanceMetres(double distanceMetres) {
        this.distanceMetres = distanceMetres;
    }

    public int getPointsAwarded() {
        return pointsAwarded;
    }

    public void setPointsAwarded(int pointsAwarded) {
        this.pointsAwarded = pointsAwarded;
    }
}
