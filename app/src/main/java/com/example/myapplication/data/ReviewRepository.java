package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.Review;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.util.RatingTotals;
import com.example.myapplication.util.SpotKeys;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Transaction;

import java.util.HashMap;
import java.util.Map;

/**
 * Reviews of any spot, at most one per user. A review, its photo and the spot's rating totals
 * always change in one transaction, and the security rules refuse any other combination.
 */
public class ReviewRepository {

    private static final String STATUS_PUBLISHED = "PUBLISHED";

    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    /** The result is null if the user has not reviewed this spot. */
    @NonNull
    public Task<Review> loadOwnReview(@NonNull String spotKey, @NonNull String uid) {
        return review(spotKey, uid).get().onSuccessTask(document ->
                Tasks.forResult(document.toObject(Review.class)));
    }

    /** Creates the user's review, or changes the one they already have. */
    @NonNull
    public Task<Void> saveReview(@NonNull String spotKey, @NonNull String uid, int rating,
            @Nullable String comment, @NonNull PhotoChange photo) {
        DocumentReference review = review(spotKey, uid);
        return firestore.runTransaction(transaction -> {
            DocumentSnapshot before = transaction.get(review);
            DocumentSnapshot meta = transaction.get(meta(spotKey));
            boolean hadPhoto = Boolean.TRUE.equals(before.getBoolean("hasPhoto"));

            Map<String, Object> fields = new HashMap<>();
            fields.put("rating", rating);
            fields.put("comment", comment);
            fields.put("hasPhoto", photo.hasPhotoAfter(hadPhoto));
            fields.put("updatedAt", FieldValue.serverTimestamp());
            if (before.exists()) {
                transaction.update(review, fields);
            } else {
                fields.put("authorId", uid);
                fields.put("status", STATUS_PUBLISHED);
                fields.put("createdAt", FieldValue.serverTimestamp());
                transaction.set(review, fields);
            }
            PhotoRepository.apply(transaction, photo(review), uid, photo, hadPhoto);
            writeTotals(transaction, spotKey, meta, ratingOf(before), rating);
            return null;
        });
    }

    private static void writeTotals(Transaction transaction, String spotKey, DocumentSnapshot meta,
            @Nullable Integer ratingBefore, @Nullable Integer ratingAfter) {
        RatingTotals totals = new RatingTotals(number(meta, "ratingSum"),
                number(meta, "ratingCount")).change(ratingBefore, ratingAfter);
        Map<String, Object> fields = new HashMap<>();
        fields.put("ratingSum", totals.sum);
        fields.put("ratingCount", totals.count);
        fields.put("updatedAt", FieldValue.serverTimestamp());
        if (meta.exists()) {
            transaction.update(meta.getReference(), fields);
            return;
        }
        SpotKeys.Parsed key = SpotKeys.parse(spotKey);
        fields.put("source", key.getSource().name());
        fields.put(key.getSource() == SpotSource.COMMUNITY ? "communityId" : "geoapifyPlaceId",
                key.getId());
        transaction.set(meta.getReference(), fields);
    }

    private static int number(DocumentSnapshot document, String field) {
        Long value = document.getLong(field);
        return value == null ? 0 : value.intValue();
    }

    @Nullable
    private static Integer ratingOf(DocumentSnapshot review) {
        return review.exists() ? (Integer) number(review, "rating") : null;
    }

    private DocumentReference meta(String spotKey) {
        return firestore.collection("spotMeta").document(spotKey);
    }

    private DocumentReference review(String spotKey, String uid) {
        return meta(spotKey).collection("reviews").document(uid);
    }

    private static DocumentReference photo(DocumentReference review) {
        return review.collection("photos").document("main");
    }
}
