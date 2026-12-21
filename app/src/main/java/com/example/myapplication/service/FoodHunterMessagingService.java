package com.example.myapplication.service;

import android.content.Intent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

/**
 * Receives push messages. There is no server that sends them, so they only come from the
 * Firebase console, for testing.
 */
public class FoodHunterMessagingService extends FirebaseMessagingService {

    @Override
    public void onNewToken(@NonNull String token) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid != null) {
            DeviceRegistration.register(uid);
        }
    }

    /** Only runs while the app is open. In the background Firebase shows the message itself. */
    @Override
    public void onMessageReceived(@NonNull RemoteMessage message) {
        RemoteMessage.Notification text = message.getNotification();
        if (text == null) {
            return;
        }
        Notifier.show(this, Notifier.CHANNEL_REVIEWS, tag(message.getMessageId()),
                text.getTitle(), text.getBody(), new Intent()
                        .putExtra(Notifier.EXTRA_TYPE, message.getData().get(Notifier.EXTRA_TYPE))
                        .putExtra(Notifier.EXTRA_SPOT_KEY,
                                message.getData().get(Notifier.EXTRA_SPOT_KEY)));
    }

    private static String tag(@Nullable String messageId) {
        return "push_" + messageId;
    }
}
