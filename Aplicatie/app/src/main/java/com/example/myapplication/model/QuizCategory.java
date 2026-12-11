package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

/**
 * Legătura dintre un quiz și o categorie (entitatea Room a tabelului {@value #TABLE}). Un quiz
 * are 1–3 rânduri aici; {@link Category#GENERAL} nu apare, pentru că lista ei conține oricum
 * toate quiz-urile.
 *
 * <p>Cheia este perechea (quizId, categoryId); indexul pe {@code categoryId} grăbește lista de
 * quiz-uri a unei categorii.</p>
 */
@Entity(tableName = QuizCategory.TABLE,
        primaryKeys = {"quizId", "categoryId"},
        indices = {@Index("categoryId")},
        foreignKeys = @ForeignKey(entity = Quiz.class, parentColumns = "id", childColumns = "quizId",
                onDelete = ForeignKey.CASCADE))
public class QuizCategory {

    public static final String TABLE = "quiz_categories";

    @NonNull
    private String quizId = "";
    @NonNull
    private String categoryId = "";

    public QuizCategory() {
    }

    @NonNull
    public static QuizCategory of(@NonNull String quizId, @NonNull String categoryId) {
        QuizCategory link = new QuizCategory();
        link.quizId = quizId;
        link.categoryId = categoryId;
        return link;
    }

    @NonNull
    public String getQuizId() {
        return quizId;
    }

    public void setQuizId(@NonNull String quizId) {
        this.quizId = quizId;
    }

    @NonNull
    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(@NonNull String categoryId) {
        this.categoryId = categoryId;
    }
}
