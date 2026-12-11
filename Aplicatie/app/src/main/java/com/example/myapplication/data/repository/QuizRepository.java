package com.example.myapplication.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.myapplication.data.local.QuestionDao;
import com.example.myapplication.data.local.QuizDao;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.Question;
import com.example.myapplication.model.QuizWithCategories;
import com.example.myapplication.util.SearchText;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;

/**
 * Quiz-urile și întrebările lor: lista unei categorii, un quiz anume, numărul de quiz-uri pe
 * categorie și cele 10 întrebări ale unui quiz, mereu în aceeași ordine.
 *
 * <p>Listele vin ca LiveData din Room. Întrebările unui quiz se citesc pe executorul bazei de
 * date (un singur fir, pe care rulează întâi
 * {@link com.example.myapplication.data.local.QuestionSeeder}, deci quiz-urile sunt deja
 * încărcate), iar rezultatul vine prin {@link ResultCallback} pe firul principal.</p>
 */
public class QuizRepository {

    private final QuizDao quizDao;
    private final QuestionDao questionDao;
    private final Executor databaseExecutor;
    private final Executor mainExecutor;

    public QuizRepository(@NonNull QuizDao quizDao, @NonNull QuestionDao questionDao,
                          @NonNull Executor databaseExecutor, @NonNull Executor mainExecutor) {
        this.quizDao = quizDao;
        this.questionDao = questionDao;
        this.databaseExecutor = databaseExecutor;
        this.mainExecutor = mainExecutor;
    }

    /** Quiz-urile unei categorii; pentru General, toate quiz-urile. */
    @NonNull
    public LiveData<List<QuizWithCategories>> observeQuizzes(@NonNull Category category) {
        return category.isAll() ? quizDao.observeAll() : quizDao.observeByCategory(category.getId());
    }

    /** Un quiz cu categoriile lui; valoarea este {@code null} dacă quiz-ul nu există. */
    @NonNull
    public LiveData<QuizWithCategories> observeQuiz(@NonNull String quizId) {
        return quizDao.observeQuiz(quizId);
    }

    /** Câte quiz-uri are fiecare categorie (fără General). */
    @NonNull
    public LiveData<List<QuizDao.CategoryCount>> observeCategoryCounts() {
        return quizDao.observeCategoryCounts();
    }

    /** Numărul total de quiz-uri (categoria General). */
    @NonNull
    public LiveData<Integer> observeQuizCount() {
        return quizDao.observeCount();
    }

    /**
     * Căutarea: quiz-urile al căror titlu sau ale căror categorii conțin textul dat, fără să
     * conteze majusculele și diacriticele. Pentru {@code category == null} sau General se caută
     * în toate quiz-urile; un text gol întoarce toate quiz-urile categoriei.
     */
    @NonNull
    public LiveData<List<QuizWithCategories>> search(@Nullable String text,
                                                    @Nullable Category category) {
        return quizDao.search(SearchText.escapeLike(SearchText.normalize(text)),
                category == null || category.isAll() ? null : category.getId());
    }

    /**
     * Cele 10 întrebări ale quiz-ului, în ordinea pozițiilor. Două încărcări ale aceluiași quiz
     * dau aceleași întrebări, în aceeași ordine. Lista este goală dacă quiz-ul nu există.
     */
    public void getQuizQuestions(@NonNull String quizId,
                                 @NonNull ResultCallback<List<Question>> callback) {
        databaseExecutor.execute(() -> {
            List<Question> questions = Collections.unmodifiableList(questionDao.getForQuiz(quizId));
            mainExecutor.execute(() -> callback.onResult(questions));
        });
    }
}
