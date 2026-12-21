package com.example.myapplication.data;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

/** The user's notification choices. */
public class NotificationRepository {

    /** Field names inside users/{uid}.preferences. */
    public static final String PET_REMINDER = "petReminder";
    public static final String REVIEW_ALERT = "reviewAlert";

    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    /** Without internet the task stays open until the phone is online again. */
    @NonNull
    public Task<Void> savePreference(@NonNull String uid, @NonNull String preference,
            boolean on) {
        return user(uid).update("preferences." + preference, on,
                "updatedAt", FieldValue.serverTimestamp());
    }

    private DocumentReference user(String uid) {
        return firestore.collection("users").document(uid);
    }
}
