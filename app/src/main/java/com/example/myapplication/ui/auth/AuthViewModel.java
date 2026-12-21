package com.example.myapplication.ui.auth;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myapplication.data.AuthError;
import com.example.myapplication.data.AuthRepository;
import com.example.myapplication.data.ResultCallback;

/** Runs one account request at a time and keeps it alive across rotation. */
public class AuthViewModel extends AndroidViewModel {

    public enum Status { IDLE, LOADING, SUCCESS, ERROR }

    public static final class State {

        public final Status status;
        /** Set only when status is ERROR. */
        @Nullable
        public final AuthError error;

        private State(Status status, @Nullable AuthError error) {
            this.status = status;
            this.error = error;
        }
    }

    private final AuthRepository repository;
    private final MutableLiveData<State> state =
            new MutableLiveData<>(new State(Status.IDLE, null));

    public AuthViewModel(@NonNull Application application) {
        super(application);
        repository = new AuthRepository(application);
    }

    @NonNull
    public LiveData<State> getState() {
        return state;
    }

    public void signIn(@NonNull String email, @NonNull String password) {
        if (start()) {
            repository.signInWithEmail(email, password, finish());
        }
    }

    public void signInWithGoogle(@NonNull String idToken) {
        if (start()) {
            repository.signInWithGoogle(idToken, finish());
        }
    }

    public void register(@NonNull String name, @NonNull String email, @NonNull String password) {
        if (start()) {
            repository.register(name, email, password, finish());
        }
    }

    public void sendPasswordReset(@NonNull String email) {
        if (start()) {
            repository.sendPasswordReset(email, finish());
        }
    }

    /** Stops an error from being shown again after rotation. */
    public void errorShown() {
        state.setValue(new State(Status.IDLE, null));
    }

    /** Returns false if a request is already running, so a double tap sends only one. */
    private boolean start() {
        State current = state.getValue();
        if (current != null && current.status == Status.LOADING) {
            return false;
        }
        state.setValue(new State(Status.LOADING, null));
        return true;
    }

    private <T> ResultCallback<T> finish() {
        return new ResultCallback<T>() {
            @Override
            public void onSuccess(T result) {
                state.setValue(new State(Status.SUCCESS, null));
            }

            @Override
            public void onError(@NonNull AuthError error) {
                state.setValue(new State(Status.ERROR, error));
            }
        };
    }
}
