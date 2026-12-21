package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** What saving a form does to the photo of a spot or review. */
public final class PhotoChange {

    public static final PhotoChange KEEP = new PhotoChange(null);
    public static final PhotoChange REMOVE = new PhotoChange(null);

    /** The new JPEG, or null for KEEP and REMOVE. */
    @Nullable
    final byte[] jpeg;

    private PhotoChange(@Nullable byte[] jpeg) {
        this.jpeg = jpeg;
    }

    @NonNull
    public static PhotoChange replaceWith(@NonNull byte[] jpeg) {
        return new PhotoChange(jpeg);
    }

    /** For saving an unfinished form. Empty for REMOVE, null for KEEP. */
    @Nullable
    public byte[] toSaved() {
        return this == REMOVE ? new byte[0] : jpeg;
    }

    @NonNull
    public static PhotoChange fromSaved(@Nullable byte[] saved) {
        return saved == null ? KEEP : saved.length == 0 ? REMOVE : replaceWith(saved);
    }

    boolean hasPhotoAfter(boolean hadPhoto) {
        return jpeg != null || (this == KEEP && hadPhoto);
    }
}
