package com.example.myapplication.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Statisticile jucătorului: ce se știe, ce nu și cum se combină sursele. */
public class PlayerStatsTest {

    @Test
    public void emptyKnowsNothingYet() {
        assertFalse(PlayerStats.EMPTY.isProfileKnown());
        assertFalse(PlayerStats.EMPTY.isQuizCountKnown());
        assertEquals(PlayerStats.UNKNOWN, PlayerStats.EMPTY.getTotalQuizzes());
        assertEquals(0, PlayerStats.EMPTY.getQuizzesPlayed());
        assertNull(PlayerStats.EMPTY.getAveragePerQuestion());
    }

    @Test
    public void profileGivesTotalScoreAndGames() {
        UserProfile profile = UserProfile.newUser("Ana");
        profile.setTotalScore(1234);
        profile.setGamesPlayed(17);

        PlayerStats stats = PlayerStats.EMPTY.withProfile(profile);

        assertTrue(stats.isProfileKnown());
        assertEquals(1234, stats.getTotalScore());
        assertEquals(17, stats.getGamesPlayed());
    }

    @Test
    public void missingProfileMeansANewPlayer() {
        PlayerStats stats = PlayerStats.EMPTY.withProfile(null);

        assertTrue(stats.isProfileKnown());
        assertEquals(0, stats.getTotalScore());
        assertEquals(0, stats.getGamesPlayed());
    }

    @Test
    public void eachSourceChangesOnlyItsOwnValues() {
        UserProfile profile = UserProfile.newUser("Ana");
        profile.setTotalScore(50);
        PlayerStats stats = PlayerStats.EMPTY.withTotalQuizzes(98).withProfile(profile)
                .withQuizzesPlayed(4).withAverage(6.5);

        assertEquals(98, stats.getTotalQuizzes());
        assertEquals(50, stats.getTotalScore());
        assertEquals(4, stats.getQuizzesPlayed());
        assertEquals(6.5, stats.getAveragePerQuestion(), 0.0001);
        assertEquals(stats, PlayerStats.EMPTY.withAverage(6.5).withQuizzesPlayed(4)
                .withProfile(profile).withTotalQuizzes(98));
        assertNotEquals(stats, stats.withQuizzesPlayed(5));
    }

    @Test
    public void negativeCountsAreNotShown() {
        assertEquals(0, PlayerStats.EMPTY.withQuizzesPlayed(-3).getQuizzesPlayed());
        assertFalse(PlayerStats.EMPTY.withTotalQuizzes(-1).isQuizCountKnown());
    }
}
