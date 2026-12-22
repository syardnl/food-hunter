package com.example.myapplication.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.R;
import com.example.myapplication.data.Photo;
import com.example.myapplication.data.PhotoRepository;
import com.example.myapplication.model.SpotItem;

/** Shows stored photos, with the logo as long as there is none. */
public final class PhotoViews {

    private PhotoViews() {
    }

    /** Names the author of a Google photo, linked to their page, as Google requires. */
    public static void showCredit(@NonNull TextView view, @NonNull SpotItem spot,
            @Nullable Photo shown) {
        String author = shown == null ? null : spot.getPhotoAuthor();
        view.setVisibility(author == null ? View.GONE : View.VISIBLE);
        if (author == null) {
            return;
        }
        view.setText(view.getContext().getString(R.string.photo_credit, author));
        String link = spot.getPhotoAuthorUri();
        view.setOnClickListener(link == null ? null : v -> {
            try {
                v.getContext().startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(link)));
            } catch (ActivityNotFoundException e) {
                // No browser: the name is still shown.
            }
        });
        view.setClickable(link != null);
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
