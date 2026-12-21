package com.example.myapplication.ui;

import android.content.pm.ApplicationInfo;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.Fragment;

import com.example.myapplication.databinding.FragmentPlaceholderBinding;
import com.google.android.material.button.MaterialButton;

/** Shows only a screen title. Each subclass stops extending this once its real screen is built. */
public abstract class PlaceholderFragment extends Fragment {

    @StringRes
    private final int titleRes;
    private FragmentPlaceholderBinding binding;

    protected PlaceholderFragment(@StringRes int titleRes) {
        this.titleRes = titleRes;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentPlaceholderBinding.inflate(inflater, container, false);
        binding.placeholderTitle.setText(titleRes);
        return binding.getRoot();
    }

    protected void setTitle(@NonNull CharSequence title) {
        binding.placeholderTitle.setText(title);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    /** Adds a temporary button that exists only in debuggable builds. */
    protected void addDebugButton(@NonNull CharSequence text, @NonNull Runnable onClick) {
        boolean debuggable = (requireContext().getApplicationInfo().flags
                & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
        if (!debuggable) {
            return;
        }
        MaterialButton button = new MaterialButton(requireContext());
        button.setText(text);
        button.setOnClickListener(v -> onClick.run());
        binding.debugPanel.addView(button);
    }
}
