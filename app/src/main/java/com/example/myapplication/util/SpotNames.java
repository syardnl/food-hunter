package com.example.myapplication.util;

import androidx.annotation.NonNull;

import java.util.Locale;

/** Compares spot names to find accidental duplicates. */
public final class SpotNames {

    /** A shorter name is part of too many other names. */
    private static final int MIN_PART_LENGTH = 5;

    private SpotNames() {
    }

    /** Ignores letter case, spaces and punctuation. "Warung Ali" is similar to "Warung Ali 2". */
    public static boolean areSimilar(@NonNull String a, @NonNull String b) {
        String first = normalise(a);
        String second = normalise(b);
        if (first.isEmpty() || second.isEmpty()) {
            return a.trim().equals(b.trim()); // For example, names of only emoji.
        }
        return first.equals(second)
                || (first.length() >= MIN_PART_LENGTH && second.contains(first))
                || (second.length() >= MIN_PART_LENGTH && first.contains(second));
    }

    @NonNull
    static String normalise(@NonNull String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}\\p{M}\\p{N}]", "");
    }
}
