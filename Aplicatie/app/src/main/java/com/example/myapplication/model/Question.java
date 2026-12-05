package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.Arrays;
import java.util.List;

/**
 * O întrebare de quiz cu 4 variante de răspuns, încărcată din assets/questions.json.
 *
 * <p>O întrebare poate face parte din mai multe categorii în același timp (de exemplu, gen și
 * deceniu); apartenența se calculează din {@link #getGenre()}, {@link #getYear()} și
 * {@link #getActor()} – vezi {@link Category#matches(Question)}.</p>
 *
 * <p>Este entitatea Room a tabelului {@value #TABLE}. Room folosește constructorul fără parametri
 * și setterii; pentru crearea în cod se folosește {@link #of}. Indecșii pe gen și an grăbesc
 * filtrele categoriilor.</p>
 */
@Entity(tableName = Question.TABLE, indices = {@Index("genre"), @Index("year")})
public class Question {

    public static final String TABLE = "questions";

    public static final int OPTION_COUNT = 4;

    public static final int DIFFICULTY_EASY = 1;
    public static final int DIFFICULTY_MEDIUM = 2;
    public static final int DIFFICULTY_HARD = 3;

    /** Valorile câmpului „source” din questions.json. */
    public static final String SOURCE_ORIGINAL = "original";
    public static final String SOURCE_OPENTDB = "opentdb";

    @PrimaryKey(autoGenerate = true)
    private long id;
    private String text;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private int correctIndex;
    private String genre;
    private int year;
    @Nullable
    private String actor;
    private int difficulty;
    private String source;

    public Question() {
    }

    /**
     * Creează o întrebare și verifică datele: exact 4 variante și un index corect între 0 și 3.
     */
    @NonNull
    public static Question of(@NonNull String text, @NonNull List<String> options, int correctIndex,
                              @NonNull String genre, int year, @Nullable String actor,
                              int difficulty, @NonNull String source) {
        if (options.size() != OPTION_COUNT) {
            throw new IllegalArgumentException("O întrebare trebuie să aibă exact " + OPTION_COUNT
                    + " variante: " + text);
        }
        if (correctIndex < 0 || correctIndex >= OPTION_COUNT) {
            throw new IllegalArgumentException("Index corect invalid (" + correctIndex + "): " + text);
        }
        Question q = new Question();
        q.text = text;
        q.optionA = options.get(0);
        q.optionB = options.get(1);
        q.optionC = options.get(2);
        q.optionD = options.get(3);
        q.correctIndex = correctIndex;
        q.genre = genre;
        q.year = year;
        q.actor = actor;
        q.difficulty = difficulty;
        q.source = source;
        return q;
    }

    /** Variantele în ordinea A, B, C, D. */
    @NonNull
    public List<String> getOptions() {
        return Arrays.asList(optionA, optionB, optionC, optionD);
    }

    @NonNull
    public String getCorrectAnswer() {
        return getOptions().get(correctIndex);
    }

    public boolean isCorrect(int optionIndex) {
        return optionIndex == correctIndex;
    }

    public boolean hasActor() {
        return actor != null && !actor.isEmpty();
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public String getOptionA() {
        return optionA;
    }

    public void setOptionA(String optionA) {
        this.optionA = optionA;
    }

    public String getOptionB() {
        return optionB;
    }

    public void setOptionB(String optionB) {
        this.optionB = optionB;
    }

    public String getOptionC() {
        return optionC;
    }

    public void setOptionC(String optionC) {
        this.optionC = optionC;
    }

    public String getOptionD() {
        return optionD;
    }

    public void setOptionD(String optionD) {
        this.optionD = optionD;
    }

    public int getCorrectIndex() {
        return correctIndex;
    }

    public void setCorrectIndex(int correctIndex) {
        this.correctIndex = correctIndex;
    }

    public String getGenre() {
        return genre;
    }

    public void setGenre(String genre) {
        this.genre = genre;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    @Nullable
    public String getActor() {
        return actor;
    }

    public void setActor(@Nullable String actor) {
        this.actor = actor;
    }

    public int getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(int difficulty) {
        this.difficulty = difficulty;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    @NonNull
    @Override
    public String toString() {
        return "Question{id=" + id + ", text='" + text + "', genre=" + genre + ", year=" + year + '}';
    }
}
