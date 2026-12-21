package com.example.myapplication.data;

import androidx.annotation.NonNull;

import com.example.myapplication.model.SpotSource;
import com.example.myapplication.util.SpotKeys;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The spots a user has saved. Observers see a change at once, also without internet: Firestore
 * then sends it later. Favourites never award points.
 */
public class FavouriteRepository {

    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    /** Reports the saved spot keys, newest first, now and after every change. */
    @NonNull
    public ListenerRegistration observeFavourites(@NonNull String uid,
            @NonNull Consumer<List<String>> onKeys, @NonNull Consumer<Exception> onProblem) {
        return favourites(uid).orderBy("savedAt", Query.Direction.DESCENDING)
                // Also reports when the server confirms the phone's copy.
                .addSnapshotListener(MetadataChanges.INCLUDE, (documents, problem) -> {
                    if (documents == null || !Confirmed.isCertain(documents)) {
                        onProblem.accept(problem != null ? problem : Confirmed.offline());
                        return;
                    }
                    List<String> keys = new ArrayList<>();
                    for (DocumentSnapshot document : documents) {
                        keys.add(document.getId());
                    }
                    onKeys.accept(keys);
                });
    }

    @NonNull
    public ListenerRegistration observeIsFavourite(@NonNull String uid, @NonNull String spotKey,
            @NonNull Consumer<Boolean> onChange) {
        return favourites(uid).document(spotKey).addSnapshotListener((document, problem) -> {
            if (document != null) {
                onChange.accept(document.exists());
            }
        });
    }

    /** Without internet the task stays open until the phone is online again. */
    @NonNull
    public Task<Void> addFavourite(@NonNull String uid, @NonNull String spotKey) {
        return favourites(uid).document(spotKey).set(fields(spotKey));
    }

    @NonNull
    public Task<Void> removeFavourite(@NonNull String uid, @NonNull String spotKey) {
        return favourites(uid).document(spotKey).delete();
    }

    @NonNull
    static Map<String, Object> fields(@NonNull String spotKey) {
        SpotKeys.Parsed key = SpotKeys.parse(spotKey);
        if (key == null) {
            throw new IllegalArgumentException("Not a valid spot key");
        }
        Map<String, Object> fields = new HashMap<>();
        fields.put("spotKey", spotKey);
        fields.put("source", key.getSource().name());
        if (key.getSource() == SpotSource.GEOAPIFY) {
            fields.put("geoapifyPlaceId", key.getId());
        }
        fields.put("savedAt", FieldValue.serverTimestamp());
        return fields;
    }

    private CollectionReference favourites(String uid) {
        return firestore.collection("users").document(uid).collection("favourites");
    }
}
