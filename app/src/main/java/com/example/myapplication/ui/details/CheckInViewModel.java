package com.example.myapplication.ui.details;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myapplication.data.RewardRepository;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.service.LocationFix;
import com.example.myapplication.service.LocationProvider;
import com.example.myapplication.util.CheckInRules;
import com.example.myapplication.util.DistanceUtils;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.UUID;

/** Check-in at one spot. */
public class CheckInViewModel extends AndroidViewModel {

    /** What happens after the button was pressed. */
    public static final class State {

        static final State IDLE = new State(false, null, null);

        public final boolean working;
        /** Set if there was a reward, or if the cooldown is not over yet. */
        @Nullable
        public final RewardRepository.Result result;
        @Nullable
        public final Problem problem;

        private State(boolean working, @Nullable RewardRepository.Result result,
                @Nullable Problem problem) {
            this.working = working;
            this.result = result;
            this.problem = problem;
        }
    }

    /** Why the check-in did not happen. Exactly one of the three is set. */
    public static final class Problem {

        @Nullable
        public final LocationProvider.Problem location;
        /** The measured position is not good enough, or not near enough. */
        @Nullable
        public final CheckInRules.Answer position;
        @Nullable
        public final Exception saving;
        public final double distanceMetres;
        public final float accuracyMetres;

        private Problem(@Nullable LocationProvider.Problem location,
                @Nullable CheckInRules.Answer position, @Nullable Exception saving,
                double distanceMetres, float accuracyMetres) {
            this.location = location;
            this.position = position;
            this.saving = saving;
            this.distanceMetres = distanceMetres;
            this.accuracyMetres = accuracyMetres;
        }
    }

    private final LocationProvider locationProvider;
    private final MutableLiveData<State> state = new MutableLiveData<>(State.IDLE);
    /** Kept until an answer arrives, so trying again after a lost answer cannot count twice. */
    @Nullable
    private String requestId;
    private final RewardRepository rewards = new RewardRepository();
    private final MutableLiveData<Long> availableAt = new MutableLiveData<>(0L);
    @Nullable
    private ListenerRegistration listener;

    public CheckInViewModel(@NonNull Application application) {
        super(application);
        locationProvider = new LocationProvider(application);
    }

    /** Epoch milliseconds of the next possible check-in. 0 or a past time means now. */
    @NonNull
    public LiveData<Long> getAvailableAt() {
        return availableAt;
    }

    /** Call it every time the screen is shown: a guest may have signed in meanwhile. */
    public void observeCooldown(@NonNull String spotKey, @Nullable String uid) {
        stopObserving();
        availableAt.setValue(0L);
        if (uid != null) {
            listener = rewards.observeCheckInAvailableAt(uid, spotKey, availableAt::setValue);
        }
    }

    @NonNull
    public LiveData<State> getState() {
        return state;
    }

    /** Call it when the result or problem is on the screen. */
    public void shown() {
        state.setValue(State.IDLE);
    }

    /** Measures the position first. Does nothing while another attempt is running. */
    public void checkIn(@NonNull String uid, @NonNull SpotItem spot) {
        if (state.getValue().working) {
            return;
        }
        state.setValue(new State(true, null, null));
        locationProvider.getFreshFix(new LocationProvider.FixCallback() {
            @Override
            public void onFix(@NonNull LocationFix fix) {
                double distance = DistanceUtils.distanceMetres(fix.latitude, fix.longitude,
                        spot.getLatitude(), spot.getLongitude());
                CheckInRules.Answer answer =
                        CheckInRules.check(distance, fix.accuracyMetres, fix.ageMillis());
                if (answer == CheckInRules.Answer.OK) {
                    save(uid, spot, distance);
                } else {
                    fail(new Problem(null, answer, null, distance, fix.accuracyMetres));
                }
            }

            @Override
            public void onProblem(@NonNull LocationProvider.Problem problem) {
                fail(new Problem(problem, null, null, 0, 0));
            }
        });
    }

    private void save(String uid, SpotItem spot, double distance) {
        if (requestId == null) {
            requestId = UUID.randomUUID().toString();
        }
        rewards.checkIn(uid, spot, distance, requestId)
                .addOnSuccessListener(result -> {
                    requestId = null;
                    state.setValue(new State(false, result, null));
                })
                .addOnFailureListener(e -> fail(new Problem(null, null, e, 0, 0)));
    }

    private void fail(Problem problem) {
        state.setValue(new State(false, null, problem));
    }

    private void stopObserving() {
        if (listener != null) {
            listener.remove();
            listener = null;
        }
    }

    @Override
    protected void onCleared() {
        stopObserving();
    }
}
