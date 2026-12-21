package com.example.myapplication.ui.notifications;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.myapplication.data.NotificationRepository;
import com.example.myapplication.model.NotificationItem;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

public class NotificationsViewModel extends ViewModel {

    private final NotificationRepository repository = new NotificationRepository();
    private final MutableLiveData<Exception> saveProblem = new MutableLiveData<>();
    private final MutableLiveData<List<NotificationItem>> history = new MutableLiveData<>();
    private final MutableLiveData<Exception> historyProblem = new MutableLiveData<>();
    @Nullable
    private ListenerRegistration listener;

    /** Set when a switch could not be saved. Null otherwise. */
    @NonNull
    public LiveData<Exception> getSaveProblem() {
        return saveProblem;
    }

    public void saveProblemShown() {
        saveProblem.setValue(null);
    }

    /** Newest first. Null until it has loaded. */
    @NonNull
    public LiveData<List<NotificationItem>> getHistory() {
        return history;
    }

    /** Null while the history can be read. */
    @NonNull
    public LiveData<Exception> getHistoryProblem() {
        return historyProblem;
    }

    public int unreadCount() {
        int unread = 0;
        if (history.getValue() != null) {
            for (NotificationItem item : history.getValue()) {
                unread += item.getReadAt() == null ? 1 : 0;
            }
        }
        return unread;
    }

    /** Call it every time a screen is shown. Tries again if there was a problem. */
    public void observeHistory(@NonNull String uid) {
        if (listener != null && historyProblem.getValue() == null) {
            return;
        }
        stop();
        historyProblem.setValue(null);
        listener = repository.observeNotifications(uid, items -> {
            historyProblem.setValue(null); // The connection may be back.
            history.setValue(items);
        }, historyProblem::setValue);
    }

    public void markRead(@NonNull String uid, @NonNull NotificationItem item) {
        if (item.getReadAt() == null) {
            repository.markRead(uid, item.getId());
        }
    }

    private void stop() {
        if (listener != null) {
            listener.remove();
            listener = null;
        }
    }

    @Override
    protected void onCleared() {
        stop();
    }

    /** The new value arrives through ProfileViewModel. */
    public void savePreference(@NonNull String uid, @NonNull String preference, boolean on) {
        repository.savePreference(uid, preference, on)
                .addOnFailureListener(saveProblem::setValue);
    }
}
