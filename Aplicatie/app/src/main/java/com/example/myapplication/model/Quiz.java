package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

import java.util.Objects;

/**
 * Un quiz cu set fix de 10 întrebări, încărcat din assets/quizzes.json (entitatea Room a
 * tabelului {@value #TABLE}).
 *
 * <p>{@link #getId()} vine din fișier (de exemplu {@code comedy-90s-1}) și nu se schimbă: apare în
 * istoricul local, în recorduri și în documentele Firestore {@code bestScores/{uid}_{quizId}}.
 * Categoriile quiz-ului sunt în tabelul {@code quiz_categories} ({@link QuizCategory}), iar
 * întrebările în {@code questions}, cu poziția lor în joc.</p>
 *
 * <p>{@link #getSearchKey()} conține titlul și numele categoriilor, cu litere mici și fără
 * diacritice; îl calculează seeder-ul, pentru căutare. {@link #getSortOrder()} păstrează ordinea
 * din fișier.</p>
 */
@Entity(tableName = Quiz.TABLE)
public class Quiz {

    public static final String TABLE = "quizzes";

    /** Câte întrebări are fiecare quiz. */
    public static final int QUESTION_COUNT = 10;

    @PrimaryKey
    @NonNull
    private String id = "";
    private String title;
    private String description;
    /** Dificultatea medie: {@link Question#DIFFICULTY_EASY} … {@link Question#DIFFICULTY_HARD}. */
    private int difficulty;
    private String searchKey;
    private int sortOrder;

    public Quiz() {
    }

    @NonNull
    public static Quiz of(@NonNull String id, @NonNull String title, @NonNull String description,
                          int difficulty, int sortOrder) {
        Quiz quiz = new Quiz();
        quiz.id = id;
        quiz.title = title;
        quiz.description = description;
        quiz.difficulty = difficulty;
        quiz.searchKey = "";
        quiz.sortOrder = sortOrder;
        return quiz;
    }

    @NonNull
    public String getId() {
        return id;
    }

    public void setId(@NonNull String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(int difficulty) {
        this.difficulty = difficulty;
    }

    public String getSearchKey() {
        return searchKey;
    }

    public void setSearchKey(String searchKey) {
        this.searchKey = searchKey;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Quiz)) {
            return false;
        }
        Quiz other = (Quiz) o;
        return difficulty == other.difficulty && sortOrder == other.sortOrder && id.equals(other.id)
                && Objects.equals(title, other.title) && Objects.equals(description, other.description)
                && Objects.equals(searchKey, other.searchKey);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, description, difficulty, searchKey, sortOrder);
    }

    @NonNull
    @Override
    public String toString() {
        return "Quiz{" + id + '}';
    }
}
