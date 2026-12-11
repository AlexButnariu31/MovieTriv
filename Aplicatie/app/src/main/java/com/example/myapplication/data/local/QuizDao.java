package com.example.myapplication.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import com.example.myapplication.model.Question;
import com.example.myapplication.model.Quiz;
import com.example.myapplication.model.QuizCategory;
import com.example.myapplication.model.QuizWithCategories;

import java.util.List;

/**
 * Quiz-urile: încărcarea lor din quizzes.json, lista unei categorii, toate quiz-urile, numărul
 * de quiz-uri pe categorie și căutarea. Listele se întorc ca LiveData, pe care Room le
 * actualizează singur.
 *
 * <p>Este clasă abstractă, nu interfață, ca {@link #replaceAll} să poată rula într-o tranzacție.
 * Metodele care nu întorc LiveData se apelează doar de pe un fir secundar.</p>
 */
@Dao
public abstract class QuizDao {

    @Insert
    abstract void insertQuizzes(@NonNull List<Quiz> quizzes);

    @Insert
    abstract void insertLinks(@NonNull List<QuizCategory> links);

    @Insert
    abstract void insertQuestions(@NonNull List<Question> questions);

    @Query("DELETE FROM questions")
    abstract void deleteQuestions();

    @Query("DELETE FROM quiz_categories")
    abstract void deleteLinks();

    @Query("DELETE FROM quizzes")
    abstract void deleteQuizzes();

    /**
     * Înlocuiește toate quiz-urile, legăturile cu categoriile și întrebările (la prima pornire sau
     * când crește versiunea fișierului). Tranzacția garantează că nu rămâne niciodată o bază pe
     * jumătate încărcată.
     */
    @Transaction
    public void replaceAll(@NonNull List<Quiz> quizzes, @NonNull List<QuizCategory> links,
                           @NonNull List<Question> questions) {
        deleteQuestions();
        deleteLinks();
        deleteQuizzes();
        insertQuizzes(quizzes);
        insertLinks(links);
        insertQuestions(questions);
    }

    @Query("SELECT COUNT(*) FROM quizzes")
    public abstract int count();

    /** Un quiz după ID sau {@code null}. Se apelează de pe un fir secundar. */
    @Nullable
    @Query("SELECT * FROM quizzes WHERE id = :quizId")
    public abstract Quiz getQuiz(@NonNull String quizId);

    /** Un quiz cu categoriile lui (titlul din joc, rezultat și BottomSheet). */
    @Transaction
    @Query("SELECT * FROM quizzes WHERE id = :quizId")
    public abstract LiveData<QuizWithCategories> observeQuiz(@NonNull String quizId);

    /** Toate quiz-urile, în ordinea din fișier (lista categoriei General). */
    @Transaction
    @Query("SELECT * FROM quizzes ORDER BY sortOrder")
    public abstract LiveData<List<QuizWithCategories>> observeAll();

    /** Quiz-urile unei categorii, în ordinea din fișier. */
    @Transaction
    @Query("SELECT q.* FROM quizzes q INNER JOIN quiz_categories c ON c.quizId = q.id"
            + " WHERE c.categoryId = :categoryId ORDER BY q.sortOrder")
    public abstract LiveData<List<QuizWithCategories>> observeByCategory(@NonNull String categoryId);

    /** Numărul total de quiz-uri. */
    @Query("SELECT COUNT(*) FROM quizzes")
    public abstract LiveData<Integer> observeCount();

    /** Câte quiz-uri are fiecare categorie (General nu apare: ea le are pe toate). */
    @Query("SELECT categoryId, COUNT(*) AS quizCount FROM quiz_categories GROUP BY categoryId")
    public abstract LiveData<List<CategoryCount>> observeCategoryCounts();

    /**
     * Căutarea: quiz-urile al căror {@code searchKey} conține textul dat, deja normalizat (vezi
     * {@link com.example.myapplication.util.SearchText}), opțional doar dintr-o categorie.
     * Pentru {@code categoryId == null} se caută în toate quiz-urile.
     */
    @Transaction
    @Query("SELECT DISTINCT q.* FROM quizzes q LEFT JOIN quiz_categories c ON c.quizId = q.id"
            + " WHERE q.searchKey LIKE '%' || :text || '%' ESCAPE '\\'"
            + " AND (:categoryId IS NULL OR c.categoryId = :categoryId)"
            + " ORDER BY q.sortOrder")
    public abstract LiveData<List<QuizWithCategories>> search(@NonNull String text,
                                                             @Nullable String categoryId);

    /** Rezultatul lui {@link #observeCategoryCounts()}: un rând pe categorie. */
    public static class CategoryCount {
        @NonNull
        public String categoryId = "";
        public int quizCount;
    }
}
