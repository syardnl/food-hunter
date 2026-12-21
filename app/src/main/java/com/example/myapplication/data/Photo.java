package com.example.myapplication.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.Review;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotSource;
import com.example.myapplication.util.SpotKeys;

/** Which stored photo to show. A new version means the owner has replaced it. */
public final class Photo {

    @NonNull
    final String path;
    private final long version;

    private Photo(String path, long version) {
        this.path = path;
        this.version = version;
    }

    /** Returns null if the spot has no photo. Geoapify places never have one. */
    @Nullable
    public static Photo ofSpot(@NonNull SpotItem spot) {
        SpotKeys.Parsed key = SpotKeys.parse(spot.getSpotKey());
        return !spot.getHasPhoto() || key == null || key.getSource() != SpotSource.COMMUNITY
                ? null : new Photo(spotPath(key.getId()), spot.getPhotoVersion());
    }

    /** Returns null if the review has no photo. */
    @Nullable
    public static Photo ofReview(@NonNull String spotKey, @NonNull Review review) {
        return !review.getHasPhoto() ? null : new Photo(
                "spotMeta/" + spotKey + "/reviews/" + review.getAuthorId() + "/photos/main",
                review.getUpdatedAt() == null ? 0 : review.getUpdatedAt().toDate().getTime());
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
