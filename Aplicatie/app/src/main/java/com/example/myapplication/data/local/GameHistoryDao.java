package com.example.myapplication.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Embedded;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.myapplication.model.Category;
import com.example.myapplication.model.GameHistory;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Istoricul local al partidelor. Toate interogările filtrează după {@code uid}, ca fiecare cont
 * de pe telefon să-și vadă doar propriile partide. Recordurile se calculează pe quiz.
 */
@Dao
public interface GameHistoryDao {

    /** Salvează o partidă și întoarce ID-ul ei. Se apelează de pe un fir secundar. */
    @Insert
    long insert(@NonNull GameHistory game);

    /**
     * Ultimele {@code limit} partide ale utilizatorului, cele mai noi primele, cu titlul
     * quiz-ului și categoriile lui (profilul). Titlul lipsește doar dacă quiz-ul a dispărut din
     * fișier.
     */
    @Query("SELECT g.*, q.title AS quizTitle,"
            + " (SELECT GROUP_CONCAT(c.categoryId) FROM quiz_categories c"
            + " WHERE c.quizId = g.quizId) AS categoryIds FROM game_history g"
            + " LEFT JOIN quizzes q ON q.id = g.quizId"
            + " WHERE g.uid = :uid ORDER BY g.playedAt DESC, g.id DESC LIMIT :limit")
    LiveData<List<GameWithQuiz>> observeRecentGames(@NonNull String uid, int limit);

    /**
     * Cel mai bun punctaj mediu pe întrebare al utilizatorului într-un quiz sau {@code null}
     * dacă nu l-a jucat încă. Se apelează de pe un fir secundar, înainte de salvarea unei partide
     * noi, ca să se știe dacă partida este un record.
     */
    @Nullable
    @Query("SELECT MAX(CAST(score AS REAL) / questionCount) FROM game_history"
            + " WHERE uid = :uid AND quizId = :quizId AND questionCount > 0")
    Double getBestAverage(@NonNull String uid, @NonNull String quizId);

    /** Același record, urmărit (BottomSheet-ul de start). */
    @Query("SELECT MAX(CAST(score AS REAL) / questionCount) FROM game_history"
            + " WHERE uid = :uid AND quizId = :quizId AND questionCount > 0")
    LiveData<Double> observeBestAverage(@NonNull String uid, @NonNull String quizId);

    /**
     * Cea mai bună partidă a utilizatorului într-un quiz (punctaj mediu, apoi numărul de
     * întrebări, ca în clasament) sau {@code null}. Ea este trimisă în clasament, inclusiv
     * atunci când recordul a fost făcut fără internet. Se apelează de pe un fir secundar.
     */
    @Nullable
    @Query("SELECT * FROM game_history WHERE uid = :uid AND quizId = :quizId"
            + " AND questionCount > 0"
            + " ORDER BY CAST(score AS REAL) / questionCount DESC, questionCount DESC, playedAt"
            + " LIMIT 1")
    GameHistory getBestGame(@NonNull String uid, @NonNull String quizId);

    /** Cel mai bun punctaj mediu al utilizatorului în fiecare quiz jucat (insignele din listă). */
    @Query("SELECT quizId, MAX(CAST(score AS REAL) / questionCount) AS bestAverage"
            + " FROM game_history WHERE uid = :uid AND questionCount > 0 GROUP BY quizId")
    LiveData<List<QuizBest>> observeBestAverages(@NonNull String uid);

    /** Câte quiz-uri diferite a jucat utilizatorul în fiecare categorie (cardurile categoriilor). */
    @Query("SELECT c.categoryId AS categoryId, COUNT(DISTINCT g.quizId) AS played"
            + " FROM game_history g INNER JOIN quiz_categories c ON c.quizId = g.quizId"
            + " WHERE g.uid = :uid GROUP BY c.categoryId")
    LiveData<List<CategoryPlayed>> observePlayedPerCategory(@NonNull String uid);

    /** Câte quiz-uri diferite, dintre cele existente, a jucat utilizatorul (categoria General). */
    @Query("SELECT COUNT(DISTINCT g.quizId) FROM game_history g"
            + " INNER JOIN quizzes q ON q.id = g.quizId WHERE g.uid = :uid")
    LiveData<Integer> observePlayedQuizCount(@NonNull String uid);

    /**
     * Media pe întrebare a tuturor partidelor utilizatorului de pe acest telefon (Statistici)
     * sau {@code null} dacă nu a jucat încă nimic.
     */
    @Query("SELECT CAST(SUM(score) AS REAL) / SUM(questionCount) FROM game_history"
            + " WHERE uid = :uid AND questionCount > 0")
    LiveData<Double> observeAveragePerQuestion(@NonNull String uid);

    /**
     * „Resetează istoricul local” pentru un quiz. Clasamentul din Firestore nu este atins.
     * Întoarce numărul de partide șterse. Se apelează de pe un fir secundar.
     */
    @Query("DELETE FROM game_history WHERE uid = :uid AND quizId = :quizId")
    int deleteHistory(@NonNull String uid, @NonNull String quizId);

    /** Rezultatul lui {@link #observeBestAverages(String)}: un rând pe quiz. */
    class QuizBest {
        @NonNull
        public String quizId = "";
        public double bestAverage;
    }

    /** Rezultatul lui {@link #observePlayedPerCategory(String)}: un rând pe categorie. */
    class CategoryPlayed {
        @NonNull
        public String categoryId = "";
        public int played;
    }

    /** O partidă din istoric, cu titlul și categoriile quiz-ului jucat. */
    class GameWithQuiz {
        @Embedded
        @NonNull
        public GameHistory game = new GameHistory();
        @Nullable
        public String quizTitle;
        /** ID-urile categoriilor quiz-ului, despărțite prin virgulă. */
        @Nullable
        public String categoryIds;

        /** Prima categorie a quiz-ului (iconița și culoarea), aleasă ca în lista de quiz-uri. */
        @NonNull
        public Category getMainCategory() {
            return Category.mainOf(categoryIds == null
                    ? Collections.emptyList()
                    : Arrays.asList(categoryIds.split(",")));
        }
    }
}
