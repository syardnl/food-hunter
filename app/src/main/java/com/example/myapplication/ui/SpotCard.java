package com.example.myapplication.ui;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.R;
import com.example.myapplication.data.Photo;
import com.example.myapplication.data.PhotoRepository;
import com.example.myapplication.databinding.ItemSpotBinding;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.model.SpotSource;

import java.util.ArrayList;
import java.util.List;

/** Fills item_spot.xml, which Search and Favourites share. */
public final class SpotCard {

    private SpotCard() {
    }

    public static void show(@NonNull ItemSpotBinding binding, @NonNull SpotItem spot,
            @NonNull PhotoRepository photos) {
        Context context = binding.getRoot().getContext();
        String price = SpotText.hasPrice(spot) ? SpotText.price(context, spot) : null;
        String distance = SpotText.hasDistance(spot) ? SpotText.distance(context, spot) : null;
        String halal = SpotText.hasHalal(spot) ? SpotText.halal(context, spot) : null;
        int missingText = SpotText.missing(spot);
        String missing = missingText == 0 ? null : context.getString(missingText);
        String source = SpotText.source(context, spot);

        showPhoto(binding, Photo.ofSpot(spot), photos);
        binding.name.setText(spot.getName());
        showLine(binding.priceDistance, join(" · ", price, distance));
        showLine(binding.halal, halal);
        showLine(binding.missing, missing);
        binding.sourceRow.setVisibility(View.VISIBLE);
        binding.sourceMarker.setImageResource(spot.getSource() == SpotSource.COMMUNITY
                ? R.drawable.ic_marker_community : R.drawable.ic_marker_place);
        binding.sourceRating.setText(
                join(" · ", source, SpotText.rating(context, spot, false)));
        // The whole card is one sentence for TalkBack.
        binding.content.setContentDescription(join(", ", spot.getName(), price, distance,
                halal, missing, SpotText.rating(context, spot, true), source));
    }

    /** For a favourite that has no spot to show. */
    public static void showMessage(@NonNull ItemSpotBinding binding, @NonNull String title,
            @Nullable String details, @NonNull PhotoRepository photos) {
        showPhoto(binding, null, photos);
        binding.name.setText(title);
        showLine(binding.priceDistance, details);
        showLine(binding.halal, null);
        showLine(binding.missing, null);
        binding.sourceRow.setVisibility(View.GONE);
        binding.content.setContentDescription(
                details == null ? title : title + ". " + details);
    }

    private static void showPhoto(ItemSpotBinding binding, @Nullable Photo photo,
            PhotoRepository photos) {
        binding.thumbnail.setVisibility(photo == null ? View.GONE : View.VISIBLE);
        // Also without a photo, so that a late one of a reused row is ignored.
        PhotoViews.show(binding.thumbnail, photo, photos, binding.getRoot().getResources()
                .getDimensionPixelSize(R.dimen.spot_thumbnail_size));
    }

    private static void showLine(TextView view, @Nullable String text) {
        view.setText(text);
        view.setVisibility(text == null ? View.GONE : View.VISIBLE);
    }

    /** Leaves out what is null. Returns null if nothing is left. */
    @Nullable
    private static String join(String separator, String... parts) {
        List<String> known = new ArrayList<>();
        for (String part : parts) {
            if (part != null) {
                known.add(part);
            }
        }
        return known.isEmpty() ? null : TextUtils.join(separator, known);
    }
}
