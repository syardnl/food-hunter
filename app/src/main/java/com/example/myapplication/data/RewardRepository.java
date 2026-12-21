package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.data.RewardPlan.Action;
import com.example.myapplication.data.RewardPlan.Write;
import com.example.myapplication.model.HunterProfile;
import com.example.myapplication.model.PetStage;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.util.PeriodKeys;
import com.example.myapplication.util.RankRules;
import com.example.myapplication.util.SpotKeys;
import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.GeoPoint;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Transaction;

import java.util.Collections;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * The only class that gives points, badges and pet stats. Every reward is one Firestore
 * transaction, checked by firestore.rules. There is no trusted server: see Limitations in the
 * README. Screens may only show what a Result reports.
 */
public class RewardRepository {

    public enum Refusal {
        /** Too early for the next check-in, snack or tap. Result.availableAt says when. */
        TOO_EARLY,
        /** This was rewarded before. */
        ALREADY_REWARDED,
        DAILY_SPOT_LIMIT,
        /** A spot with the same name and place was rewarded before. It may be deleted by now. */
        SAME_SPOT_REWARDED
    }

    public static final class Result {

        public final int pointsAwarded;
        public final int totalPoints;
        public final int streak;
        /** Set if this reward made Si Nasi evolve. */
        @Nullable
        public final PetStage evolvedTo;
        /** Null if everything that was asked for has happened. */
        @Nullable
        public final Refusal refusal;
        /** Epoch milliseconds, or 0. */
        public final long availableAt;

        private Result(int pointsAwarded, int totalPoints, int streak,
                @Nullable Refusal refusal, long availableAt) {
            this.pointsAwarded = pointsAwarded;
            this.totalPoints = totalPoints;
            this.streak = streak;
            this.refusal = refusal;
            this.availableAt = availableAt;
            evolvedTo = evolution(totalPoints - pointsAwarded, totalPoints);
        }

        /** Points never fall, so each stage is reached only once. */
        @Nullable
        static PetStage evolution(int pointsBefore, int pointsAfter) {
            PetStage stage = RankRules.petStageFor(pointsAfter);
            return stage == RankRules.petStageFor(pointsBefore) ? null : stage;
        }

        private static Result given(Action action, RewardPlan plan) {
            return new Result(action.points, plan.totalPoints, plan.streak, null, 0);
        }

        private static Result nothing(HunterProfile profile, @Nullable Refusal refusal,
                long availableAt) {
            return new Result(0, profile.getTotalPoints(), profile.getCurrentStreak(), refusal,
                    availableAt);
        }
    }

    public static final long CHECK_IN_COOLDOWN_MILLIS = TimeUnit.HOURS.toMillis(24);
    public static final long TAP_COOLDOWN_MILLIS = TimeUnit.MINUTES.toMillis(60);

    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    /**
     * +10 points. The caller has already checked the distance with CheckInRules.
     *
     * @param requestId the same for every attempt of one check-in, so a retry cannot count twice
     */
    @NonNull
    public Task<Result> checkIn(@NonNull String uid, @NonNull SpotItem spot,
            double distanceMetres, @NonNull String requestId) {
        String spotKey = spot.getSpotKey();
        String eventId = "checkin_" + uid + "_" + requestId;
        return run(transaction -> {
            long now = System.currentTimeMillis();
            HunterProfile profile = profile(transaction, uid);
            DocumentSnapshot last = get(transaction, RewardPlan.checkInPath(uid, spotKey));
            if (get(transaction, "pointEvents/" + eventId).exists()) {
                // An earlier attempt worked, but its answer never arrived.
                return new Result(Action.CHECK_IN.points, profile.getTotalPoints(),
                        profile.getCurrentStreak(), null, 0);
            }
            long availableAt = availableAt(last);
            if (now < availableAt) {
                return Result.nothing(profile, Refusal.TOO_EARLY, availableAt);
            }
            RewardPlan plan =
                    new RewardPlan(Action.CHECK_IN, uid, eventId, spotKey, profile, now);
            plan.addCheckIn(spot.getName(), distanceMetres);
            apply(transaction, plan.writes);
            return Result.given(Action.CHECK_IN, plan);
        }).addOnSuccessListener(result -> {
            if (result.pointsAwarded > 0) {
                addBadgeToExistingReview(uid, spotKey);
            }
        });
    }

    /** Reports when the next check-in at this spot is possible, or 0, now and after changes. */
    @NonNull
    public ListenerRegistration observeCheckInAvailableAt(@NonNull String uid,
            @NonNull String spotKey, @NonNull Consumer<Long> onChange) {
        return firestore.document(RewardPlan.checkInPath(uid, spotKey))
                .addSnapshotListener((document, problem) -> {
                    if (document != null) {
                        onChange.accept(availableAt(document));
                    }
                });
    }

    /** +20 points for a spot that the user has just added. */
    @NonNull
    public Task<Result> rewardNewSpot(@NonNull String uid, @NonNull String spotId) {
        String eventId = "spot_" + spotId;
        return run(transaction -> {
            long now = System.currentTimeMillis();
            HunterProfile profile = profile(transaction, uid);
            if (get(transaction, "pointEvents/" + eventId).exists()) {
                return Result.nothing(profile, Refusal.ALREADY_REWARDED, 0);
            }
            DocumentSnapshot spot = get(transaction, "spots/" + spotId);
            String name = spot.getString("name");
            GeoPoint place = spot.getGeoPoint("location");
            if (name == null || place == null) {
                throw notFound();
            }
            NewSpotLimits limits =
                    new NewSpotLimits(get(transaction, "spotRewards/" + uid).getData());
            if (limits.isSameSpot(name, place.getLatitude(), place.getLongitude())) {
                return Result.nothing(profile, Refusal.SAME_SPOT_REWARDED, 0);
            }
            if (limits.isDailyLimitReached(now)) {
                return Result.nothing(profile, Refusal.DAILY_SPOT_LIMIT, 0);
            }
            RewardPlan plan = new RewardPlan(Action.NEW_SPOT, uid, eventId,
                    SpotKeys.build(SpotSource.COMMUNITY, spotId), profile, now);
            plan.addSpotLimits(limits, name, place.getLatitude(), place.getLongitude());
            apply(transaction, plan.writes);
            return Result.given(Action.NEW_SPOT, plan);
        });
    }

