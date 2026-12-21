package com.example.myapplication.model;

import androidx.annotation.Nullable;

import com.google.firebase.Timestamp;

/** A points award written by the backend at {@code pointEvents/{eventId}}. */
public class PointEvent {

    private String uid;
    private String action;
    @Nullable
    private String spotKey;
    private int points;
    @Nullable
    private Timestamp eventAt;
    private String weekKey;
    private String monthKey;

    public PointEvent() {
        // Required by Firestore.
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    @Nullable
    public String getSpotKey() {
        return spotKey;
    }

    public void setSpotKey(@Nullable String spotKey) {
        this.spotKey = spotKey;
    }

    public int getPoints() {
        return points;
    }

    public void setPoints(int points) {
        this.points = points;
    }

    @Nullable
    public Timestamp getEventAt() {
        return eventAt;
    }

    public void setEventAt(@Nullable Timestamp eventAt) {
        this.eventAt = eventAt;
    }

    public String getWeekKey() {
        return weekKey;
    }

    public void setWeekKey(String weekKey) {
        this.weekKey = weekKey;
    }

    public String getMonthKey() {
        return monthKey;
    }

    public void setMonthKey(String monthKey) {
        this.monthKey = monthKey;
    }
}
