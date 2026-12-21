package com.example.myapplication.data;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QuerySnapshot;

/**
 * Without internet, Firestore answers a list from the phone's copy. If that copy is empty, it
 * does not mean that there is nothing, so the screens must not say so.
 */
final class Confirmed {

    private Confirmed() {
    }

    /** False if the list is empty only because the server was not asked. */
    static boolean isCertain(@NonNull QuerySnapshot documents) {
        return isCertain(documents.isEmpty(), documents.getMetadata().isFromCache());
    }

    static boolean isCertain(boolean empty, boolean fromCache) {
        return !empty || !fromCache;
    }

    /** Fails like a lost connection if the empty answer is not certain. */
    @NonNull
    static Task<QuerySnapshot> orOffline(@NonNull Task<QuerySnapshot> query) {
        return query.onSuccessTask(documents -> isCertain(documents)
                ? Tasks.forResult(documents) : Tasks.forException(offline()));
    }

    @NonNull
    static FirebaseFirestoreException offline() {
        return new FirebaseFirestoreException("Not confirmed by the server",
                FirebaseFirestoreException.Code.UNAVAILABLE);
    }
}
