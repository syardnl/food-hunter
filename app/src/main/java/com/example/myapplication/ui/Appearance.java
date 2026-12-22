package com.example.myapplication.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * Light mode (white backdrop) or dark mode (purple backdrop), chosen in the app and kept on the
 * phone. The phone's own dark setting is not used, so the app looks the same until the user
 * changes it here. Dark is the default, because the app was designed purple first.
 */
public final class Appearance {

    private static final String FILE = "appearance";
    private static final String KEY_DARK = "dark";

    private Appearance() {
    }

    /** Call once when the app starts, before any screen is shown. */
    public static void apply(@NonNull Context context) {
        AppCompatDelegate.setDefaultNightMode(isDark(context)
                ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
    }

    public static boolean isDark(@NonNull Context context) {
        return prefs(context).getBoolean(KEY_DARK, true);
    }

    /** Saves the choice and redraws the open screens in the new colours. */
    public static void setDark(@NonNull Context context, boolean dark) {
        prefs(context).edit().putBoolean(KEY_DARK, dark).apply();
        apply(context);
    }

    /** What the current screen is drawn with. */
    public static boolean isShownDark(@NonNull Context context) {
        return (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }
}
