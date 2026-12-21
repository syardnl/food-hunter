package com.example.myapplication.ui.favourites;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.data.PhotoRepository;
import com.example.myapplication.databinding.ItemSpotBinding;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.ui.ErrorText;
import com.example.myapplication.ui.SpotCard;

import java.util.function.UnaryOperator;

class FavouriteAdapter extends ListAdapter<FavouritesViewModel.Row, FavouriteAdapter.Holder> {

    interface Listener {

        void onOpen(@NonNull String spotKey);

        void onRetry(@NonNull String spotKey);

        void onRemove(@NonNull String spotKey);
    }

    static class Holder extends RecyclerView.ViewHolder {

        final ItemSpotBinding binding;

        Holder(ItemSpotBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }

    private final PhotoRepository photos = new PhotoRepository();
    private final UnaryOperator<SpotItem> addDistance;
    private final Listener listener;

    FavouriteAdapter(@NonNull UnaryOperator<SpotItem> addDistance, @NonNull Listener listener) {
        super(new DiffUtil.ItemCallback<FavouritesViewModel.Row>() {
            @Override
            public boolean areItemsTheSame(@NonNull FavouritesViewModel.Row a,
                    @NonNull FavouritesViewModel.Row b) {
                return a.spotKey.equals(b.spotKey);
            }

            @Override
            public boolean areContentsTheSame(@NonNull FavouritesViewModel.Row a,
                    @NonNull FavouritesViewModel.Row b) {
                return false; // Showing a card again is cheap.
            }
        });
        this.addDistance = addDistance;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemSpotBinding.inflate(LayoutInflater.from(parent.getContext()),
                parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        FavouritesViewModel.Row row = getItem(position);
        ItemSpotBinding binding = holder.binding;
        Context context = binding.getRoot().getContext();
        Runnable onClick = null;
        if (row.spot != null) {
            SpotCard.show(binding, addDistance.apply(row.spot), photos);
            onClick = () -> listener.onOpen(row.spotKey);
        } else if (row.isGone()) {
            SpotCard.showMessage(binding, context.getString(R.string.favourite_gone), null,
                    photos);
        } else if (row.problem != null) {
            SpotCard.showMessage(binding, context.getString(R.string.favourite_failed),
                    context.getString(R.string.favourite_failed_hint,
                            context.getString(ErrorText.of(row.problem))), photos);
            onClick = () -> listener.onRetry(row.spotKey);
        } else {
            SpotCard.showMessage(binding, context.getString(R.string.favourite_loading), null,
                    photos);
        }
        Runnable action = onClick;
        binding.getRoot().setOnClickListener(action == null ? null : v -> action.run());
        binding.getRoot().setClickable(action != null);
        binding.removeButton.setVisibility(View.VISIBLE);
        binding.removeButton.setContentDescription(context.getString(
                R.string.favourite_remove_named, binding.name.getText()));
        binding.removeButton.setOnClickListener(v -> listener.onRemove(row.spotKey));
    }
}
