package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.regex.Pattern;

/** Checks and tidies what people type into the account forms. */
public final class AccountInput {

    /** Only catches obvious typing mistakes. Firebase makes the final decision. */
    private static final Pattern EMAIL =
            Pattern.compile("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+");

    private AccountInput() {
    }

    @NonNull
    public static String clean(@Nullable CharSequence text) {
        return text == null ? "" : text.toString().trim();
    }

    public static boolean isValidEmail(@NonNull String email) {
        return EMAIL.matcher(email).matches();
    }
}
