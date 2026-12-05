package com.example.myapplication.data.local;

import static org.junit.Assert.assertEquals;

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
}
