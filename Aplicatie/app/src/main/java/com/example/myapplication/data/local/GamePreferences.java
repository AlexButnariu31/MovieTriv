package com.example.myapplication.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import com.example.myapplication.data.repository.QuestionRepository;

/**
 * Preferințele jocului, păstrate în SharedPreferences.
 *
 * <p>Fișierul este cel implicit al aplicației ({@code <pachet>_preferences}), adică același pe
 * care îl folosește ecranul de Setări (PreferenceFragmentCompat, etapa 8). Astfel dificultatea
 * și sunetul alese acolo se citesc aici fără conversii.</p>
 */
public class GamePreferences {

    /** Ultimul număr de întrebări ales în BottomSheet (10–30). */
    public static final String KEY_QUESTION_COUNT = "question_count";
    /** Dificultatea: {@link #DIFFICULTY_EASY}, {@link #DIFFICULTY_MEDIUM} sau {@link #DIFFICULTY_HARD}. */
    public static final String KEY_DIFFICULTY = "difficulty";
    public static final String KEY_SOUND_ENABLED = "sound_enabled";

    public static final String DIFFICULTY_EASY = "easy";
    public static final String DIFFICULTY_MEDIUM = "medium";
    public static final String DIFFICULTY_HARD = "hard";

    /** Secundele pe întrebare pentru fiecare dificultate (secțiunea 6.5 din plan). */
    public static final int SECONDS_EASY = 20;
    public static final int SECONDS_MEDIUM = 15;
    public static final int SECONDS_HARD = 10;

    private final SharedPreferences preferences;

    public GamePreferences(@NonNull Context context) {
        preferences = context.getSharedPreferences(context.getPackageName() + "_preferences",
                Context.MODE_PRIVATE);
    }

    /** Timpul pe întrebare, în secunde; o valoare necunoscută înseamnă „Mediu”. */
    public static int secondsFor(@NonNull String difficulty) {
        switch (difficulty) {
            case DIFFICULTY_EASY:
                return SECONDS_EASY;
            case DIFFICULTY_HARD:
                return SECONDS_HARD;
            case DIFFICULTY_MEDIUM:
            default:
                return SECONDS_MEDIUM;
        }
    }

    public int getQuestionCount() {
        return preferences.getInt(KEY_QUESTION_COUNT, QuestionRepository.MIN_QUESTIONS);
    }

    public void setQuestionCount(int count) {
        preferences.edit().putInt(KEY_QUESTION_COUNT, count).apply();
    }

    @NonNull
    public String getDifficulty() {
        String difficulty = preferences.getString(KEY_DIFFICULTY, DIFFICULTY_MEDIUM);
        return difficulty == null ? DIFFICULTY_MEDIUM : difficulty;
    }

    public int getSecondsPerQuestion() {
        return secondsFor(getDifficulty());
    }

    public boolean isSoundEnabled() {
        return preferences.getBoolean(KEY_SOUND_ENABLED, true);
    }
}
