package com.example.myapplication.data;

import androidx.annotation.NonNull;

import com.example.myapplication.model.CheckIn;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.List;

/** Reads the user's own check-ins. RewardRepository writes them. */
public class CheckInHistoryRepository {

    private static final int LIMIT = 100;

    /** The latest check-ins, newest first. */
    @NonNull
    public Task<List<CheckIn>> load(@NonNull String uid) {
        return Confirmed.orOffline(FirebaseFirestore.getInstance().collection("users")
                .document(uid).collection("checkinHistory")
                .orderBy("eventAt", Query.Direction.DESCENDING).limit(LIMIT).get())
                .continueWith(task -> task.getResult().toObjects(CheckIn.class));
    }
}
