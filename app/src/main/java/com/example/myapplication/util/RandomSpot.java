package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.SpotItem;

import java.util.List;
import java.util.Random;

/** Picks a spot for "Surprise me". */
public final class RandomSpot {

    private RandomSpot() {
    }

    /** Avoids the last pick if there is another one. Returns null if the list is empty. */
    @Nullable
    public static SpotItem pick(@NonNull List<SpotItem> spots, @Nullable String lastKey,
            @NonNull Random random) {
        if (spots.isEmpty()) {
            return null;
        }
        int index = random.nextInt(spots.size());
        if (spots.size() > 1 && spots.get(index).getSpotKey().equals(lastKey)) {
            index = (index + 1 + random.nextInt(spots.size() - 1)) % spots.size();
        }
        return spots.get(index);
    }
}
