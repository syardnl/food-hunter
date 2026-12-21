package com.example.myapplication.service;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;

import com.example.myapplication.DebugTools;
import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.util.PetCalculator;

import java.util.concurrent.TimeUnit;

/** Plans the one reminder for when Si Nasi becomes hungry. */
public final class PetReminder {

    public enum Plan { CANCEL, SCHEDULE, LEAVE }

    static final String KEY_UID = "uid";
    /** Work with the same name replaces the older one, so there is never a second reminder. */
    private static final String NAME = "petReminder";

    private PetReminder() {
    }

    /** Call it with every new version of the profile: after feeding, and after a new choice. */
    public static void update(@NonNull Context context, @NonNull String uid,
            @NonNull HunterProfile profile) {
        long now = System.currentTimeMillis();
        long dueAt = lastFedAt(profile) + delay(context);
        switch (plan(isWanted(profile), lastFedAt(profile), dueAt, now)) {
            case CANCEL:
                cancel(context);
                break;
            case SCHEDULE:
                WorkManager.getInstance(context).enqueueUniqueWork(NAME,
                        ExistingWorkPolicy.REPLACE,
                        new OneTimeWorkRequest.Builder(PetReminderWorker.class)
                                .setInitialDelay(dueAt - now, TimeUnit.MILLISECONDS)
                                .setInputData(new Data.Builder().putString(KEY_UID, uid).build())
                                .build());
                break;
            default:
                // The reminder is about to appear or has appeared. The next meal plans a new one.
        }
    }

    public static void cancel(@NonNull Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(NAME);
    }

    @NonNull
    @VisibleForTesting
    static Plan plan(boolean wanted, long lastFedAt, long dueAt, long now) {
        if (!wanted || lastFedAt == 0) {
            return Plan.CANCEL;
        }
        return now < dueAt ? Plan.SCHEDULE : Plan.LEAVE;
    }

    static boolean isWanted(@NonNull HunterProfile profile) {
        return profile.getPreferences() != null && profile.getPreferences().isPetReminder();
    }

    /** Epoch milliseconds, or 0. */
    static long lastFedAt(@NonNull HunterProfile profile) {
        return profile.getPet() == null || profile.getPet().getLastFedAt() == null ? 0
                : profile.getPet().getLastFedAt().toDate().getTime();
    }

    static long delay(@NonNull Context context) {
        return DebugTools.petReminderDelay(context, PetCalculator.HUNGRY_AFTER_MILLIS);
    }
}
