package com.example.myapplication.data;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

/**
 * Gives points and badges. The forms already call it after every successful save, but nothing is
 * awarded until step 14.8 fills in these methods. Screens may only show points that a Result
 * reports, never points that they expect.
 */
public class RewardRepository {

    public static final class Result {

        static final Result NOTHING = new Result(0);

        public final int pointsAwarded;

        Result(int pointsAwarded) {
            this.pointsAwarded = pointsAwarded;
        }
    }

    /** Step 14.4: +20 for a new spot, with the limits of step 10.8. */
    @NonNull
    public Task<Result> rewardNewSpot(@NonNull String spotId) {
        return Tasks.forResult(Result.NOTHING);
    }

    /** Step 14.5: +5 for the first review of a spot, and the check-in badge. */
    @NonNull
    public Task<Result> processReview(@NonNull String spotKey) {
        return Tasks.forResult(Result.NOTHING);
    }
}
