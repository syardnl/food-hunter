package com.example.myapplication.service;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;

import com.example.myapplication.R;
import com.example.myapplication.data.NotificationRepository;
import com.example.myapplication.data.ReviewRepository;
import com.example.myapplication.data.SpotRepository;
import com.example.myapplication.model.NotificationItem;
import com.example.myapplication.model.ReviewItem;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Notices new reviews on the user's own spots while the app is open. A push message to a closed
 * app would need a trusted server. Reviews from the time the app was closed are found too.
 */
class ReviewWatcher {

    private final Context context;
    /** For each user: up to which server time the reviews have been looked at. */
    private final SharedPreferences seen;
    private final SpotRepository spots;
    private final ReviewRepository reviews = new ReviewRepository();
    private final NotificationRepository notifications = new NotificationRepository();
    @Nullable
    private String uid;
    /** Spot key to name. */
    private Map<String, String> names = Collections.emptyMap();
    @Nullable
    private ListenerRegistration spotListener;
    @Nullable
    private ListenerRegistration ratingListener;
    /** Like the stored value, but already counts reviews that are being loaded. */
    private long handledUntil;

    ReviewWatcher(@NonNull Context context) {
        this.context = context;
        seen = context.getSharedPreferences("reviewWatcher", Context.MODE_PRIVATE);
        spots = new SpotRepository(context);
    }

    /** Safe to call again for the same user. */
    void start(@NonNull String newUid) {
        if (newUid.equals(uid)) {
            return;
        }
        stop();
        uid = newUid;
        handledUntil = 0;
        spotListener = spots.observeOwnSpots(newUid, this::onSpots);
    }

    void stop() {
        uid = null;
        names = Collections.emptyMap();
        if (spotListener != null) {
            spotListener.remove();
            spotListener = null;
        }
        stopRatings();
    }

    /** After turning the alert off and on again, only later reviews count. */
    void forget(@NonNull String oldUid) {
        stop();
        seen.edit().remove(oldUid).apply();
    }

    private void onSpots(Map<String, String> newNames) {
        boolean sameSpots = newNames.keySet().equals(names.keySet());
        names = newNames;
        if (sameSpots) {
            return;
        }
        stopRatings();
        if (!newNames.isEmpty()) {
            ratingListener = reviews.observeRatingChanges(newNames.keySet(), this::onRatings);
        }
    }

    private void stopRatings() {
        if (ratingListener != null) {
            ratingListener.remove();
            ratingListener = null;
        }
    }

    /** @param changedAt when the rating of each spot last changed, in server time */
    private void onRatings(Map<String, Long> changedAt) {
        String owner = uid;
        if (owner == null) {
            return;
        }
        long newest = changedAt.isEmpty() ? 0 : Collections.max(changedAt.values());
        if (!seen.contains(owner)) {
            markSeen(owner, newest); // Reviews from before the alert are not news.
            return;
        }
        long since = Math.max(seen.getLong(owner, 0), handledUntil);
        List<Task<Void>> work = new ArrayList<>();
        for (Map.Entry<String, Long> change : changedAt.entrySet()) {
            if (change.getValue() > since) {
                work.add(reviews.loadReviews(change.getKey()).onSuccessTask(
                        items -> report(owner, change.getKey(), newOnes(items, owner, since))));
            }
        }
        if (work.isEmpty()) {
            return;
        }
        handledUntil = newest;
        Tasks.whenAll(work).addOnSuccessListener(ignored -> markSeen(owner, newest))
                .addOnFailureListener(e -> handledUntil = 0); // The next change tries again.
    }

    /** Does nothing if the alert was turned off or the user logged out meanwhile. */
    private void markSeen(String owner, long until) {
        if (owner.equals(uid) && until >= seen.getLong(owner, 0)) {
            seen.edit().putLong(owner, until).apply();
        }
    }

    /** An edited review keeps its creation time, so it is not reported again. */
    @NonNull
    @VisibleForTesting
    static List<ReviewItem> newOnes(@NonNull List<ReviewItem> items, @NonNull String owner,
            long since) {
        List<ReviewItem> found = new ArrayList<>();
        for (ReviewItem item : items) {
            if (createdAt(item) > since && !owner.equals(item.review.getAuthorId())) {
                found.add(item);
            }
        }
        return found;
    }

    private static long createdAt(ReviewItem item) {
        return item.review.getCreatedAt() == null ? 0
                : item.review.getCreatedAt().toDate().getTime();
    }

    private Task<Void> report(String owner, String spotKey, List<ReviewItem> items) {
        List<Task<Void>> work = new ArrayList<>();
        for (ReviewItem item : items) {
            String author = item.authorName == null
                    ? context.getString(R.string.review_unknown_author) : item.authorName;
            String message = context.getString(R.string.review_alert_message, author,
                    item.review.getRating());
            if (item.review.getComment() != null) {
                message += "\n" + item.review.getComment();
            }
            NotificationItem entry = new NotificationItem("review_" + spotKey + "_"
                    + item.review.getAuthorId() + "_" + createdAt(item),
                    NotificationItem.Type.NEW_REVIEW,
                    context.getString(R.string.review_alert_title, names.get(spotKey)), message,
                    spotKey);
            if (!owner.equals(uid)) {
                break;
            }
            work.add(notifications.addIfNew(owner, entry).onSuccessTask(isNew -> {
                if (isNew && owner.equals(uid)) {
                    show(entry);
                }
                return Tasks.forResult(null);
            }));
        }
        return Tasks.whenAll(work);
    }

    private void show(NotificationItem entry) {
        Notifier.show(context, Notifier.CHANNEL_REVIEWS, entry.getId(), entry.getTitle(),
                entry.getMessage(), new Intent()
                        .putExtra(Notifier.EXTRA_TYPE, entry.getType())
                        .putExtra(Notifier.EXTRA_ID, entry.getId())
                        .putExtra(Notifier.EXTRA_SPOT_KEY, entry.getSpotKey()));
    }
}
