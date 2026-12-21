package com.example.myapplication.ui.details;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myapplication.data.RewardRepository;
import com.google.firebase.firestore.ListenerRegistration;

/** Check-in at one spot. */
public class CheckInViewModel extends AndroidViewModel {

    private final RewardRepository rewards = new RewardRepository();
    private final MutableLiveData<Long> availableAt = new MutableLiveData<>(0L);
    @Nullable
    private ListenerRegistration listener;

    public CheckInViewModel(@NonNull Application application) {
        super(application);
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
