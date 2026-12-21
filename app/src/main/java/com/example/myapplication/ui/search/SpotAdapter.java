package com.example.myapplication.ui.search;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.data.PhotoRepository;
import com.example.myapplication.databinding.ItemSpotBinding;
import com.example.myapplication.model.SpotItem;
import com.example.myapplication.ui.SpotCard;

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
        SpotCard.show(holder.binding, spot, photos);
        holder.binding.getRoot().setOnClickListener(v -> onClick.accept(spot));
    }
}
