package com.example.myapplication.ui;

import android.view.View;

import androidx.annotation.NonNull;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ViewNearbyMessageBinding;
import com.example.myapplication.viewmodel.MapViewModel;

/** Fills view_nearby_message.xml. */
public final class NearbyMessageView {

    private NearbyMessageView() {
    }

    public static void render(@NonNull ViewNearbyMessageBinding views,
            @NonNull MapViewModel.Nearby nearby, @NonNull Runnable onRetry,
            @NonNull Runnable onAddSpot) {
        views.nearbyProgress.setVisibility(nearby.loading ? View.VISIBLE : View.GONE);
        NearbyMessage message = nearby.result == null
                ? NearbyMessage.NONE : NearbyMessage.of(nearby.result);
        // While searching again, the previous "nothing found" or error no longer applies.
        boolean outdated = nearby.loading
                && (message == NearbyMessage.EMPTY || message == NearbyMessage.ERROR);
        if (message == NearbyMessage.NONE || outdated) {
            views.nearbyMessage.setVisibility(View.GONE);
            return;
        }
        boolean empty = message == NearbyMessage.EMPTY;
        views.nearbyMessage.setVisibility(View.VISIBLE);
        views.nearbyMessageText.setText(
                message.text(views.getRoot().getContext(), nearby.result));
        views.nearbyMessageButton.setText(
                empty ? R.string.action_add_hidden_gem : R.string.action_retry);
        views.nearbyMessageButton.setEnabled(!nearby.loading);
        views.nearbyMessageButton.setOnClickListener(v -> (empty ? onAddSpot : onRetry).run());
    }
}
