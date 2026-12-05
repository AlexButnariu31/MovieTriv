package com.example.myapplication.data.repository;

import androidx.annotation.NonNull;

import com.example.myapplication.data.local.QuestionDao;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.Question;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

/**
 * Întrebările pentru joc (taskul 18): N întrebări aleatorii dintr-o categorie și numărul de
 * întrebări disponibile în fiecare categorie.
 *
 * <p>Interogările rulează pe executorul bazei de date (un singur fir, pe care rulează întâi
 * {@link com.example.myapplication.data.local.QuestionSeeder}, deci întrebările sunt deja
 * încărcate), iar rezultatul vine prin {@link ResultCallback} pe firul principal.</p>
 */
public class QuestionRepository {

    /** Numărul de întrebări dintr-o partidă: 10, 15, 20, 25 sau 30 (Slider-ul din 5 în 5). */
    public static final int MIN_QUESTIONS = 10;
    public static final int MAX_QUESTIONS = 30;
    public static final int QUESTIONS_STEP = 5;

    private final QuestionDao dao;
    private final Executor databaseExecutor;
    private final Executor mainExecutor;

    public QuestionRepository(@NonNull QuestionDao dao, @NonNull Executor databaseExecutor,
                              @NonNull Executor mainExecutor) {
        this.dao = dao;
        this.databaseExecutor = databaseExecutor;
        this.mainExecutor = mainExecutor;
    }

    /** Spune dacă un quiz poate avea {@code count} întrebări (între 10 și 30). */
    public static boolean isValidQuestionCount(int count) {
        return count >= MIN_QUESTIONS && count <= MAX_QUESTIONS;
    }

    /**
     * Cel mai mare număr de întrebări care se poate alege pe Slider când categoria are
     * {@code available} întrebări: multiplu de 5, între 10 și 30. Întoarce 0 dacă nu se poate
     * juca deloc (mai puțin de 10 întrebări).
     */
    public static int maxQuestionCount(int available) {
        int max = Math.min(available, MAX_QUESTIONS);
        if (max < MIN_QUESTIONS) {
            return 0;
        }
        return max - (max - MIN_QUESTIONS) % QUESTIONS_STEP;
    }

    /**
     * Aduce o valoare (de exemplu, ultima folosită) pe o poziție validă a Slider-ului:
     * între 10 și {@link #maxQuestionCount(int)}, din 5 în 5. Întoarce 0 dacă nu se poate juca.
     */
    public static int clampQuestionCount(int value, int available) {
        int max = maxQuestionCount(available);
        if (max == 0) {
            return 0;
        }
        int clamped = Math.max(MIN_QUESTIONS, Math.min(value, max));
        return clamped - (clamped - MIN_QUESTIONS) % QUESTIONS_STEP;
    }

    /**
     * {@code count} întrebări diferite, alese aleatoriu din categorie. Dacă baza are mai puține,
     * se întorc toate (cu baza actuală, fiecare categorie are cel puțin 30).
     *
     * @throws IllegalArgumentException dacă {@code count} nu este între 10 și 30
     */
    public void getRandomQuestions(@NonNull Category category, int count,
                                   @NonNull ResultCallback<List<Question>> callback) {
        if (!isValidQuestionCount(count)) {
            throw new IllegalArgumentException("Un quiz are între " + MIN_QUESTIONS + " și "
                    + MAX_QUESTIONS + " întrebări, nu " + count);
        }
        databaseExecutor.execute(() -> {
            List<Question> questions = Collections.unmodifiableList(dao.getRandomFor(category, count));
            mainExecutor.execute(() -> callback.onResult(questions));
        });
    }

    /** Numărul de întrebări din fiecare categorie, după ID, în ordinea din {@link Category#ALL}. */
    public void getQuestionCounts(@NonNull ResultCallback<Map<String, Integer>> callback) {
        databaseExecutor.execute(() -> {
            Map<String, Integer> counts = new LinkedHashMap<>();
            for (Category category : Category.ALL) {
                counts.put(category.getId(), dao.countFor(category));
            }
            Map<String, Integer> result = Collections.unmodifiableMap(counts);
            mainExecutor.execute(() -> callback.onResult(result));
        });
    }
}
