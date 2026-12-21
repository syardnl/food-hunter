package com.example.myapplication;

import android.content.Context;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

/** The release build has no testing help. See the version in src/debug. */
public final class DebugTools {

    private DebugTools() {
    }

    public static long petReminderDelay(@NonNull Context context, long normalMillis) {
        return normalMillis;
    }

    public static void addPetReminderSwitch(@NonNull ViewGroup panel,
            @NonNull Runnable onChange) {
        // Nothing to add.
    }
}
