package com.example.myapplication.ui.main;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.Category;

import java.util.Objects;

/**
 * Un element din grila ecranului principal: fie titlul unui grup („Genuri”, „Colecții”), fie
 * cardul unei categorii, cu numărul de quiz-uri și câte dintre ele a jucat utilizatorul.
 * Obiect imutabil, comparat de DiffUtil.
 */
public final class CategoryItem {

    /** Numărul de quiz-uri nu a fost încă citit din baza de date. */
    public static final int UNKNOWN_COUNT = -1;

    @NonNull
    private final Category.Group group;
    @Nullable
    private final Category category;
    private final int quizCount;
    private final int playedCount;

    private CategoryItem(@NonNull Category.Group group, @Nullable Category category, int quizCount,
                         int playedCount) {
        this.group = group;
        this.category = category;
        this.quizCount = quizCount;
        this.playedCount = playedCount;
    }

    /** Titlul unui grup, întins pe toată lățimea grilei. */
    @NonNull
    public static CategoryItem header(@NonNull Category.Group group) {
        return new CategoryItem(group, null, 0, 0);
    }

    /** Cardul unei categorii. */
    @NonNull
    public static CategoryItem category(@NonNull Category category, int quizCount, int playedCount) {
        return new CategoryItem(category.getGroup(), category, quizCount, playedCount);
    }

    public boolean isHeader() {
        return category == null;
    }

    @NonNull
    public Category.Group getGroup() {
        return group;
    }

    /** Categoria cardului; {@code null} pentru titlul unui grup. */
    @Nullable
    public Category getCategory() {
        return category;
    }

    /** Numărul de quiz-uri sau {@link #UNKNOWN_COUNT} cât timp se încarcă. */
    public int getQuizCount() {
        return quizCount;
    }

    public boolean isCountKnown() {
        return quizCount != UNKNOWN_COUNT;
    }

    /** Câte quiz-uri diferite din categorie a jucat utilizatorul. */
    public int getPlayedCount() {
        return playedCount;
    }

    /** Același element (titlul aceluiași grup sau cardul aceleiași categorii), pentru DiffUtil. */
    public boolean isSameAs(@NonNull CategoryItem other) {
        return group == other.group && Objects.equals(category, other.category);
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
        return quizCount == other.quizCount && playedCount == other.playedCount
                && group == other.group && Objects.equals(category, other.category);
    }

    @Override
    public int hashCode() {
        return Objects.hash(group, category, quizCount, playedCount);
    }
}
