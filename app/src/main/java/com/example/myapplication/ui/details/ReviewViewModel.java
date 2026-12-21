package com.example.myapplication.ui.details;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;

import com.example.myapplication.viewmodel.PhotoDraft;

/** What the review form knows besides its rating and text. */
public class ReviewViewModel extends ViewModel {

    @NonNull
    public final PhotoDraft photo = new PhotoDraft();
}
