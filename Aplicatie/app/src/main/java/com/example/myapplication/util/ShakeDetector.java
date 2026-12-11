package com.example.myapplication.util;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * Detectează scuturarea telefonului cu accelerometrul (taskul 45).
 *
 * <p>Se pornește cu {@link #start()} în {@code onResume()} și se oprește cu {@link #stop()} în
 * {@code onPause()}, ca senzorul să nu consume baterie cât ecranul nu este folosit.</p>
 */
public final class ShakeDetector implements SensorEventListener {

    private static final long NANOS_PER_MILLI = 1_000_000L;

    private final ShakeFilter filter = new ShakeFilter();
    private final Runnable onShake;
    @Nullable
    private final SensorManager sensorManager;
    @Nullable
    private final Sensor accelerometer;

    /** @param onShake apelat pe firul principal la fiecare scuturare */
    public ShakeDetector(@NonNull Context context, @NonNull Runnable onShake) {
        this.onShake = onShake;
        sensorManager = context.getSystemService(SensorManager.class);
        accelerometer = sensorManager == null ? null
                : sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
    }

    /** Dacă telefonul are accelerometru. */
    public boolean isAvailable() {
        return accelerometer != null;
    }

    public void start() {
        if (sensorManager != null && accelerometer != null) {
            filter.reset();
            sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_GAME);
        }
    }

    public void stop() {
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (filter.onSample(event.values[0], event.values[1], event.values[2],
                event.timestamp / NANOS_PER_MILLI)) {
            onShake.run();
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
        // precizia nu contează pentru recunoașterea scuturării
    }
}
