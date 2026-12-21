package com.example.myapplication.ui.favourites;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myapplication.data.FavouriteRepository;
import com.example.myapplication.data.SpotRepository;
import com.example.myapplication.data.SpotUnavailableException;
import com.example.myapplication.model.SpotItem;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Follows the user's saved keys and loads the spot behind each one. */
public class FavouritesViewModel extends AndroidViewModel {

    /** One saved spot. While it loads, both the spot and the problem are null. */
    public static final class Row {

        @NonNull
        public final String spotKey;
        @Nullable
        public final SpotItem spot;
        @Nullable
        public final Exception problem;

        private Row(@NonNull String spotKey, @Nullable SpotItem spot,
                @Nullable Exception problem) {
            this.spotKey = spotKey;
            this.spot = spot;
            this.problem = problem;
        }

        public boolean isGone() {
            return problem instanceof SpotUnavailableException;
        }
    }

    private final FavouriteRepository favourites = new FavouriteRepository();
    private final SpotRepository spots;
    private final MutableLiveData<List<Row>> rows = new MutableLiveData<>();
    private final MutableLiveData<Exception> problem = new MutableLiveData<>();
    private final Map<String, Row> loaded = new HashMap<>();
    private final Set<String> loading = new HashSet<>();
    private List<String> keys = Collections.emptyList();
    @Nullable
    private String uid;
    @Nullable
    private ListenerRegistration listener;

    public FavouritesViewModel(@NonNull Application application) {
        super(application);
        spots = new SpotRepository(application);
    }

    /** Null until the saved keys are known. */
    @NonNull
    public LiveData<List<Row>> getRows() {
        return rows;
    }

    /** Null while the list works. */
    @NonNull
    public LiveData<Exception> getProblem() {
        return problem;
    }

    /** Call it every time the screen is shown, so spots deleted meanwhile are noticed. */
    public void start(@NonNull String newUid) {
        for (String key : keys) {
            load(key);
        }
        if (listener != null && problem.getValue() == null) {
            return;
        }
        stop();
        uid = newUid;
        problem.setValue(null);
        listener = favourites.observeFavourites(newUid, newKeys -> {
            problem.setValue(null); // The connection may be back.
            keys = newKeys;
            for (String key : newKeys) {
                if (!loaded.containsKey(key)) {
                    load(key);
                }
            }
            publish();
        }, problem::setValue);
    }

    public void load(@NonNull String spotKey) {
        if (!loading.add(spotKey)) {
            return;
        }
        spots.loadByKey(spotKey).addOnCompleteListener(task -> {
            loading.remove(spotKey);
            loaded.put(spotKey, task.isSuccessful()
                    ? new Row(spotKey, task.getResult(), null)
                    : new Row(spotKey, null, task.getException()));
            publish();
        });
    }

    public void remove(@NonNull String spotKey) {
        if (uid != null) {
            loaded.remove(spotKey);
            favourites.removeFavourite(uid, spotKey);
        }
    }

    private void publish() {
        List<Row> list = new ArrayList<>();
        for (String key : keys) {
            Row row = loaded.get(key);
            list.add(row != null ? row : new Row(key, null, null));
        }
        rows.setValue(list);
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
