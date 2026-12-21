package com.example.myapplication.ui.profile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.myapplication.data.RewardRepository;
import com.google.android.gms.tasks.Task;

/** Feeds and pets Si Nasi. The new stats arrive through ProfileViewModel. */
public class PetViewModel extends ViewModel {

    public static final class State {

        static final State IDLE = new State(false, false, null, null);

        public final boolean working;
        /** True for the snack, false for petting. */
        public final boolean snack;
        /** Set when the server has answered. A refusal says when to come back. */
        @Nullable
        public final RewardRepository.Result result;
        @Nullable
        public final Exception problem;

        private State(boolean working, boolean snack, @Nullable RewardRepository.Result result,
                @Nullable Exception problem) {
            this.working = working;
            this.snack = snack;
            this.result = result;
            this.problem = problem;
        }
    }

    private final RewardRepository rewards = new RewardRepository();
    private final MutableLiveData<State> state = new MutableLiveData<>(State.IDLE);

    @NonNull
    public LiveData<State> getState() {
        return state;
    }

    /** Call it when the answer is on the screen. */
    public void shown() {
        state.setValue(State.IDLE);
    }

    public void snack(@NonNull String uid) {
        if (!state.getValue().working) {
            run(true, rewards.dailySnack(uid));
        }
    }

    public void tap(@NonNull String uid) {
        if (!state.getValue().working) {
            run(false, rewards.petTap(uid));
        }
    }

    private void run(boolean snack, Task<RewardRepository.Result> attempt) {
        state.setValue(new State(true, snack, null, null));
        attempt.addOnSuccessListener(
                        result -> state.setValue(new State(false, snack, result, null)))
                .addOnFailureListener(
                        e -> state.setValue(new State(false, snack, null, e)));
    }
}
