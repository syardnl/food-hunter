package com.example.myapplication.ui.auth;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.example.myapplication.R;

import org.junit.Test;

public class PendingActionTest {

    @Test
    public void onlyAccountScreensNeedSignIn() {
        assertEquals(PendingAction.OPEN_ADD,
                PendingAction.forDestination(R.id.addSpotFragment));
        assertEquals(PendingAction.OPEN_FAVOURITES,
                PendingAction.forDestination(R.id.favouritesFragment));
        assertEquals(PendingAction.OPEN_PROFILE,
                PendingAction.forDestination(R.id.profileFragment));
        assertNull(PendingAction.forDestination(R.id.mapFragment));
        assertNull(PendingAction.forDestination(R.id.searchFragment));
        assertNull(PendingAction.forDestination(R.id.spotDetailFragment));
        assertNull(PendingAction.forDestination(0));
    }
}
