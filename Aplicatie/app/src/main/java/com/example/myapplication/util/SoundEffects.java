package com.example.myapplication.util;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

import androidx.annotation.NonNull;

import com.example.myapplication.R;

/**
 * Sunetele scurte din joc (răspuns corect / greșit), redate cu SoundPool: sunetele se încarcă
 * o singură dată în memorie și pornesc fără întârziere.
 *
 * <p>Se creează în {@code onCreate()} și se eliberează cu {@link #release()} în
 * {@code onDestroy()}. Fișierele din res/raw sunt generate special pentru aplicație.</p>
 */
public final class SoundEffects {

    private final SoundPool soundPool;
    private final int correctSound;
    private final int wrongSound;

    public SoundEffects(@NonNull Context context) {
        AudioAttributes attributes = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        soundPool = new SoundPool.Builder()
                .setMaxStreams(2)
                .setAudioAttributes(attributes)
                .build();
        correctSound = soundPool.load(context, R.raw.answer_correct, 1);
        wrongSound = soundPool.load(context, R.raw.answer_wrong, 1);
    }

    /** Sunetul pentru răspuns corect sau greșit (fără efect dacă încă nu s-a încărcat). */
    public void playAnswer(boolean correct) {
        soundPool.play(correct ? correctSound : wrongSound, 1f, 1f, 1, 0, 1f);
    }

    public void release() {
        soundPool.release();
    }
}
