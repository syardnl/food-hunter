package com.example.myapplication.ui.notifications;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.myapplication.data.NotificationRepository;

public class NotificationsViewModel extends ViewModel {

    private final NotificationRepository repository = new NotificationRepository();
    private final MutableLiveData<Exception> saveProblem = new MutableLiveData<>();

    /** Set when a switch could not be saved. Null otherwise. */
    @NonNull
    public LiveData<Exception> getSaveProblem() {
        return saveProblem;
    }

    public void saveProblemShown() {
        saveProblem.setValue(null);
    }

    /** The new value arrives through ProfileViewModel. */
    public void savePreference(@NonNull String uid, @NonNull String preference, boolean on) {
        repository.savePreference(uid, preference, on)
                .addOnFailureListener(saveProblem::setValue);
    }
}
