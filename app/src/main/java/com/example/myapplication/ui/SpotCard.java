package com.example.myapplication.ui;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.R;
import com.example.myapplication.data.Photo;
import com.example.myapplication.data.PhotoRepository;
import com.example.myapplication.databinding.ItemSpotBinding;
import com.example.myapplication.model.SpotItem;

/** Fills item_spot.xml, which Search and Favourites share. */
public final class SpotCard {

    private SpotCard() {
    }

    public static void show(@NonNull ItemSpotBinding binding, @NonNull SpotItem spot,
            @NonNull PhotoRepository photos) {
        Context context = binding.getRoot().getContext();
        String price = SpotText.price(context, spot);
        String distance = SpotText.distance(context, spot);
        String halal = SpotText.halal(context, spot);
        String source = SpotText.source(context, spot);
        PhotoViews.show(binding.thumbnail, Photo.ofSpot(spot), photos,
                context.getResources().getDimensionPixelSize(R.dimen.spot_thumbnail_size));
        binding.name.setText(spot.getName());
        showLines(binding, TextUtils.join(" · ", new String[]{price, distance}), halal,
                TextUtils.join(" · ",
                        new String[]{SpotText.rating(context, spot, false), source}));
        // The whole card is one sentence for TalkBack.
        binding.content.setContentDescription(TextUtils.join(", ", new String[]{
                spot.getName(), price, distance, halal,
                SpotText.rating(context, spot, true), source}));
    }

    /** For a favourite that has no spot to show. */
    public static void showMessage(@NonNull ItemSpotBinding binding, @NonNull String title,
            @Nullable String details, @NonNull PhotoRepository photos) {
        PhotoViews.show(binding.thumbnail, null, photos, 1);
        binding.name.setText(title);
        showLines(binding, details, null, null);
        binding.content.setContentDescription(
                details == null ? title : title + ". " + details);
    }

    private static void showLines(ItemSpotBinding binding, @Nullable String first,
            @Nullable String second, @Nullable String third) {
        binding.priceDistance.setText(first);
        binding.priceDistance.setVisibility(first == null ? View.GONE : View.VISIBLE);
        binding.halal.setText(second);
        binding.halal.setVisibility(second == null ? View.GONE : View.VISIBLE);
        binding.ratingSource.setText(third);
        binding.ratingSource.setVisibility(third == null ? View.GONE : View.VISIBLE);
    }
}
