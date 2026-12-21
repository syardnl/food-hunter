package com.example.myapplication.ui.add;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import com.example.myapplication.R;
import com.example.myapplication.data.RewardRepository;
import com.example.myapplication.data.SpotRepository;
import com.example.myapplication.model.SpotDraft;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.service.LocationFix;
import com.example.myapplication.service.LocationProvider;
import com.example.myapplication.util.SpotKeys;
import com.example.myapplication.viewmodel.PhotoDraft;
import com.google.android.gms.tasks.Task;

/** What the spot form knows besides its text fields. */
public class AddSpotViewModel extends AndroidViewModel {

    public static final class Location {

        /** Latitude and longitude, or null if none was chosen. */
        @Nullable
        public final double[] position;
        /** Null if the user picked it on the map. */
        @Nullable
        public final Float accuracyMetres;
        /** 0 if there is nothing to say. */
        @StringRes
        public final int message;
        public final boolean searching;

        private Location(@Nullable double[] position, @Nullable Float accuracyMetres,
                @StringRes int message, boolean searching) {
            this.position = position;
            this.accuracyMetres = accuracyMetres;
            this.message = message;
            this.searching = searching;
        }
    }

    public static final class Submission {

        static final Submission IDLE = new Submission(false, null, 0, null);

        public final boolean working;
        /** Set once the spot is saved. */
        @Nullable
        public final String savedKey;
        public final int pointsAwarded;
        @Nullable
        public final Exception problem;

        private Submission(boolean working, @Nullable String savedKey, int pointsAwarded,
                @Nullable Exception problem) {
            this.working = working;
            this.savedKey = savedKey;
            this.pointsAwarded = pointsAwarded;
            this.problem = problem;
        }
    }

    private static final String KEY_SPOT_ID = "spotId";
    /** Survives Android closing the app while the camera is open. */
    private static final String KEY_POSITION = "position";

    @NonNull
    public final PhotoDraft photo = new PhotoDraft();

    private final SpotRepository spots;
    private final RewardRepository rewards = new RewardRepository();
    private final MutableLiveData<Submission> submission =
            new MutableLiveData<>(Submission.IDLE);
    private final SavedStateHandle saved;
    private final LocationProvider locationProvider;
    private final MutableLiveData<Location> location = new MutableLiveData<>();

    public AddSpotViewModel(@NonNull Application application, @NonNull SavedStateHandle saved) {
        super(application);
        this.saved = saved;
        spots = new SpotRepository(application);
        locationProvider = new LocationProvider(application);
        location.setValue(new Location(saved.get(KEY_POSITION), null, 0, false));
    }

    @NonNull
    public LiveData<Submission> getSubmission() {
        return submission;
    }

    public void problemShown() {
        submission.setValue(Submission.IDLE);
    }

    /** Does nothing while a submission is running, so quick taps save only once. */
    public void save(@NonNull SpotDraft draft, @NonNull String uid) {
        if (submission.getValue().working) {
            return;
        }
        submission.setValue(new Submission(true, null, 0, null));
        String id = spotId();
        spots.saveSpot(id, uid, draft, photo.getChange())
                .onSuccessTask(ignored -> reward(id))
                .addOnSuccessListener(points -> submission.setValue(new Submission(false,
                        SpotKeys.build(SpotSource.COMMUNITY, id), points, null)))
                .addOnFailureListener(e ->
                        submission.setValue(new Submission(false, null, 0, e)));
    }

    /** The spot is saved by now, so a failed reward is not a failed submission. */
    private Task<Integer> reward(String id) {
        return rewards.rewardNewSpot(id).continueWith(
                task -> task.isSuccessful() ? task.getResult().pointsAwarded : 0);
    }

    private String spotId() {
        String id = saved.get(KEY_SPOT_ID);
        if (id == null) {
            id = spots.newSpotId();
            saved.set(KEY_SPOT_ID, id);
        }
        return id;
    }

    @NonNull
    public LiveData<Location> getLocation() {
        return location;
    }

    public void setLocation(double latitude, double longitude, @Nullable Float accuracyMetres) {
        double[] position = {latitude, longitude};
        saved.set(KEY_POSITION, position);
        location.setValue(new Location(position, accuracyMetres, 0, false));
    }

    /** Needs the location permission. */
    public void useCurrentLocation() {
        if (location.getValue().searching) {
            return;
        }
        Location before = location.getValue();
        location.setValue(new Location(before.position, before.accuracyMetres,
                R.string.location_locating, true));
        locationProvider.getFreshFix(new LocationProvider.FixCallback() {
            @Override
            public void onFix(@NonNull LocationFix fix) {
                // A place picked on the map meanwhile wins.
                if (location.getValue().searching) {
                    setLocation(fix.latitude, fix.longitude, fix.accuracyMetres);
                }
            }

            @Override
            public void onProblem(@NonNull LocationProvider.Problem problem) {
                if (location.getValue().searching) {
                    showLocationProblem(message(problem));
                }
            }
        });
    }

    /** Keeps a location that was chosen before. */
    public void showLocationProblem(@StringRes int message) {
        Location before = location.getValue();
        location.setValue(new Location(before.position, before.accuracyMetres, message, false));
    }

    @StringRes
    private static int message(LocationProvider.Problem problem) {
        switch (problem) {
            case NO_PERMISSION:
                return R.string.location_denied;
            case LOCATION_OFF:
                return R.string.location_off;
            default:
                return R.string.location_no_fix;
        }
    }
}
