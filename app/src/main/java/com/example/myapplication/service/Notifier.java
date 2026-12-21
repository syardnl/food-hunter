package com.example.myapplication.service;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.app.NotificationChannelCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.example.myapplication.MainActivity;
import com.example.myapplication.R;

import java.util.Arrays;

/** Shows system notifications. Tapping one opens MainActivity with the extras named here. */
public final class Notifier {

    public static final String CHANNEL_PET = "pet";
    /** Also named in the manifest, for messages that Firebase shows by itself. */
    public static final String CHANNEL_REVIEWS = "reviews";

    /** A NotificationItem.Type name. */
    public static final String EXTRA_TYPE = "notificationType";
    /** Its document in the notification history. */
    public static final String EXTRA_ID = "notificationId";
    public static final String EXTRA_SPOT_KEY = "spotKey";

    /** Notifications are told apart by their tag. */
    private static final int ID = 1;

    private Notifier() {
    }

    /** Safe to repeat at every start. Android keeps what the user has changed. */
    public static void createChannels(@NonNull Context context) {
        NotificationManagerCompat.from(context).createNotificationChannelsCompat(Arrays.asList(
                channel(context, CHANNEL_PET, R.string.channel_pet,
                        R.string.channel_pet_description),
                channel(context, CHANNEL_REVIEWS, R.string.channel_reviews,
                        R.string.channel_reviews_description)));
    }

    private static NotificationChannelCompat channel(Context context, String id,
            @StringRes int name, @StringRes int description) {
        return new NotificationChannelCompat.Builder(id,
                NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(name))
                .setDescription(context.getString(description))
                .build();
    }

    /** False if the permission is missing, or if the user has blocked the app's notifications. */
    public static boolean isAllowed(@NonNull Context context) {
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
                && (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || ContextCompat.checkSelfPermission(context,
                        Manifest.permission.POST_NOTIFICATIONS)
                        == PackageManager.PERMISSION_GRANTED);
    }

    /**
     * Returns false if Android does not allow it.
     *
     * @param tag a newer notification with the same tag replaces the older one
     */
    @SuppressWarnings("MissingPermission") // isAllowed checks it.
    public static boolean show(@NonNull Context context, @NonNull String channel,
            @NonNull String tag, @Nullable String title, @Nullable String message,
            @NonNull Intent extras) {
        if (!isAllowed(context)) {
            return false;
        }
        Intent open = new Intent(context, MainActivity.class).putExtras(extras)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent onTap = PendingIntent.getActivity(context, tag.hashCode(), open,
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        NotificationManagerCompat.from(context).notify(tag, ID,
                new NotificationCompat.Builder(context, channel)
                        .setSmallIcon(R.drawable.ic_notifications)
                        .setColor(ContextCompat.getColor(context, R.color.dark_green))
                        .setContentTitle(title)
                        .setContentText(message)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                        .setContentIntent(onTap)
                        .setAutoCancel(true)
                        .setOnlyAlertOnce(true)
                        .build());
        return true;
    }
}
