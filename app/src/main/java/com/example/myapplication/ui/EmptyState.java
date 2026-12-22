package com.example.myapplication.ui;

import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.example.myapplication.databinding.ViewEmptyStateBinding;

/** Fills view_empty_state.xml, which every list shares. It is not for loading or errors. */
public final class EmptyState {

    private EmptyState() {
    }

    public static void show(@NonNull ViewEmptyStateBinding views, @StringRes int heading,
            @StringRes int text) {
        views.emptyHeading.setText(heading);
        views.emptyText.setText(text);
        views.emptyButton.setVisibility(View.GONE);
        views.getRoot().setVisibility(View.VISIBLE);
        Motion.stance(views.emptyPicture); // Si Nasi waits for the user, floating gently.
    }

    /** With a button for the next step. */
    public static void show(@NonNull ViewEmptyStateBinding views, @StringRes int heading,
            @StringRes int text, @StringRes int button, @NonNull Runnable onClick) {
        show(views, heading, text);
        views.emptyButton.setText(button);
        views.emptyButton.setOnClickListener(v -> onClick.run());
        views.emptyButton.setVisibility(View.VISIBLE);
    }

    public static void hide(@NonNull ViewEmptyStateBinding views) {
        views.getRoot().setVisibility(View.GONE);
    }
}
