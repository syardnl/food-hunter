package com.example.myapplication.ui.search;

import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.data.Photo;
import com.example.myapplication.data.PhotoRepository;
import com.example.myapplication.databinding.ItemSpotBinding;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.ui.PhotoViews;
import com.example.myapplication.ui.SpotText;

import java.util.function.Consumer;

/** Shows spots as cards. */
public class SpotAdapter extends ListAdapter<SpotItem, SpotAdapter.Holder> {

    static class Holder extends RecyclerView.ViewHolder {

        final ItemSpotBinding binding;

        Holder(ItemSpotBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    private final PhotoRepository photos = new PhotoRepository();
    private final Consumer<SpotItem> onClick;

    public SpotAdapter(@NonNull Consumer<SpotItem> onClick) {
        super(new DiffUtil.ItemCallback<SpotItem>() {
            @Override
            public boolean areItemsTheSame(@NonNull SpotItem a, @NonNull SpotItem b) {
                return a.getSpotKey().equals(b.getSpotKey());
            }

            @Override
            public boolean areContentsTheSame(@NonNull SpotItem a, @NonNull SpotItem b) {
                return false; // Showing a card again is cheap, comparing every field is not.
            }
        });
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemSpotBinding.inflate(LayoutInflater.from(parent.getContext()),
                parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        SpotItem spot = getItem(position);
        ItemSpotBinding binding = holder.binding;
        Context context = binding.getRoot().getContext();
        String price = SpotText.price(context, spot);
        String distance = SpotText.distance(context, spot);
        String halal = SpotText.halal(context, spot);
        String source = SpotText.source(context, spot);
        PhotoViews.show(binding.thumbnail, Photo.ofSpot(spot), photos,
                context.getResources().getDimensionPixelSize(R.dimen.spot_thumbnail_size));
        binding.name.setText(spot.getName());
        binding.priceDistance.setText(TextUtils.join(" · ", new String[]{price, distance}));
        binding.halal.setText(halal);
        binding.ratingSource.setText(TextUtils.join(" · ",
                new String[]{SpotText.rating(context, spot, false), source}));
        binding.getRoot().setContentDescription(TextUtils.join(", ", new String[]{
                spot.getName(), price, distance, halal,
                SpotText.rating(context, spot, true), source}));
        binding.getRoot().setOnClickListener(v -> onClick.accept(spot));
    }
}
