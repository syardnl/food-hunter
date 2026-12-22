package com.example.myapplication;

import android.app.Application;
import android.os.Build;

import com.example.myapplication.data.GooglePlaces;
import com.example.myapplication.service.Notifier;
import com.example.myapplication.ui.Appearance;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class FoodHunterApp extends Application {

    /** How the Android emulator reaches the computer it runs on. */
    private static final String COMPUTER = "10.0.2.2";

    @Override
    public void onCreate() {
        super.onCreate();
        Appearance.apply(this);
        Notifier.createChannels(this);
        GooglePlaces.useApp(this);
        // Must happen before anything else uses Firebase. See README.md for the switch.
        if (BuildConfig.USE_FIREBASE_EMULATOR && isAndroidEmulator()) {
            FirebaseAuth.getInstance().useEmulator(COMPUTER, 9099);
            FirebaseFirestore.getInstance().useEmulator(COMPUTER, 8080);
        }
    }

    /** A physical phone always uses the real project, even in a build with the switch on. */
    private static boolean isAndroidEmulator() {
        return Build.HARDWARE.equals("ranchu") || Build.HARDWARE.equals("goldfish");
    }
}
