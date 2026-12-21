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
import com.example.myapplication.data.Photo;
import com.example.myapplication.data.PhotoRepository;
import com.example.myapplication.data.RewardRepository;
import com.example.myapplication.data.SpotRepository;
import com.example.myapplication.data.SpotUnavailableException;
import com.example.myapplication.model.SpotDraft;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.service.LocationFix;
import com.example.myapplication.service.LocationProvider;
import com.example.myapplication.util.SpotKeys;
import com.example.myapplication.viewmodel.PhotoDraft;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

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

        static final Submission IDLE = new Submission(false, null, null, null, null);

        public final boolean working;
        /** Set once the spot is saved. */
        @Nullable
        public final String savedKey;
        /** Null if nothing was rewarded because of a problem, or when editing. */
        @Nullable
        public final RewardRepository.Result reward;
        @Nullable
        public final Exception problem;
        /** Nothing was saved, because this similar spot exists nearby. */
        @Nullable
        public final String duplicateName;

        private Submission(boolean working, @Nullable String savedKey,
                @Nullable RewardRepository.Result reward, @Nullable Exception problem,
                @Nullable String duplicateName) {
            this.duplicateName = duplicateName;
            this.working = working;
            this.savedKey = savedKey;
            this.reward = reward;
            this.problem = problem;
        }
    }

    private static final String KEY_FILLED = "filled";
    private static final String KEY_SPOT_ID = "spotId";
    /** Survives Android closing the app while the camera is open. */
    private static final String KEY_POSITION = "position";

    @NonNull
    public final PhotoDraft photo;

    private final SpotRepository spots;
    private final RewardRepository rewards = new RewardRepository();
    private final MutableLiveData<Submission> submission =
            new MutableLiveData<>(Submission.IDLE);
    private final MutableLiveData<SpotItem> original = new MutableLiveData<>();
    private final MutableLiveData<Exception> loadFailed = new MutableLiveData<>();
    private final SavedStateHandle saved;
    private final LocationProvider locationProvider;
    private final MutableLiveData<Location> location = new MutableLiveData<>();
    private boolean editing;

    public AddSpotViewModel(@NonNull Application application, @NonNull SavedStateHandle saved) {
        super(application);
        this.saved = saved;
        photo = new PhotoDraft(saved);
        spots = new SpotRepository(application);
        locationProvider = new LocationProvider(application);
        location.setValue(new Location(saved.get(KEY_POSITION), null, 0, false));
    }

    @NonNull
    public LiveData<Submission> getSubmission() {
        return submission;
    }

    public void messageShown() {
        submission.setValue(Submission.IDLE);
    }

    /** Null when adding a new spot. Otherwise null only until the spot has loaded. */
    @NonNull
    public LiveData<SpotItem> getOriginal() {
        return original;
    }

    public boolean isEditing() {
        return editing;
    }

    /** True once, so that later changes by the user are not overwritten. */
    public boolean mustFillForm() {
        boolean first = !Boolean.TRUE.equals(saved.get(KEY_FILLED));
        saved.set(KEY_FILLED, true);
        return first;
    }

    /** Loads the spot to edit. Problems are reported as a failed submission. */
    public void edit(@NonNull String spotKey, @Nullable String uid, int photoPixels) {
        if (editing) {
            return;
        }
        editing = true;
        spots.loadByKey(spotKey).addOnSuccessListener(spot -> {
            if (!spot.isOwnedBy(uid)) {
                loadFailed.setValue(new SpotUnavailableException());
                return;
            }
            saved.set(KEY_SPOT_ID, SpotKeys.parse(spotKey).getId());
            if (location.getValue().position == null) {
                setLocation(spot.getLatitude(), spot.getLongitude(), null);
            }
            Photo savedPhoto = Photo.ofSpot(spot);
            if (savedPhoto != null) {
                new PhotoRepository().load(savedPhoto, photoPixels)
                        .addOnSuccessListener(photo::showSaved);
            }
            original.setValue(spot);
        }).addOnFailureListener(loadFailed::setValue);
    }

    /** Set if the spot to edit could not be loaded. */
    @NonNull
    public LiveData<Exception> getLoadFailed() {
        return loadFailed;
    }

    /**
     * Does nothing while a submission is running, so quick taps save only once.
     *
     * @param allowDuplicate true if the user has already seen the warning
     */
    public void save(@NonNull SpotDraft draft, @NonNull String uid, boolean allowDuplicate) {
        if (submission.getValue().working) {
            return;
        }
        submission.setValue(new Submission(true, null, null, null, null));
        String id = spotId();
        if (editing || allowDuplicate) {
            write(id, draft, uid);
            return;
        }
        spots.findSimilarSpot(id, draft).addOnSuccessListener(similar -> {
            if (similar == null) {
                write(id, draft, uid);
            } else {
                submission.setValue(new Submission(false, null, null, null, similar));
            }
        });
    }

    private void write(String id, SpotDraft draft, String uid) {
        spots.saveSpot(id, uid, draft, photo.getChange())
                // Editing never awards points.
                .onSuccessTask(ignored -> editing
                        ? Tasks.<RewardRepository.Result>forResult(null) : reward(uid, id))
                .addOnSuccessListener(reward -> submission.setValue(new Submission(false,
                        SpotKeys.build(SpotSource.COMMUNITY, id), reward, null, null)))
                .addOnFailureListener(e ->
                        submission.setValue(new Submission(false, null, null, e, null)));
    }

    /** The spot is saved by now, so a failed reward is not a failed submission. */
    private Task<RewardRepository.Result> reward(String uid, String id) {
        return rewards.rewardNewSpot(uid, id).continueWith(
                task -> task.isSuccessful() ? task.getResult() : null);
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
