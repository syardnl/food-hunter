package com.example.myapplication.ui.notifications;

import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;

import com.example.myapplication.R;
import com.example.myapplication.data.NotificationRepository;
import com.example.myapplication.model.NotificationItem;
import com.example.myapplication.service.Notifier;
import com.example.myapplication.ui.details.SpotDetailFragment;
import com.example.myapplication.util.SpotKeys;
import com.google.firebase.auth.FirebaseAuth;

import java.util.regex.Pattern;

/** The screen behind a notification. */
public final class NotificationLink {

    /** No slashes, so it can only name an entry of the history. */
    private static final Pattern DOCUMENT_ID = Pattern.compile("[\\w-]{1,1000}");

    private NotificationLink() {
    }

    /** False for a normal app start. */
    public static boolean isIn(@Nullable Intent intent) {
        return intent != null
                && (intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0
                && (intent.hasExtra(Notifier.EXTRA_TYPE)
                || intent.hasExtra(Notifier.EXTRA_SPOT_KEY));
    }

    /** Also marks its entry in the history as read. */
    public static void open(@NonNull NavController navController, @NonNull Intent intent) {
        String uid = FirebaseAuth.getInstance().getUid();
        String id = intent.getStringExtra(Notifier.EXTRA_ID);
        if (uid != null && id != null && DOCUMENT_ID.matcher(id).matches()) {
            new NotificationRepository().markRead(uid, id);
        }
        open(navController, intent.getStringExtra(Notifier.EXTRA_TYPE),
                intent.getStringExtra(Notifier.EXTRA_SPOT_KEY));
    }

    /** Does nothing if the values make no sense, because another app could send them. */
    static void open(@NonNull NavController navController, @Nullable String type,
            @Nullable String spotKey) {
        NavOptions once = new NavOptions.Builder().setLaunchSingleTop(true).build();
        if (SpotKeys.parse(spotKey) != null) {
            navController.navigate(R.id.spotDetailFragment, SpotDetailFragment.arguments(spotKey));
        } else if (NotificationItem.Type.PET_HUNGRY.name().equals(type)
                && FirebaseAuth.getInstance().getUid() != null) {
            navController.navigate(R.id.petFragment, null, once);
        }
    }
}
