package com.example.myapplication.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LeaderboardEntryTest {

    private static LeaderboardEntry entry(int score, int questions) {
        return LeaderboardEntry.fromGame("Ana", GameHistory.of("uid1", "drama-mix-1", questions, 0, score, 0));
    }

    @Test
    public void higherAverageWins() {
        assertTrue(entry(1600, 10).isBetterThan(entry(4500, 30)));
        assertFalse(entry(4500, 30).isBetterThan(entry(1600, 10)));
    }

    @Test
    public void atEqualAverageTheLongerQuizWins() {
        assertTrue(entry(4500, 30).isBetterThan(entry(1500, 10)));
        assertFalse(entry(1500, 10).isBetterThan(entry(4500, 30)));
        assertFalse(entry(1500, 10).isBetterThan(entry(1500, 10)));
    }

    @Test
    public void documentIdHasOneRecordPerUserAndQuiz() {
        assertEquals("uid1_drama-mix-1", LeaderboardEntry.documentId("uid1", "drama-mix-1"));
        assertEquals("drama-mix-1", entry(1500, 10).getQuizId());
        assertEquals(150.0, entry(1500, 10).getAverage(), 1e-9);
    }
}
