package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.LeaderboardEntry;
import com.example.myapplication.util.AccountInput;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

/** Reads the leaderboards. RewardRepository writes them. */
public class LeaderboardRepository {

    public static final int TOP = 50;

    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    /**
     * The best users of a period, most points first. Firestore breaks ties by UID in the same
     * direction, so the order is always the same and no extra index is needed.
     *
     * @param periodKey see PeriodKeys
     */
    @NonNull
    public Task<List<LeaderboardEntry>> loadTop(@NonNull String periodKey) {
        return Confirmed.orOffline(entries(periodKey)
                .orderBy("points", Query.Direction.DESCENDING).limit(TOP).get())
                .continueWith(task -> {
                    List<LeaderboardEntry> entries = new ArrayList<>();
                    for (DocumentSnapshot document : task.getResult()) {
                        entries.add(entry(document));
                    }
                    return entries;
                });
    }

    /** The result is null if the user has no points in this period. */
    @NonNull
    public Task<LeaderboardEntry> loadOwn(@NonNull String periodKey, @NonNull String uid) {
        return entries(periodKey).document(uid).get()
                .continueWith(task -> entry(task.getResult()));
    }

    private CollectionReference entries(String periodKey) {
        return firestore.collection("leaderboards").document(periodKey).collection("entries");
    }

    @Nullable
    private static LeaderboardEntry entry(DocumentSnapshot document) {
        Long points = document.getLong("points");
        return points == null ? null : new LeaderboardEntry(document.getId(),
                AccountInput.displayNameOrDefault(document.getString("displayName")),
                points.intValue());
    }
}
