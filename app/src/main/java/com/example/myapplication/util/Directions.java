package com.example.myapplication.util;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;

import androidx.annotation.NonNull;

import java.util.Locale;

/** Opens directions in a maps app, or in the browser if there is none. */
public final class Directions {

    private static final String GOOGLE_MAPS = "com.google.android.apps.maps";

    private Directions() {
    }

    /** Returns false if the phone has neither a maps app nor a browser. */
    public static boolean open(@NonNull Context context, double latitude, double longitude,
            @NonNull String name) {
        Uri web = Uri.parse(webUrl(latitude, longitude));
        return start(context, new Intent(Intent.ACTION_VIEW, web).setPackage(GOOGLE_MAPS))
                || start(context, new Intent(Intent.ACTION_VIEW,
                        Uri.parse(geoUri(latitude, longitude, Uri.encode(name)))))
                || start(context, new Intent(Intent.ACTION_VIEW, web));
    }

    /** A normal link: it needs no API key and costs nothing. */
    @NonNull
    static String webUrl(double latitude, double longitude) {
        return String.format(Locale.ROOT,
                "https://www.google.com/maps/dir/?api=1&destination=%.6f,%.6f",
                latitude, longitude);
    }

    @NonNull
    static String geoUri(double latitude, double longitude, @NonNull String encodedName) {
        return String.format(Locale.ROOT, "geo:0,0?q=%.6f,%.6f(%s)",
                latitude, longitude, encodedName);
    }

    /** Trying is safer than asking first: newer Android versions hide most installed apps. */
    private static boolean start(Context context, Intent intent) {
        try {
            context.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            return false;
        }
    }
}
