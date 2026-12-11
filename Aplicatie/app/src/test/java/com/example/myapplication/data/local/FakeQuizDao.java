package com.example.myapplication.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.myapplication.model.Question;
import com.example.myapplication.model.Quiz;
import com.example.myapplication.model.QuizCategory;
import com.example.myapplication.model.QuizWithCategories;

import java.util.ArrayList;
import java.util.List;

/**
 * Un QuizDao fără bază de date, pentru testele unitare: ține minte ce interogare s-a cerut.
 * Metodele care întorc LiveData dau {@code null}, pentru că testele verifică doar alegerea
 * interogării, nu rezultatul ei.
 */
public class FakeQuizDao extends QuizDao {

    /** Interogările cerute, în ordine, de exemplu „all” sau „category:drama”. */
    public final List<String> calls = new ArrayList<>();

    @Override
    void insertQuizzes(@NonNull List<Quiz> quizzes) {
        calls.add("insertQuizzes");
    }

    @Override
    void insertLinks(@NonNull List<QuizCategory> links) {
        calls.add("insertLinks");
    }

    @Override
    void insertQuestions(@NonNull List<Question> questions) {
        calls.add("insertQuestions");
    }

    @Override
    void deleteQuestions() {
        calls.add("deleteQuestions");
    }

    @Override
    void deleteLinks() {
        calls.add("deleteLinks");
    }

    @Override
    void deleteQuizzes() {
        calls.add("deleteQuizzes");
    }

    @Override
    public int count() {
        return 0;
    }

    @Override
    public Quiz getQuiz(@NonNull String quizId) {
        return null;
    }

    @Override
    public LiveData<QuizWithCategories> observeQuiz(@NonNull String quizId) {
        calls.add("quiz:" + quizId);
        return null;
    }

    @Override
    public LiveData<List<QuizWithCategories>> observeAll() {
        calls.add("all");
        return null;
    }

    @Override
    public LiveData<List<QuizWithCategories>> observeByCategory(@NonNull String categoryId) {
        calls.add("category:" + categoryId);
        return null;
    }

    @Override
    public LiveData<Integer> observeCount() {
        return null;
    }

    @Override
    public LiveData<List<CategoryCount>> observeCategoryCounts() {
        return null;
    }

    @Override
    public LiveData<List<QuizWithCategories>> search(@NonNull String text,
                                                    @Nullable String categoryId) {
        calls.add("search:" + text + "|" + categoryId);
        return null;
    }
}
