package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.Review;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.util.SpotKeys;

/** Which stored photo to show. A new version means the owner has replaced it. */
public final class Photo {

    /** The Firestore document, or Google's photo name for a Google place. */
    @NonNull
    final String path;
    private final long version;
    /** True if the photo comes from Google Places instead of Firestore. */
    final boolean fromGoogle;

    private Photo(String path, long version, boolean fromGoogle) {
        this.path = path;
        this.version = version;
        this.fromGoogle = fromGoogle;
    }

    /** Returns null if the spot has no photo. A user's own photo wins over Google's. */
    @Nullable
    public static Photo ofSpot(@NonNull SpotItem spot) {
        SpotKeys.Parsed key = SpotKeys.parse(spot.getSpotKey());
        if (key == null) {
            return null;
        }
        if (key.getSource() == SpotSource.COMMUNITY && spot.getHasPhoto()) {
            return new Photo(spotPath(key.getId()), spot.getPhotoVersion(), false);
        }
        String google = spot.getGooglePhotoName();
        return google == null ? null : new Photo(google, 0, true);
    }

    /** Returns null if the review has no photo. */
    @Nullable
    public static Photo ofReview(@NonNull String spotKey, @NonNull Review review) {
        return !review.getHasPhoto() ? null : new Photo(
                "spotMeta/" + spotKey + "/reviews/" + review.getAuthorId() + "/photos/main",
                review.getUpdatedAt() == null ? 0 : review.getUpdatedAt().toDate().getTime(),
                false);
    }

    @NonNull
    static String spotPath(@NonNull String spotId) {
        return "spots/" + spotId + "/photos/main";
    }

    /** Identifies the photo and its version. */
    @NonNull
    @Override
    public String toString() {
        return path + "@" + version;
    }
}
