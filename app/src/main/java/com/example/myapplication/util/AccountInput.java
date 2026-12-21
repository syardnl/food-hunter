package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.regex.Pattern;

/** Checks and tidies what people type into the account forms. */
public final class AccountInput {

    /** Only catches obvious typing mistakes. Firebase makes the final decision. */
    private static final Pattern EMAIL =
            Pattern.compile("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+");

    public static final int MIN_NAME_LENGTH = 2;
    public static final int MAX_NAME_LENGTH = 40;
    public static final int MIN_PASSWORD_LENGTH = 8;

    private static final String DEFAULT_NAME = "Hunter";

    private AccountInput() {
    }

    @NonNull
    public static String clean(@Nullable CharSequence text) {
        return text == null ? "" : text.toString().trim();
    }

    public static boolean isValidEmail(@NonNull String email) {
        return EMAIL.matcher(email).matches();
    }

    /** Also turns line breaks and repeated spaces inside the name into single spaces. */
    @NonNull
    public static String cleanName(@Nullable CharSequence text) {
        return clean(text).replaceAll("\\s+", " ");
    }

    /** Emoji count as one character for the minimum and as two for the maximum. */
    public static boolean isValidName(@NonNull String name) {
        return name.codePointCount(0, name.length()) >= MIN_NAME_LENGTH
                && name.length() <= MAX_NAME_LENGTH;
    }

    public static boolean isValidNewPassword(@NonNull String password) {
        return password.length() >= MIN_PASSWORD_LENGTH;
    }

    /** Google names may be missing, too short or too long, so make them fit the profile rules. */
    @NonNull
    public static String displayNameOrDefault(@Nullable String name) {
        String cleaned = cleanName(name);
        if (cleaned.length() > MAX_NAME_LENGTH) {
            int end = MAX_NAME_LENGTH;
            if (Character.isHighSurrogate(cleaned.charAt(end - 1))) {
                end--; // Do not cut an emoji in half.
            }
            cleaned = cleaned.substring(0, end).trim();
        }
        return isValidName(cleaned) ? cleaned : DEFAULT_NAME;
    }
}
