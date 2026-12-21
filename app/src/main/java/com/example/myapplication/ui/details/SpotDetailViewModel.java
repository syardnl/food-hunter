package com.example.myapplication.ui.details;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myapplication.data.FavouriteRepository;
import com.example.myapplication.data.ReviewRepository;
import com.example.myapplication.data.SpotRepository;
import com.example.myapplication.data.SpotUnavailableException;
import com.example.myapplication.model.ReviewItem;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.util.SpotKeys;
import com.example.myapplication.viewmodel.Outcome;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Collections;
import java.util.List;

/** Loads one spot by its canonical key. */
public class SpotDetailViewModel extends AndroidViewModel {

    public static final class State {

        public final boolean loading;
        /** Kept while loading again. */
        @Nullable
        public final SpotItem spot;
        /** Why there is no spot. */
        @Nullable
        public final Exception problem;

        private State(boolean loading, @Nullable SpotItem spot, @Nullable Exception problem) {
            this.loading = loading;
            this.spot = spot;
            this.problem = problem;
        }

        public boolean isUnavailable() {
            return problem instanceof SpotUnavailableException;
        }
    }

    public static final class Reviews {

        @NonNull
        public final List<ReviewItem> items;
        @Nullable
        public final Exception problem;

        private Reviews(List<ReviewItem> items, @Nullable Exception problem) {
            this.items = items;
            this.problem = problem;
        }
    }

    private final SpotRepository spots;
    private final ReviewRepository reviewRepository = new ReviewRepository();
    private final MutableLiveData<Reviews> reviews = new MutableLiveData<>();
    private final FavouriteRepository favourites = new FavouriteRepository();
    private final MutableLiveData<Boolean> favourite = new MutableLiveData<>();
    private final MutableLiveData<Exception> favouriteProblem = new MutableLiveData<>();
    @Nullable
    private ListenerRegistration favouriteListener;
    private final MutableLiveData<Outcome> deletion = new MutableLiveData<>();
    private final MutableLiveData<State> state =
            new MutableLiveData<>(new State(false, null, null));

    public SpotDetailViewModel(@NonNull Application application) {
        super(application);
        spots = new SpotRepository(application);
    }

    @NonNull
    public LiveData<State> getState() {
        return state;
    }

    /** Null until it is known, and for guests. */
    @NonNull
    public LiveData<Boolean> getFavourite() {
        return favourite;
    }

    /** Set when a favourite could not be saved or removed. */
    @NonNull
    public LiveData<Exception> getFavouriteProblem() {
        return favouriteProblem;
    }

    public void favouriteProblemShown() {
        favouriteProblem.setValue(null);
    }

    /** Call it every time the screen is shown: a guest may have signed in meanwhile. */
    public void observeFavourite(@NonNull String spotKey, @Nullable String uid) {
        stopObservingFavourite();
        favourite.setValue(null);
        if (uid != null) {
            favouriteListener =
                    favourites.observeIsFavourite(uid, spotKey, favourite::setValue);
        }
    }

    public void setFavourite(@NonNull String spotKey, @NonNull String uid, boolean save) {
        (save ? favourites.addFavourite(uid, spotKey) : favourites.removeFavourite(uid, spotKey))
                .addOnFailureListener(favouriteProblem::setValue);
    }

    private void stopObservingFavourite() {
        if (favouriteListener != null) {
            favouriteListener.remove();
            favouriteListener = null;
        }
    }

    @Override
    protected void onCleared() {
        stopObservingFavourite();
    }

    /** Null until the first answer. */
    @NonNull
    public LiveData<Reviews> getReviews() {
        return reviews;
    }

    public void loadReviews(@NonNull String spotKey) {
        reviewRepository.loadReviews(spotKey)
                .addOnSuccessListener(items -> reviews.setValue(new Reviews(items, null)))
                .addOnFailureListener(e -> reviews.setValue(
                        new Reviews(Collections.emptyList(), e)));
    }

    /** Null while nothing has been tried. */
    @NonNull
    public LiveData<Outcome> getDeletion() {
        return deletion;
    }

    public void deletionProblemShown() {
        deletion.setValue(null);
    }

    public void delete(@NonNull String spotKey, @NonNull String uid) {
        if (deletion.getValue() != null) {
            return;
        }
        deletion.setValue(Outcome.WORKING);
        spots.deleteSpot(SpotKeys.parse(spotKey).getId(), uid)
                .addOnSuccessListener(ignored -> deletion.setValue(Outcome.SUCCESS))
                .addOnFailureListener(e -> deletion.setValue(Outcome.failed(e)));
    }

    /** Also call this when the screen is shown again, because an edit may have changed it. */
    public void load(@Nullable String spotKey) {
        if (state.getValue().loading) {
            return;
        }
        state.setValue(new State(true, state.getValue().spot, null));
        spots.loadByKey(spotKey)
                .addOnSuccessListener(spot -> {
                    state.setValue(new State(false, spot, null));
                    loadReviews(spot.getSpotKey());
                })
                .addOnFailureListener(e -> state.setValue(new State(false, null, e)));
    }
}
