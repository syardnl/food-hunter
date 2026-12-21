package com.example.myapplication.service;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.service.PetReminder.Plan;

import org.junit.Test;

public class PetReminderTest {

    private static final long FED = 1_000_000;
    private static final long DUE = 2_000_000;

    @Test
    public void switchedOffCancels() {
        assertEquals(Plan.CANCEL, PetReminder.plan(false, FED, DUE, FED));
        assertEquals(Plan.CANCEL, PetReminder.plan(false, FED, DUE, DUE));
    }

    @Test
    public void unknownMealCancels() {
        assertEquals(Plan.CANCEL, PetReminder.plan(true, 0, DUE, FED));
    }

    @Test
    public void beforeTheTimeItIsPlanned() {
        assertEquals(Plan.SCHEDULE, PetReminder.plan(true, FED, DUE, FED));
        assertEquals(Plan.SCHEDULE, PetReminder.plan(true, FED, DUE, DUE - 1));
    }

    /** Otherwise opening the app would remind the user again and again. */
    @Test
    public void afterTheTimeNothingNewIsPlanned() {
        assertEquals(Plan.LEAVE, PetReminder.plan(true, FED, DUE, DUE));
        assertEquals(Plan.LEAVE, PetReminder.plan(true, FED, DUE, DUE + 1));
    }
}
