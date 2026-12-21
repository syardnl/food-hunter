package com.example.myapplication.service;

import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.myapplication.R;
import com.example.myapplication.data.NotificationRepository;
import com.example.myapplication.data.ProfileRepository;
import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.model.NotificationItem;
import com.example.myapplication.model.PetMood;
import com.example.myapplication.ui.PetText;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/** Checks again whether Si Nasi is hungry, and only then says so. */
public class PetReminderWorker extends Worker {

    private static final int MAX_ATTEMPTS = 3;
    private static final long WAIT_SECONDS = 20;

    public PetReminderWorker(@NonNull Context context, @NonNull WorkerParameters parameters) {
        super(context, parameters);
    }

    @NonNull
    @Override
    public Result doWork() {
        String uid = getInputData().getString(PetReminder.KEY_UID);
        if (uid == null || !uid.equals(FirebaseAuth.getInstance().getUid())) {
            return Result.success(); // Somebody else uses the app now.
        }
        HunterProfile profile;
        try {
            // Without internet this is the copy on the phone.
            profile = Tasks.await(new ProfileRepository().loadProfile(uid), WAIT_SECONDS,
                    TimeUnit.SECONDS);
        } catch (ExecutionException | TimeoutException e) {
            return getRunAttemptCount() + 1 < MAX_ATTEMPTS ? Result.retry() : Result.failure();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.retry();
        }
        Context context = getApplicationContext();
        if (!PetReminder.isWanted(profile)) {
            return Result.success();
        }
        if (System.currentTimeMillis() < PetReminder.lastFedAt(profile)
                + PetReminder.delay(context)) {
            PetReminder.update(context, uid, profile); // Fed on another phone meanwhile.
            return Result.success();
        }
        showHungry(context, uid, "pet_" + PetReminder.lastFedAt(profile));
        return Result.success();
    }

    /** @param id the same on every phone of this user, so the history has one entry */
    private void showHungry(Context context, String uid, String id) {
        String title = context.getString(R.string.notify_hungry_title,
                context.getString(PetText.mood(PetMood.HUNGRY)));
        String message = context.getString(R.string.notify_hungry_message);
        Notifier.show(context, Notifier.CHANNEL_PET, PetReminder.class.getSimpleName(), title,
                message, new Intent()
                        .putExtra(Notifier.EXTRA_TYPE, NotificationItem.Type.PET_HUNGRY.name())
                        .putExtra(Notifier.EXTRA_ID, id));
        try {
            Tasks.await(new NotificationRepository().addIfNew(uid, new NotificationItem(id,
                    NotificationItem.Type.PET_HUNGRY, title, message, null)), WAIT_SECONDS,
                    TimeUnit.SECONDS);
        } catch (ExecutionException | TimeoutException e) {
            // Only the history entry is missing. The reminder itself is on the screen.
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
