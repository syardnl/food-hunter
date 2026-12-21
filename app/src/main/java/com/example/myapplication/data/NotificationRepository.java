package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;

import com.example.myapplication.model.NotificationItem;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Query;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** The user's notification choices, history and devices. */
public class NotificationRepository {

    /** Field names inside users/{uid}.preferences. */
    public static final String PET_REMINDER = "petReminder";
    public static final String REVIEW_ALERT = "reviewAlert";

    private static final int LIMIT = 50;

    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    /** Without internet the task stays open until the phone is online again. */
    @NonNull
    public Task<Void> savePreference(@NonNull String uid, @NonNull String preference,
            boolean on) {
        return user(uid).update("preferences." + preference, on,
                "updatedAt", FieldValue.serverTimestamp());
    }

    /** Reports the newest notifications first, now and after every change. */
    @NonNull
    public ListenerRegistration observeNotifications(@NonNull String uid,
            @NonNull Consumer<List<NotificationItem>> onItems,
            @NonNull Consumer<Exception> onProblem) {
        return history(uid).orderBy("createdAt", Query.Direction.DESCENDING).limit(LIMIT)
                // Also reports when the server confirms the phone's copy.
                .addSnapshotListener(MetadataChanges.INCLUDE, (documents, problem) -> {
                    if (documents == null || !Confirmed.isCertain(documents)) {
                        onProblem.accept(problem != null ? problem : Confirmed.offline());
                    } else {
                        // An entry that is still being saved gets the phone's time meanwhile.
                        onItems.accept(documents.toObjects(NotificationItem.class,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE));
                    }
                });
    }

    /**
     * Adds an entry unless there is one with this ID, for example from another phone. The result
     * is true if it is new.
     */
    @NonNull
    public Task<Boolean> addIfNew(@NonNull String uid, @NonNull NotificationItem item) {
        DocumentReference entry = history(uid).document(item.getId());
        return entry.get().continueWith(task -> {
            if (task.isSuccessful() && task.getResult().exists()) {
                return false;
            }
            entry.set(fields(item)); // Without internet it is sent later.
            return true;
        });
    }

    @NonNull
    @VisibleForTesting
    static Map<String, Object> fields(@NonNull NotificationItem item) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("type", item.getType());
        fields.put("title", item.getTitle());
        fields.put("message", item.getMessage());
        fields.put("spotKey", item.getSpotKey());
        fields.put("createdAt", FieldValue.serverTimestamp());
        fields.put("readAt", null);
        return fields;
    }

    @NonNull
    public Task<Void> markRead(@NonNull String uid, @NonNull String id) {
        return history(uid).document(id).update("readAt", FieldValue.serverTimestamp());
    }

    /** @param deviceId one per installation, so a new token replaces the old one */
    @NonNull
    public Task<Void> registerDevice(@NonNull String uid, @NonNull String deviceId,
            @NonNull String token) {
        Map<String, Object> fields = new HashMap<>();
        fields.put("fcmToken", token);
        fields.put("updatedAt", FieldValue.serverTimestamp());
        return device(uid, deviceId).set(fields);
    }

    @NonNull
    public Task<Void> unregisterDevice(@NonNull String uid, @NonNull String deviceId) {
        return device(uid, deviceId).delete();
    }

    private DocumentReference device(String uid, String deviceId) {
        return user(uid).collection("devices").document(deviceId);
    }

    private CollectionReference history(String uid) {
        return user(uid).collection("notifications");
    }

    private DocumentReference user(String uid) {
        return firestore.collection("users").document(uid);
    }
}
