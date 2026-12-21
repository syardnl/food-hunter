package com.example.myapplication.data;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.google.firebase.auth.FirebaseAuth;

/** Knows whether somebody is signed in or browsing as a guest. Step 4.2 adds the sign-in methods. */
public class AuthRepository {

    private static final String PREFS_NAME = "session";
    private static final String KEY_GUEST = "guest";

    private final FirebaseAuth auth = FirebaseAuth.getInstance();
    private final SharedPreferences prefs;

    public AuthRepository(@NonNull Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public boolean isSignedIn() {
        return auth.getCurrentUser() != null;
    }

    public boolean isGuest() {
        return prefs.getBoolean(KEY_GUEST, false);
    }

    public void setGuest(boolean guest) {
        prefs.edit().putBoolean(KEY_GUEST, guest).apply();
    }
}
