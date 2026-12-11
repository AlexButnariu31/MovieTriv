package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

import java.util.Arrays;
import java.util.List;

/**
 * O întrebare cu 4 variante de răspuns, încărcată din assets/quizzes.json.
 *
 * <p>Fiecare întrebare aparține unui singur quiz ({@link #getQuizId()}) și are o poziție fixă în
 * el ({@link #getPosition()}, 0–9): jocul le afișează în ordinea pozițiilor.</p>
 *
 * <p>Este entitatea Room a tabelului {@value #TABLE}. Room folosește constructorul fără parametri
 * și setterii; pentru crearea în cod se folosește {@link #of}. Indexul pe {@code quizId} grăbește
 * citirea întrebărilor unui quiz.</p>
 */
@Entity(tableName = Question.TABLE,
        indices = {@Index("quizId")},
        foreignKeys = @ForeignKey(entity = Quiz.class, parentColumns = "id", childColumns = "quizId",
                onDelete = ForeignKey.CASCADE))
public class Question {

    public static final String TABLE = "questions";

    public static final int OPTION_COUNT = 4;

    public static final int DIFFICULTY_EASY = 1;
    public static final int DIFFICULTY_MEDIUM = 2;
    public static final int DIFFICULTY_HARD = 3;

    /** Valorile câmpului „source” din quizzes.json. */
    public static final String SOURCE_ORIGINAL = "original";
    public static final String SOURCE_OPENTDB = "opentdb";

    @PrimaryKey(autoGenerate = true)
    private long id;
    @NonNull
    private String quizId = "";
    private int position;
    private String text;
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private int correctIndex;
    private int difficulty;
    private String source;

    public Question() {
    }

    /**
     * Creează o întrebare și verifică datele: exact 4 variante și un index corect între 0 și 3.
     */
    @NonNull
    public static Question of(@NonNull String quizId, int position, @NonNull String text,
                              @NonNull List<String> options, int correctIndex, int difficulty,
                              @NonNull String source) {
        if (options.size() != OPTION_COUNT) {
            throw new IllegalArgumentException("O întrebare trebuie să aibă exact " + OPTION_COUNT
                    + " variante: " + text);
        }
        if (correctIndex < 0 || correctIndex >= OPTION_COUNT) {
            throw new IllegalArgumentException("Index corect invalid (" + correctIndex + "): " + text);
        }
        Question q = new Question();
        q.quizId = quizId;
        q.position = position;
        q.text = text;
        q.optionA = options.get(0);
        q.optionB = options.get(1);
        q.optionC = options.get(2);
        q.optionD = options.get(3);
        q.correctIndex = correctIndex;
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

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    @NonNull
    public String getQuizId() {
        return quizId;
    }

    public void setQuizId(@NonNull String quizId) {
        this.quizId = quizId;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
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
        return "Question{id=" + id + ", quiz=" + quizId + ", position=" + position + ", text='"
                + text + "'}";
    }
}
