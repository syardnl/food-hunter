package com.example.myapplication.ui;

import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.R;
import com.example.myapplication.data.Photo;
import com.example.myapplication.data.PhotoRepository;

/** Shows stored photos, with the logo as long as there is none. */
public final class PhotoViews {

    private PhotoViews() {
    }

    /** Safe for list rows: a photo that arrives after its row was reused is ignored. */
    public static void show(@NonNull ImageView view, @Nullable Photo photo,
            @NonNull PhotoRepository photos, int longSidePixels) {
        String tag = String.valueOf(photo);
        if (tag.equals(view.getTag())) {
            return;
        }
        view.setTag(tag);
        view.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        view.setImageResource(R.drawable.ic_logo);
        if (photo == null) {
            return;
        }
        photos.load(photo, longSidePixels).addOnSuccessListener(bitmap -> {
            if (tag.equals(view.getTag())) {
                view.setScaleType(ImageView.ScaleType.CENTER_CROP);
                view.setImageBitmap(bitmap);
            }
        }).addOnFailureListener(e -> {
            if (tag.equals(view.getTag())) {
                view.setTag(null); // Try again the next time the row or screen is shown.
            }
        });
    }
}
