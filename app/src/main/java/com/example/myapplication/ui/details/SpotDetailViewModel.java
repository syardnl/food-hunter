package com.example.myapplication.ui.details;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myapplication.data.SpotRepository;
import com.example.myapplication.data.SpotUnavailableException;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.util.SpotKeys;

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

    private final SpotRepository spots;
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

    /** One attempt to change something. Null while nothing has been tried. */
    public static final class Outcome {

        public final boolean working;
        /** Null if it worked, or if it is still working. */
        @Nullable
        public final Exception problem;

        private Outcome(boolean working, @Nullable Exception problem) {
            this.working = working;
            this.problem = problem;
        }
    }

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
        deletion.setValue(new Outcome(true, null));
        spots.deleteSpot(SpotKeys.parse(spotKey).getId(), uid)
                .addOnSuccessListener(ignored -> deletion.setValue(new Outcome(false, null)))
                .addOnFailureListener(e -> deletion.setValue(new Outcome(false, e)));
    }

    /** Also call this when the screen is shown again, because an edit may have changed it. */
    public void load(@Nullable String spotKey) {
        if (state.getValue().loading) {
            return;
        }
        state.setValue(new State(true, state.getValue().spot, null));
        spots.loadByKey(spotKey)
                .addOnSuccessListener(spot -> state.setValue(new State(false, spot, null)))
                .addOnFailureListener(e -> state.setValue(new State(false, null, e)));
    }
}
