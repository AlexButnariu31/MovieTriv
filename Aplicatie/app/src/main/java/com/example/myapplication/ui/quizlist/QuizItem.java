package com.example.myapplication.ui.quizlist;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.Category;
import com.example.myapplication.model.Quiz;
import com.example.myapplication.model.QuizWithCategories;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Un rând din lista de quiz-uri: quiz-ul, categoriile lui și recordul personal (cel mai bun
 * punctaj mediu pe întrebare). Obiect imutabil, comparat de DiffUtil.
 */
public final class QuizItem {

    @NonNull
    private final Quiz quiz;
    @NonNull
    private final List<Category> categories;
    @NonNull
    private final Category mainCategory;
    @Nullable
    private final Double bestAverage;
    private final boolean showCategories;

    public QuizItem(@NonNull QuizWithCategories quiz, @Nullable Double bestAverage,
                    boolean showCategories) {
        this.quiz = quiz.quiz;
        this.categories = Collections.unmodifiableList(quiz.getCategories());
        this.mainCategory = quiz.getMainCategory();
        this.bestAverage = bestAverage;
        this.showCategories = showCategories;
    }

    @NonNull
    public Quiz getQuiz() {
        return quiz;
    }

    @NonNull
    public String getId() {
        return quiz.getId();
    }

    /** Categoriile quiz-ului, în ordinea de pe ecranul principal. */
    @NonNull
    public List<Category> getCategories() {
        return categories;
    }

    /** Prima categorie a quiz-ului: de la ea vin iconița și culoarea rândului. */
    @NonNull
    public Category getMainCategory() {
        return mainCategory;
    }

    /** Recordul personal sau {@code null} dacă utilizatorul nu a jucat încă acest quiz. */
    @Nullable
    public Double getBestAverage() {
        return bestAverage;
    }

    /**
     * Rândul își arată categoriile (în lista General, unde quiz-urile vin din toate
     * categoriile); într-o categorie anume ar repeta doar titlul ecranului.
     */
    public boolean isShowCategories() {
        return showCategories;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof QuizItem)) {
            return false;
        }
        QuizItem other = (QuizItem) o;
        return showCategories == other.showCategories && quiz.equals(other.quiz)
                && categories.equals(other.categories)
                && Objects.equals(bestAverage, other.bestAverage);
    }

    @Override
    public int hashCode() {
        return Objects.hash(quiz, categories, bestAverage, showCategories);
    }
}
