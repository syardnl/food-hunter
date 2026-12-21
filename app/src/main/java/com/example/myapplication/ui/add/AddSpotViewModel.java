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
import com.example.myapplication.service.LocationFix;
import com.example.myapplication.service.LocationProvider;
import com.example.myapplication.viewmodel.PhotoDraft;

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

    /** Survives Android closing the app while the camera is open. */
    private static final String KEY_POSITION = "position";

    @NonNull
    public final PhotoDraft photo = new PhotoDraft();

    private final SavedStateHandle saved;
    private final LocationProvider locationProvider;
    private final MutableLiveData<Location> location = new MutableLiveData<>();

    public AddSpotViewModel(@NonNull Application application, @NonNull SavedStateHandle saved) {
        super(application);
        this.saved = saved;
        locationProvider = new LocationProvider(application);
        location.setValue(new Location(saved.get(KEY_POSITION), null, 0, false));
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
