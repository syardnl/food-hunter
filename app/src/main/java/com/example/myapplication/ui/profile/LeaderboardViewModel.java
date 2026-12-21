package com.example.myapplication.ui.profile;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.example.myapplication.data.LeaderboardRepository;
import com.example.myapplication.model.LeaderboardEntry;
import com.example.myapplication.util.PeriodKeys;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

import java.util.Collections;
import java.util.List;

/** Loads one leaderboard at a time. */
public class LeaderboardViewModel extends ViewModel {

    /** In the order of the tabs. */
    public enum Period {
        WEEK, MONTH, ALL_TIME;

        private String key() {
            long now = System.currentTimeMillis();
            switch (this) {
                case WEEK:
                    return PeriodKeys.weekKey(now);
                case MONTH:
                    return PeriodKeys.monthKey(now);
                default:
                    return PeriodKeys.ALL_TIME;
            }
        }
    }

    public static final class State {

        public final boolean loading;
        @NonNull
        public final List<LeaderboardEntry> top;
        /** Null if the user has no points in this period. */
        @Nullable
        public final LeaderboardEntry own;
        @Nullable
        public final Exception problem;

        private State(boolean loading, List<LeaderboardEntry> top,
                @Nullable LeaderboardEntry own, @Nullable Exception problem) {
            this.loading = loading;
            this.top = top;
            this.own = own;
            this.problem = problem;
        }
    }

    private static final String KEY_TAB = "tab";

    private final LeaderboardRepository repository = new LeaderboardRepository();
    private final MutableLiveData<State> state = new MutableLiveData<>();
    private final SavedStateHandle saved;
    private Period period;
    /** Counts requests, so that a slow old tab cannot replace a newer one. */
    private int request;

    public LeaderboardViewModel(@NonNull SavedStateHandle saved) {
        this.saved = saved;
        Integer tab = saved.get(KEY_TAB);
        period = tab == null ? Period.WEEK : Period.values()[tab];
    }

    @NonNull
    public LiveData<State> getState() {
        return state;
    }

    @NonNull
    public Period getPeriod() {
        return period;
    }

    public void load(@NonNull Period newPeriod, @NonNull String uid) {
        period = newPeriod;
        saved.set(KEY_TAB, newPeriod.ordinal());
        int number = ++request;
        state.setValue(new State(true, Collections.emptyList(), null, null));
        String key = newPeriod.key();
        Task<List<LeaderboardEntry>> top = repository.loadTop(key);
        Task<LeaderboardEntry> own = repository.loadOwn(key, uid);
        Tasks.whenAll(top, own).addOnCompleteListener(both -> {
            if (number == request) {
                state.setValue(both.isSuccessful()
                        ? new State(false, top.getResult(), own.getResult(), null)
                        : new State(false, Collections.emptyList(), null,
                                top.isSuccessful() ? own.getException() : top.getException()));
            }
        });
    }
}
