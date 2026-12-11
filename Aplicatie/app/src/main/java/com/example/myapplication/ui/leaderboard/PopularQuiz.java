package com.example.myapplication.ui.leaderboard;

import androidx.annotation.NonNull;

import com.example.myapplication.model.Category;
import com.example.myapplication.model.LeaderboardEntry;
import com.example.myapplication.model.QuizWithCategories;
import com.example.myapplication.util.Validators;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Un quiz popular, afișat în Statistici pe tab-ul „Pe quiz” cât timp nu este ales niciun quiz:
 * câți jucători l-au jucat și cine are cel mai bun scor.
 *
 * <p>Fiecare jucător are un singur document în {@code bestScores} pentru un quiz, deci numărul
 * documentelor unui quiz este numărul jucătorilor lui.</p>
 */
public final class PopularQuiz {

    @NonNull
    private final String quizId;
    @NonNull
    private final String title;
    @NonNull
    private final Category mainCategory;
    private final int playerCount;
    @NonNull
    private final String bestName;
    private final int bestScore;
    private final boolean bestIsCurrentUser;

    private PopularQuiz(@NonNull QuizWithCategories quiz, int playerCount,
                        @NonNull LeaderboardEntry best, @NonNull String currentUid) {
        quizId = quiz.quiz.getId();
        title = quiz.quiz.getTitle();
        mainCategory = quiz.getMainCategory();
        this.playerCount = playerCount;
        String name = best.getDisplayName();
        bestName = name == null || name.isEmpty() ? Validators.FALLBACK_NAME : name;
        bestScore = best.getScore();
        bestIsCurrentUser = !currentUid.isEmpty() && currentUid.equals(best.getUid());
    }

    /** Recordurile adunate pentru un quiz. */
    private static final class Tally {
        int players;
        LeaderboardEntry best;
    }

    /**
     * Primele {@code limit} quiz-uri după numărul de jucători; la egalitate, după cel mai bun
     * punctaj mediu, apoi în ordinea din {@code quizzes}. Recordurile pentru quiz-uri care nu
     * (mai) există în aplicație sunt ignorate.
     */
    @NonNull
    static List<PopularQuiz> top(@NonNull List<LeaderboardEntry> records,
                                 @NonNull List<QuizWithCategories> quizzes,
                                 @NonNull String currentUid, int limit) {
        Map<String, Tally> tallies = new LinkedHashMap<>();
        for (LeaderboardEntry record : records) {
            Tally tally = tallies.get(record.getQuizId());
            if (tally == null) {
                tally = new Tally();
                tallies.put(record.getQuizId(), tally);
            }
            tally.players++;
            if (tally.best == null || record.isBetterThan(tally.best)) {
                tally.best = record;
            }
        }

        List<QuizWithCategories> played = new ArrayList<>();
        for (QuizWithCategories quiz : quizzes) {
            if (tallies.containsKey(quiz.quiz.getId())) {
                played.add(quiz);
            }
        }
        // sortarea este stabilă, deci la egalitate deplină rămâne ordinea din listă
        played.sort((first, second) -> {
            Tally a = Objects.requireNonNull(tallies.get(first.quiz.getId()));
            Tally b = Objects.requireNonNull(tallies.get(second.quiz.getId()));
            return a.players != b.players
                    ? Integer.compare(b.players, a.players)
                    : Double.compare(b.best.getAverage(), a.best.getAverage());
        });

        List<PopularQuiz> top = new ArrayList<>();
        for (QuizWithCategories quiz : played.subList(0, Math.min(limit, played.size()))) {
            Tally tally = Objects.requireNonNull(tallies.get(quiz.quiz.getId()));
            top.add(new PopularQuiz(quiz, tally.players, tally.best, currentUid));
        }
        return top;
    }

    @NonNull
    public String getQuizId() {
        return quizId;
    }

    @NonNull
    public String getTitle() {
        return title;
    }

    @NonNull
    public Category getMainCategory() {
        return mainCategory;
    }

    /** Câți jucători au un record în acest quiz. */
    public int getPlayerCount() {
        return playerCount;
    }

    /** Numele jucătorului cu cel mai bun scor. */
    @NonNull
    public String getBestName() {
        return bestName;
    }

    public int getBestScore() {
        return bestScore;
    }

    /** Cel mai bun scor este al utilizatorului conectat. */
    public boolean isBestCurrentUser() {
        return bestIsCurrentUser;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PopularQuiz)) {
            return false;
        }
        PopularQuiz other = (PopularQuiz) o;
        return quizId.equals(other.quizId)
                && title.equals(other.title)
                && mainCategory.equals(other.mainCategory)
                && playerCount == other.playerCount
                && bestName.equals(other.bestName)
                && bestScore == other.bestScore
                && bestIsCurrentUser == other.bestIsCurrentUser;
    }

    @Override
    public int hashCode() {
        return Objects.hash(quizId, playerCount, bestName, bestScore);
    }
}
