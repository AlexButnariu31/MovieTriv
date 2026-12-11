package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.room.Embedded;
import androidx.room.Relation;

import java.util.ArrayList;
import java.util.List;

/**
 * Un quiz împreună cu ID-urile categoriilor lui, citite de Room din {@code quiz_categories}
 * (pentru etichetele din lista General și pentru iconița din BottomSheet-ul de start).
 */
public class QuizWithCategories {

    @Embedded
    @NonNull
    public Quiz quiz = new Quiz();

    @Relation(parentColumn = "id", entityColumn = "quizId", entity = QuizCategory.class,
            projection = {"categoryId"})
    @NonNull
    public List<String> categoryIds = new ArrayList<>();

    /** Categoriile cunoscute ale quiz-ului, în ordinea de pe ecranul principal. */
    @NonNull
    public List<Category> getCategories() {
        List<Category> categories = new ArrayList<>();
        for (Category category : Category.ALL) {
            if (categoryIds.contains(category.getId())) {
                categories.add(category);
            }
        }
        return categories;
    }

    /**
     * Prima categorie a quiz-ului (sau General, dacă nu are niciuna): de la ea vin iconița și
     * culoarea quiz-ului în liste.
     */
    @NonNull
    public Category getMainCategory() {
        return Category.mainOf(categoryIds);
    }
}
