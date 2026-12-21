package com.example.myapplication.ui.add;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;

import com.example.myapplication.viewmodel.PhotoDraft;

/** What the spot form knows besides its text fields. */
public class AddSpotViewModel extends AndroidViewModel {

    @NonNull
    public final PhotoDraft photo = new PhotoDraft();

    public AddSpotViewModel(@NonNull Application application) {
        super(application);
    }
}
