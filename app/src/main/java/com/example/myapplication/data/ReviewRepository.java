package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.example.myapplication.model.Review;
import com.example.myapplication.model.ReviewItem;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.util.RatingTotals;
import com.example.myapplication.util.SpotKeys;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.MetadataChanges;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Transaction;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Reviews of any spot, at most one per user. A review, its photo and the spot's rating totals
 * always change in one transaction, and the security rules refuse any other combination.
 */
public class ReviewRepository {

    private static final String STATUS_PUBLISHED = "PUBLISHED";
    /** Firestore accepts at most 30 values in one "in" query. */
    private static final int NAME_BATCH = 30;
    /** A review without a time is still being saved, so it is the newest. */
    @VisibleForTesting
    static final Comparator<Review> NEWEST_FIRST = Comparator.comparing(Review::getCreatedAt,
            Comparator.nullsFirst(Comparator.reverseOrder()));

    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    /**
     * All reviews of a spot, newest first. Sorting happens here, so no Firestore index is needed.
     * Names that cannot be loaded are null.
     */
    @NonNull
    public Task<List<ReviewItem>> loadReviews(@NonNull String spotKey) {
        return Confirmed.orOffline(meta(spotKey).collection("reviews")
                .whereEqualTo("status", STATUS_PUBLISHED).get())
                .onSuccessTask(documents -> {
                    List<Review> reviews = documents.toObjects(Review.class);
                    Collections.sort(reviews, NEWEST_FIRST);
                    return addNames(reviews);
                });
    }

    /**
     * Reports when the rating of each spot last changed, in epoch milliseconds, now and after
     * every change. Only answers from the server count.
     *
     * @param spotKeys at most 30
     */
    @NonNull
    public ListenerRegistration observeRatingChanges(@NonNull Collection<String> spotKeys,
            @NonNull Consumer<Map<String, Long>> onChange) {
        return firestore.collection("spotMeta")
                .whereIn(FieldPath.documentId(), new ArrayList<>(spotKeys))
                // Otherwise there is no second report if the server agrees with the phone's copy.
                .addSnapshotListener(MetadataChanges.INCLUDE, (documents, problem) -> {
                    if (documents == null || documents.getMetadata().isFromCache()) {
                        return;
                    }
                    Map<String, Long> times = new HashMap<>();
                    for (DocumentSnapshot meta : documents) {
                        Timestamp time = meta.getTimestamp("updatedAt");
                        if (time != null) { // Null while it is still being saved.
                            times.put(meta.getId(), time.toDate().getTime());
                        }
                    }
                    onChange.accept(times);
                });
    }

    private Task<List<ReviewItem>> addNames(List<Review> reviews) {
        List<Task<QuerySnapshot>> batches = new ArrayList<>();
        for (int start = 0; start < reviews.size(); start += NAME_BATCH) {
            List<String> uids = new ArrayList<>();
            for (Review review : reviews.subList(start,
                    Math.min(start + NAME_BATCH, reviews.size()))) {
                uids.add(review.getAuthorId());
            }
            batches.add(firestore.collection("publicProfiles")
                    .whereIn(FieldPath.documentId(), uids).get());
        }
        return Tasks.whenAllComplete(batches).continueWith(ignored -> {
            Map<String, String> names = new HashMap<>();
            for (Task<QuerySnapshot> batch : batches) {
                if (batch.isSuccessful()) {
                    for (DocumentSnapshot profile : batch.getResult()) {
                        names.put(profile.getId(), profile.getString("displayName"));
                    }
                }
            }
            List<ReviewItem> items = new ArrayList<>();
            for (Review review : reviews) {
                items.add(new ReviewItem(review, names.get(review.getAuthorId())));
            }
            return items;
        });
    }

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

    /** Points that were earned with the review stay. */
    @NonNull
    public Task<Void> deleteReview(@NonNull String spotKey, @NonNull String uid) {
        DocumentReference review = review(spotKey, uid);
        return firestore.runTransaction(transaction -> {
            DocumentSnapshot before = transaction.get(review);
            DocumentSnapshot meta = transaction.get(meta(spotKey));
            if (before.exists()) { // It may already be deleted on another phone.
                PhotoRepository.apply(transaction, photo(review), uid, PhotoChange.REMOVE,
                        Boolean.TRUE.equals(before.getBoolean("hasPhoto")));
                transaction.delete(review);
                writeTotals(transaction, spotKey, meta, ratingOf(before), null);
            }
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
