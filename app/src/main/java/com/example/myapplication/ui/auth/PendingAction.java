package com.example.myapplication.ui.auth;

import androidx.annotation.IdRes;
import androidx.annotation.Nullable;

import com.example.myapplication.R;

/** What a guest wanted to do when the sign-in dialog appeared. */
public enum PendingAction {
    OPEN_ADD(R.id.addSpotFragment),
    OPEN_FAVOURITES(R.id.favouritesFragment),
    OPEN_PROFILE(R.id.profileFragment),
    OPEN_NOTIFICATIONS(R.id.notificationsFragment),
    FAVOURITE(0),
    CHECK_IN(0),
    WRITE_REVIEW(0),
    EDIT_SPOT(0);

    /** The screen to open after sign-in, or 0 if the previous screen finishes the action itself. */
    @IdRes
    final int tab;

    PendingAction(@IdRes int tab) {
        this.tab = tab;
    }

    /** Returns null if guests may open this destination. */
    @Nullable
    public static PendingAction forDestination(@IdRes int destination) {
        for (PendingAction action : values()) {
            if (action.tab != 0 && action.tab == destination) {
                return action;
            }
        }
        return null;
    }
}
