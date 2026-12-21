package com.example.myapplication.service;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.util.ShakePattern;

import java.util.concurrent.TimeUnit;

/** Listens to the accelerometer between start() and stop(). */
public class ShakeDetector implements SensorEventListener {

    private final Runnable onShake;
    @Nullable
    private final SensorManager sensors;
    @Nullable
    private final Sensor accelerometer;
    /** Survives stop(), so the pause after a shake also counts when the screen comes back. */
    private final ShakePattern pattern = new ShakePattern();

    public ShakeDetector(@NonNull Context context, @NonNull Runnable onShake) {
        this.onShake = onShake;
        sensors = context.getSystemService(SensorManager.class);
        accelerometer = sensors == null ? null
                : sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
    }

    /** False if this phone cannot notice shakes. */
    public boolean isAvailable() {
        return accelerometer != null;
    }

    public void start() {
        if (accelerometer != null) {
            sensors.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    public void stop() {
        if (accelerometer != null) {
            sensors.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (pattern.add(event.values[0], event.values[1], event.values[2],
                TimeUnit.NANOSECONDS.toMillis(event.timestamp))) {
            onShake.run();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // Not needed.
    }
}
