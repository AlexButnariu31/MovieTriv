package com.example.myapplication.ui.leaderboard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.model.GameHistory;
import com.example.myapplication.model.LeaderboardEntry;
import com.example.myapplication.model.QuizWithCategories;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Alegerea celor mai populare quiz-uri din recordurile tuturor jucătorilor. */
public class PopularQuizTest {

    private static final List<QuizWithCategories> QUIZZES = Arrays.asList(
            quiz("a"), quiz("b"), quiz("c"), quiz("d"));

    private static QuizWithCategories quiz(String id) {
        QuizWithCategories row = new QuizWithCategories();
        row.quiz.setId(id);
        row.quiz.setTitle("Quiz " + id);
        return row;
    }

    private static LeaderboardEntry record(String uid, String quizId, int score) {
        return LeaderboardEntry.fromGame("Nume " + uid,
                GameHistory.of(uid, quizId, 10, 8, score, 0));
    }

    private static List<PopularQuiz> top(LeaderboardEntry... records) {
        return PopularQuiz.top(Arrays.asList(records), QUIZZES, "u2", 3);
    }

    @Test
    public void quizzesWithMorePlayersComeFirst() {
        List<PopularQuiz> top = top(record("u1", "a", 1700),
                record("u1", "b", 100), record("u2", "b", 200),
                record("u1", "c", 100), record("u2", "c", 100), record("u3", "c", 100),
                record("u1", "d", 900));

        assertEquals(3, top.size());
        assertEquals("c", top.get(0).getQuizId());
        assertEquals(3, top.get(0).getPlayerCount());
        assertEquals("b", top.get(1).getQuizId());
        // „a” și „d” au câte un jucător: câștigă scorul mai mare
        assertEquals("a", top.get(2).getQuizId());
    }

    @Test
    public void theBestScoreAndItsPlayerAreShown() {
        List<PopularQuiz> top = top(record("u1", "a", 900), record("u2", "a", 1500),
                record("u3", "a", 1200));

        assertEquals("Quiz a", top.get(0).getTitle());
        assertEquals("Nume u2", top.get(0).getBestName());
        assertEquals(1500, top.get(0).getBestScore());
        assertTrue(top.get(0).isBestCurrentUser());
        assertFalse(top(record("u1", "a", 900)).get(0).isBestCurrentUser());
    }

    @Test
    public void fullTiesKeepTheQuizOrder() {
        List<PopularQuiz> top = top(record("u1", "d", 500), record("u1", "b", 500));
        assertEquals("b", top.get(0).getQuizId());
        assertEquals("d", top.get(1).getQuizId());
    }

    @Test
    public void unknownQuizzesAreIgnored() {
        LeaderboardEntry oldRecord = record("u1", "a", 500);
        oldRecord.setQuizId(null);
        assertTrue(top(oldRecord, record("u1", "sters", 500)).isEmpty());
        assertTrue(top().isEmpty());
        assertTrue(PopularQuiz.top(Collections.singletonList(record("u1", "a", 1)),
                Collections.emptyList(), "", 3).isEmpty());
    }

    @Test
    public void missingNameFallsBackToDefaultName() {
        LeaderboardEntry anonymous = record("u1", "a", 500);
        anonymous.setDisplayName("");
        assertEquals("Jucător", top(anonymous).get(0).getBestName());
    }
}
