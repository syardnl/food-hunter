package com.example.myapplication.data;

/** The spot was deleted, never existed, or its key is not valid. Trying again does not help. */
public class SpotUnavailableException extends Exception {

    public SpotUnavailableException() {
        super("Spot unavailable");
    }
}
