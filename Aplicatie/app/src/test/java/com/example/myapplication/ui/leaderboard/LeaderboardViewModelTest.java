package com.example.myapplication.ui.leaderboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.model.GameHistory;
import com.example.myapplication.model.LeaderboardEntry;
import com.example.myapplication.model.UserProfile;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/** Transformarea documentelor Firestore în rânduri de clasament (locuri și evidențiere). */
public class LeaderboardViewModelTest {

    private static UserProfile user(String uid, String name, long totalScore, int games) {
        UserProfile profile = UserProfile.newUser(name);
        profile.setUid(uid);
        profile.setTotalScore(totalScore);
        profile.setGamesPlayed(games);
        return profile;
    }

    private static LeaderboardEntry record(String uid, String name, int score, int questions) {
        return LeaderboardEntry.fromGame(name,
                GameHistory.of(uid, "scifi", questions, questions, score, 0));
    }

    @Test
    public void globalRowsShareThePlaceOnlyAtEqualTotalScore() {
        List<LeaderboardItem> items = LeaderboardViewModel.globalItems(Arrays.asList(
                user("a", "Ana", 5000, 4), user("b", "Bogdan", 5000, 6), user("c", "Corina", 300, 1)), "b");

        assertEquals(1, items.get(0).getPosition());
        assertEquals(1, items.get(1).getPosition());
        assertEquals(3, items.get(2).getPosition());
        assertFalse(items.get(0).isCurrentUser());
        assertTrue(items.get(1).isCurrentUser());
        assertEquals(6, items.get(1).getGamesPlayed());
        assertFalse(items.get(1).isCategory());
    }

    @Test
    public void categoryRowsAtEqualAverageAreSeparatedByQuestionCount() {
        // aceeași medie (150 / întrebare), dar 30 de întrebări bat 10 întrebări
        List<LeaderboardItem> items = LeaderboardViewModel.categoryItems(Arrays.asList(
                record("a", "Ana", 4500, 30), record("b", "Bogdan", 1500, 10),
                record("c", "Corina", 1500, 10)), "c");

        assertEquals(1, items.get(0).getPosition());
        assertEquals(2, items.get(1).getPosition());
        assertEquals(2, items.get(2).getPosition());
        assertTrue(items.get(2).isCurrentUser());
        assertEquals(150.0, items.get(0).getAverage(), 1e-9);
        assertTrue(items.get(0).isCategory());
    }

    @Test
    public void missingDisplayNameFallsBackToDefaultName() {
        UserProfile anonymous = user("x", "", 10, 1);
        List<LeaderboardItem> items = LeaderboardViewModel.globalItems(Arrays.asList(anonymous), "y");
        assertEquals("Jucător", items.get(0).getDisplayName());
    }
}
