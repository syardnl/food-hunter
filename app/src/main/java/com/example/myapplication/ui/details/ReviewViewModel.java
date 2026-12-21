package com.example.myapplication.ui.details;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.example.myapplication.data.Photo;
import com.example.myapplication.data.PhotoRepository;
import com.example.myapplication.data.ReviewRepository;
import com.example.myapplication.data.RewardRepository;
import com.example.myapplication.model.Review;
import com.example.myapplication.viewmodel.Outcome;
import com.example.myapplication.viewmodel.PhotoDraft;
import com.google.android.gms.tasks.Task;

/** Loads, saves and deletes the user's own review of one spot. */
public class ReviewViewModel extends ViewModel {

    /** What the form starts with. */
    public static final class Loaded {

        /** Null if the user has not reviewed the spot yet. */
        @Nullable
        public final Review review;
        @Nullable
        public final Exception problem;

        private Loaded(@Nullable Review review, @Nullable Exception problem) {
            this.review = review;
            this.problem = problem;
        }
    }

    private static final String KEY_FILLED = "filled";

    @NonNull
    public final PhotoDraft photo;

    private final SavedStateHandle saved;
    private final ReviewRepository reviews = new ReviewRepository();
    private final RewardRepository rewards = new RewardRepository();
    private final MutableLiveData<Loaded> loaded = new MutableLiveData<>();
    private final MutableLiveData<Outcome> outcome = new MutableLiveData<>();
    private boolean loading;
    private boolean deleting;
    @Nullable
    private RewardRepository.Result reward;

    public ReviewViewModel(@NonNull SavedStateHandle saved) {
        this.saved = saved;
        photo = new PhotoDraft(saved);
    }

    /** Null until the answer has arrived. */
    @NonNull
    public LiveData<Loaded> getLoaded() {
        return loaded;
    }

    /** Null while nothing is being saved or deleted. */
    @NonNull
    public LiveData<Outcome> getOutcome() {
        return outcome;
    }

    /** Null if the points could not be added. */
    @Nullable
    public RewardRepository.Result getReward() {
        return reward;
    }

    public void problemShown() {
        outcome.setValue(null);
    }

    /** True once, so that later changes by the user are not overwritten. */
    public boolean mustFillForm() {
        boolean first = !Boolean.TRUE.equals(saved.get(KEY_FILLED));
        saved.set(KEY_FILLED, true);
        return first;
    }

    public void load(@NonNull String spotKey, @NonNull String uid, int photoPixels) {
        if (loading || loaded.getValue() != null) {
            return;
        }
        loading = true;
        reviews.loadOwnReview(spotKey, uid).addOnSuccessListener(review -> {
            Photo savedPhoto = review == null ? null : Photo.ofReview(spotKey, review);
            if (savedPhoto != null) {
                new PhotoRepository().load(savedPhoto, photoPixels)
                        .addOnSuccessListener(photo::showSaved);
            }
            loaded.setValue(new Loaded(review, null));
        }).addOnFailureListener(e -> loaded.setValue(new Loaded(null, e)));
    }

    /** Does nothing while another attempt is running. */
    public void save(@NonNull String spotKey, @NonNull String uid, int rating,
            @Nullable String comment) {
        if (outcome.getValue() == null) {
            deleting = false;
            run(reviews.saveReview(spotKey, uid, rating, comment, photo.getChange())
                    .onSuccessTask(ignored -> reward(uid, spotKey)));
        }
    }

    /** Does nothing while another attempt is running. */
    public void delete(@NonNull String spotKey, @NonNull String uid) {
        if (outcome.getValue() == null) {
            deleting = true;
            run(reviews.deleteReview(spotKey, uid));
        }
    }

    /** True if the last attempt was to delete the review. */
    public boolean isDeleting() {
        return deleting;
    }

    /** The review is saved by now, so a failed reward is not a failed submission. */
    private Task<Void> reward(String uid, String spotKey) {
        return rewards.processReview(uid, spotKey).continueWith(task -> {
            reward = task.isSuccessful() ? task.getResult() : null;
            return null;
        });
    }

    private void run(Task<Void> attempt) {
        outcome.setValue(Outcome.WORKING);
        attempt.addOnSuccessListener(ignored -> outcome.setValue(Outcome.SUCCESS))
                .addOnFailureListener(e -> outcome.setValue(Outcome.failed(e)));
    }
}
