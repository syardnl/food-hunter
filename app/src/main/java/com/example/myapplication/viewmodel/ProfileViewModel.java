package com.example.myapplication.viewmodel;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.data.ProfileRepository;
import com.example.myapplication.model.HunterProfile;
import com.google.firebase.firestore.ListenerRegistration;

/** The signed-in user's own profile, always up to date. */
public class ProfileViewModel extends ViewModel {

    private final ProfileRepository repository = new ProfileRepository();
    private final MutableLiveData<HunterProfile> profile = new MutableLiveData<>();
    private final MutableLiveData<Exception> problem = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loggedOut = new MutableLiveData<>();
    @Nullable
    private ListenerRegistration listener;

    /** Null until it has loaded. */
    @NonNull
    public LiveData<HunterProfile> getProfile() {
        return profile;
    }

    /** Null while the profile can be read. */
    @NonNull
    public LiveData<Exception> getProblem() {
        return problem;
    }

    /** Call it every time a screen is shown. Tries again if there was a problem. */
    public void observe(@NonNull String uid) {
        if (loggedOut.getValue() != null || listener != null && problem.getValue() == null) {
            return;
        }
        stop();
        problem.setValue(null);
        listener = repository.observeProfile(uid, newProfile -> {
            problem.setValue(null); // The connection may be back.
            profile.setValue(newProfile);
        }, problem::setValue);
    }

    /** Null at first, false while logging out, true when it is done. */
    @NonNull
    public LiveData<Boolean> getLoggedOut() {
        return loggedOut;
    }

    public void logOut(@NonNull AuthRepository auth) {
        if (loggedOut.getValue() == null) {
            loggedOut.setValue(false);
            stop();
            auth.logOut().addOnCompleteListener(ignored -> loggedOut.setValue(true));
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
}
