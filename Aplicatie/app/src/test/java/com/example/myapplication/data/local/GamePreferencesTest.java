package com.example.myapplication.data.local;

import static org.junit.Assert.assertEquals;

import androidx.appcompat.app.AppCompatDelegate;

import org.junit.Test;

public class GamePreferencesTest {

    @Test
    public void secondsPerQuestionDependOnDifficulty() {
        assertEquals(20, GamePreferences.secondsFor(GamePreferences.DIFFICULTY_EASY));
        assertEquals(15, GamePreferences.secondsFor(GamePreferences.DIFFICULTY_MEDIUM));
        assertEquals(10, GamePreferences.secondsFor(GamePreferences.DIFFICULTY_HARD));
    }

    @Test
    public void unknownDifficultyMeansMedium() {
        assertEquals(15, GamePreferences.secondsFor("extrem"));
    }

    @Test
    public void themeFromSettingsMapsToNightMode() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, GamePreferences.nightModeFor(GamePreferences.THEME_LIGHT));
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, GamePreferences.nightModeFor(GamePreferences.THEME_DARK));
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
                GamePreferences.nightModeFor(GamePreferences.THEME_SYSTEM));
        assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, GamePreferences.nightModeFor("violet"));
    }

    /** Valorile din res/values/arrays.xml (entryValues) trebuie să rămână aceleași cu constantele. */
    @Test
    public void preferenceValuesMatchTheSettingsScreen() {
        assertEquals("easy", GamePreferences.DIFFICULTY_EASY);
        assertEquals("medium", GamePreferences.DIFFICULTY_MEDIUM);
        assertEquals("hard", GamePreferences.DIFFICULTY_HARD);
        assertEquals("system", GamePreferences.THEME_SYSTEM);
        assertEquals("light", GamePreferences.THEME_LIGHT);
        assertEquals("dark", GamePreferences.THEME_DARK);
        assertEquals("difficulty", GamePreferences.KEY_DIFFICULTY);
        assertEquals("sound_enabled", GamePreferences.KEY_SOUND_ENABLED);
        assertEquals("theme", GamePreferences.KEY_THEME);
        assertEquals("reminder_enabled", GamePreferences.KEY_REMINDER_ENABLED);
    }
}
