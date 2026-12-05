package com.example.myapplication.ui.main;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.Category;

import java.util.Objects;

/**
 * Un card din grila de categorii: categoria, câte întrebări are și recordul personal
 * (cel mai bun punctaj mediu pe întrebare). Obiect imutabil, comparat de DiffUtil.
 */
public final class CategoryItem {

    /** Numărul de întrebări nu a fost încă citit din baza de date. */
    public static final int UNKNOWN_COUNT = -1;

    @NonNull
    private final Category category;
    private final int questionCount;
    @Nullable
    private final Double bestAverage;

    public CategoryItem(@NonNull Category category, int questionCount, @Nullable Double bestAverage) {
        this.category = category;
        this.questionCount = questionCount;
        this.bestAverage = bestAverage;
    }

    @NonNull
    public Category getCategory() {
        return category;
    }

    /** Numărul de întrebări sau {@link #UNKNOWN_COUNT} cât timp se încarcă. */
    public int getQuestionCount() {
        return questionCount;
    }

    public boolean isCountKnown() {
        return questionCount != UNKNOWN_COUNT;
    }

    /** Recordul personal sau {@code null} dacă utilizatorul nu a jucat încă această categorie. */
    @Nullable
    public Double getBestAverage() {
        return bestAverage;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CategoryItem)) {
            return false;
        }
        CategoryItem other = (CategoryItem) o;
        return questionCount == other.questionCount && category.equals(other.category)
                && Objects.equals(bestAverage, other.bestAverage);
    }

    @Override
    public int hashCode() {
        return Objects.hash(category, questionCount, bestAverage);
    }
}
