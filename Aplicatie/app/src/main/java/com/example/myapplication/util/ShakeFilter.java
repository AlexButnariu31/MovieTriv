package com.example.myapplication.util;

/**
 * Recunoaște scuturarea telefonului în valorile accelerometrului (taskul 45). Nu folosește clase
 * Android, ca să poată fi testată unitar; senzorul este citit de {@link ShakeDetector}.
 *
 * <p>O smucitură este o trecere a accelerației peste {@link #THRESHOLD_G}. Două smucituri
 * apropiate (între {@link #MIN_GAP_MS} și {@link #MAX_GAP_MS}) înseamnă scuturare; una singură,
 * de exemplu când telefonul este pus pe masă, nu ajunge.</p>
 */
final class ShakeFilter {

    /** De câte ori accelerația gravitațională; un telefon ținut în mână stă în jur de 1. */
    static final double THRESHOLD_G = 2.3;
    static final long MIN_GAP_MS = 80;
    static final long MAX_GAP_MS = 800;

    private static final double GRAVITY = 9.80665;

    private boolean aboveThreshold;
    private boolean hasPeak;
    private long lastPeakMs;

    /**
     * O citire a accelerometrului (în m/s², cu gravitația inclusă).
     *
     * @return {@code true} exact în momentul în care scuturarea a fost recunoscută
     */
    boolean onSample(float x, float y, float z, long timeMs) {
        boolean above = Math.sqrt(x * x + y * y + z * z) / GRAVITY > THRESHOLD_G;
        boolean newPeak = above && !aboveThreshold;
        aboveThreshold = above;
        if (!newPeak) {
            return false;
        }
        long gap = timeMs - lastPeakMs;
        if (hasPeak && gap < MIN_GAP_MS) {
            return false; // vibrația aceleiași smucituri
        }
        boolean shake = hasPeak && gap <= MAX_GAP_MS;
        hasPeak = !shake;
        lastPeakMs = timeMs;
        return shake;
    }

    void reset() {
        aboveThreshold = false;
        hasPeak = false;
    }
}
