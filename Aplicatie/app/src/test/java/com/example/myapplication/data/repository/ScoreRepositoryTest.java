package com.example.myapplication.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.model.GameHistory;
import com.example.myapplication.model.LeaderboardEntry;

import org.junit.Test;

public class ScoreRepositoryTest {

    private static LeaderboardEntry record(int score) {
        return LeaderboardEntry.fromGame("Ana",
                GameHistory.of("uid1", "comedy-mix-1", 10, 7, score, 0));
    }

    @Test
    public void firstGameInAQuizIsARecord() {
        assertTrue(ScoreRepository.isNewRecord(null, 101.5));
    }

    @Test
    public void onlyAHigherAverageIsANewRecord() {
        assertTrue(ScoreRepository.isNewRecord(150.0, 150.1));
        assertFalse(ScoreRepository.isNewRecord(150.0, 150.0));
        assertFalse(ScoreRepository.isNewRecord(150.0, 120.0));
    }

    @Test
    public void firstRecordAddsItsWholeScoreToTheTotal() {
        assertEquals(1180, ScoreRepository.totalIncrease(null, record(1180)));
    }

    @Test
    public void aBetterRecordAddsOnlyTheDifference() {
        assertEquals(250, ScoreRepository.totalIncrease(record(1180), record(1430)));
    }

    @Test
    public void aWeakerOrEqualGameDoesNotChangeTheTotal() {
        assertEquals(0, ScoreRepository.totalIncrease(record(1430), record(1180)));
        assertEquals(0, ScoreRepository.totalIncrease(record(1430), record(1430)));
    }

    @Test
    public void replayingAQuizNeverAddsMoreThanItsBestScore() {
        // trei partide în același quiz: totalul crește doar până la cel mai bun scor
        LeaderboardEntry current = null;
        long total = 0;
        for (int score : new int[]{900, 1200, 1100}) {
            LeaderboardEntry candidate = record(score);
            if (current == null || candidate.isBetterThan(current)) {
                total += ScoreRepository.totalIncrease(current, candidate);
                current = candidate;
            }
        }
        assertEquals(1200, total);
    }
}
