package com.example.myapplication.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myapplication.model.SearchCentre;
import com.example.myapplication.service.LocationFix;

import org.maplibre.android.camera.CameraPosition;

/** Shared by Map and Search. Belongs to the activity, so it survives switching tabs. */
public class MapViewModel extends AndroidViewModel {

    public enum LocationStatus {
        LOCATING, PRECISE, APPROXIMATE, DENIED, DENIED_PERMANENTLY, OFF, NO_FIX
    }

    private final MutableLiveData<LocationStatus> locationStatus = new MutableLiveData<>();
    private final MutableLiveData<SearchCentre> centre = new MutableLiveData<>();

    /** Ask for permission at most once per session unless the user presses the button. */
    public boolean permissionAsked;
    /** Where the user left the map. Null until the map has been shown. */
    public CameraPosition camera;

    public MapViewModel(@NonNull Application application) {
        super(application);
    }

    @NonNull
    public LiveData<LocationStatus> getLocationStatus() {
        return locationStatus;
    }

    @NonNull
    public LiveData<SearchCentre> getCentre() {
        return centre;
    }

    public void onLocating() {
        locationStatus.setValue(LocationStatus.LOCATING);
    }

    /** @param replacePin true if the user asked to go back to their own position */
    public void onFix(@NonNull LocationFix fix, boolean precise, boolean replacePin) {
        locationStatus.setValue(precise ? LocationStatus.PRECISE : LocationStatus.APPROXIMATE);
        SearchCentre current = centre.getValue();
        if (current == null || current.kind != SearchCentre.Kind.PIN || replacePin) {
            setCentre(new SearchCentre(fix.latitude, fix.longitude, SearchCentre.Kind.GPS));
        }
    }

    public void onLocationProblem(@NonNull LocationStatus status) {
        locationStatus.setValue(status);
        if (centre.getValue() == null) {
            setCentre(SearchCentre.CAMPUS);
        }
    }

    public void usePin(double latitude, double longitude) {
        setCentre(new SearchCentre(latitude, longitude, SearchCentre.Kind.PIN));
    }

    private void setCentre(@NonNull SearchCentre newCentre) {
        centre.setValue(newCentre);
    }
}