    /**
     * +5 points for the user's first review of this spot, and the badge if they checked in there.
     * The reward event stays when the review is deleted, so a new review gives nothing.
     */
    @NonNull
    public Task<Result> processReview(@NonNull String uid, @NonNull String spotKey) {
        String eventId = "review_" + uid + "_" + spotKey;
        return run(transaction -> {
            HunterProfile profile = profile(transaction, uid);
            boolean rewarded = get(transaction, "pointEvents/" + eventId).exists();
            boolean checkedIn = get(transaction, RewardPlan.checkInPath(uid, spotKey)).exists();
            Write badge = RewardPlan.badge(spotKey, uid);
            boolean needsBadge = checkedIn && !Boolean.TRUE.equals(
                    get(transaction, badge.path).getBoolean("checkinBadge"));
            if (rewarded) {
                if (needsBadge) {
                    apply(transaction, Collections.singletonList(badge));
                }
                return Result.nothing(profile, Refusal.ALREADY_REWARDED, 0);
            }
            RewardPlan plan = new RewardPlan(Action.REVIEW, uid, eventId, spotKey, profile,
                    System.currentTimeMillis());
            if (needsBadge) {
                plan.addBadge();
            }
            apply(transaction, plan.writes);
            return Result.given(Action.REVIEW, plan);
        });
    }

    /** Once per Malaysian calendar day. No points. */
    @NonNull
    public Task<Result> dailySnack(@NonNull String uid) {
        return run(transaction -> {
            long now = System.currentTimeMillis();
            HunterProfile profile = profile(transaction, uid);
            if (PeriodKeys.localDate(now).equals(profile.getPet().getLastSnackDate())) {
                return Result.nothing(profile, Refusal.TOO_EARLY, PeriodKeys.nextMidnight(now));
            }
            apply(transaction,
                    Collections.singletonList(RewardPlan.snack(uid, profile, now)));
            return Result.nothing(profile, null, 0);
        });
    }

    /** Once per 60 minutes. No points. */
    @NonNull
    public Task<Result> petTap(@NonNull String uid) {
        return run(transaction -> {
            long now = System.currentTimeMillis();
            HunterProfile profile = profile(transaction, uid);
            long availableAt =
                    RewardPlan.millis(profile.getPet().getLastPetAt()) + TAP_COOLDOWN_MILLIS;
            if (now < availableAt) {
                return Result.nothing(profile, Refusal.TOO_EARLY, availableAt);
            }
            apply(transaction, Collections.singletonList(RewardPlan.tap(uid, profile, now)));
            return Result.nothing(profile, null, 0);
        });
    }

    /**
     * When two phones do the same at the same moment, the rules can refuse the slower one before
     * Firestore notices the conflict. Trying once more reads the new state and explains it.
     */
    private Task<Result> run(Transaction.Function<Result> reward) {
        return firestore.runTransaction(reward).continueWithTask(task ->
                isRefusedByRules(task.getException()) ? firestore.runTransaction(reward) : task);
    }

    /** True for a wrong phone clock too, because the rules use the server's time. */
    public static boolean isRefusedByRules(@Nullable Exception problem) {
        return problem instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) problem).getCode()
                == FirebaseFirestoreException.Code.PERMISSION_DENIED;
    }

    private void addBadgeToExistingReview(String uid, String spotKey) {
        Write badge = RewardPlan.badge(spotKey, uid);
        // Not important enough to report: saving the review again also adds the badge.
        firestore.document(badge.path).get().addOnSuccessListener(review -> {
            if (review.exists() && !Boolean.TRUE.equals(review.getBoolean("checkinBadge"))) {
                review.getReference().update(badge.fields);
            }
        });
    }

    private static long availableAt(DocumentSnapshot lastCheckIn) {
        return lastCheckIn.getTimestamp("lastCheckinAt") == null ? 0
                : RewardPlan.millis(lastCheckIn.getTimestamp("lastCheckinAt"))
                        + CHECK_IN_COOLDOWN_MILLIS;
    }

    private HunterProfile profile(Transaction transaction, String uid)
            throws FirebaseFirestoreException {
        HunterProfile profile = get(transaction, "users/" + uid).toObject(HunterProfile.class);
        if (profile == null || profile.getPet() == null) {
            throw notFound(); // Signing in again creates it.
        }
        return profile;
    }

    private DocumentSnapshot get(Transaction transaction, String path)
            throws FirebaseFirestoreException {
        return transaction.get(firestore.document(path));
    }

    private void apply(Transaction transaction, Iterable<Write> writes) {
        for (Write write : writes) {
            if (write.update) {
                transaction.update(firestore.document(write.path), write.fields);
            } else {
                transaction.set(firestore.document(write.path), write.fields);
            }
        }
    }

    private static FirebaseFirestoreException notFound() {
        return new FirebaseFirestoreException("Missing document",
                FirebaseFirestoreException.Code.NOT_FOUND);
    }
}
