package com.example.myapplication.util;

import androidx.annotation.NonNull;

import java.util.Locale;

/** Number formats used wherever a spot is shown. */
public final class SpotFormat {

    private SpotFormat() {
    }

    /** 300 sen gives "3" and 350 sen gives "3.50". */
    @NonNull
    public static String ringgit(int sen) {
        return sen % 100 == 0 ? String.valueOf(sen / 100)
                : String.format(Locale.ROOT, "%d.%02d", sen / 100, sen % 100);
    }

    /** Metres rounded to the nearest 10, because GPS is not more exact than that. */
    public static int roundedMetres(double metres) {
        return (int) (Math.round(metres / 10) * 10);
    }

    @NonNull
    public static String kilometres(double metres) {
        return String.format(Locale.ROOT, "%.1f", metres / 1000);
    }
}
