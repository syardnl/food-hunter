package com.example.myapplication.service;

import android.content.Context;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;

import androidx.annotation.NonNull;

/** Short vibrations. Phones without a vibrator do nothing. */
public final class Haptics {

    private static final long PULSE_MILLIS = 50;
    /** Wait, vibrate, wait, vibrate. */
    private static final long[] SUCCESS = {0, PULSE_MILLIS, 80, PULSE_MILLIS};
    private static final int NO_REPEAT = -1;

    private Haptics() {
    }

    /** One short pulse: something was noticed. */
    public static void pulse(@NonNull Context context) {
        vibrate(context, new long[]{0, PULSE_MILLIS});
    }

    /** Two short pulses: something worked. */
    public static void success(@NonNull Context context) {
        vibrate(context, SUCCESS);
    }

    @SuppressWarnings("deprecation") // The older method is the only one before Android 8.
    private static void vibrate(Context context, long[] pattern) {
        Vibrator vibrator = context.getSystemService(Vibrator.class);
        if (vibrator == null || !vibrator.hasVibrator()) {
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, NO_REPEAT));
        } else {
            vibrator.vibrate(pattern, NO_REPEAT);
        }
    }
}
