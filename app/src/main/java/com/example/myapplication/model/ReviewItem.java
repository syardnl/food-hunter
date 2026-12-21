package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** A review with the public name of its author. Never stored in Firestore. */
public final class ReviewItem {

    @NonNull
    public final Review review;
    /** Null if the author has no profile. */
    @Nullable
    public final String authorName;

    public ReviewItem(@NonNull Review review, @Nullable String authorName) {
        this.review = review;
        this.authorName = authorName;
    }
}
