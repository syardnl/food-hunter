package com.example.myapplication;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.ViewGroup;

import androidx.annotation.NonNull;

import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.concurrent.TimeUnit;

/** Help for testing. The release build has its own version, which does nothing. */
public final class DebugTools {

    private static final long FAST_DELAY_MILLIS = TimeUnit.MINUTES.toMillis(2);
    private static final String KEY_FAST_REMINDER = "fastPetReminder";

    private DebugTools() {
    }

    /** Two minutes if the tester has chosen that, otherwise the normal delay. */
    public static long petReminderDelay(@NonNull Context context, long normalMillis) {
        return prefs(context).getBoolean(KEY_FAST_REMINDER, false)
                ? FAST_DELAY_MILLIS : normalMillis;
    }

    /** Adds a switch between the normal delay and two minutes. */
    public static void addPetReminderSwitch(@NonNull ViewGroup panel,
            @NonNull Runnable onChange) {
        Context context = panel.getContext();
        MaterialSwitch fast = new MaterialSwitch(context);
        fast.setText(R.string.debug_fast_reminder);
        fast.setMinHeight(
                context.getResources().getDimensionPixelSize(R.dimen.touch_target_min));
        fast.setChecked(prefs(context).getBoolean(KEY_FAST_REMINDER, false));
        fast.setOnCheckedChangeListener((view, on) -> {
            prefs(context).edit().putBoolean(KEY_FAST_REMINDER, on).apply();
            onChange.run();
        });
        panel.addView(fast);
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences("debug", Context.MODE_PRIVATE);
    }
}
