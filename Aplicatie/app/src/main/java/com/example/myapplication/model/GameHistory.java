package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * O partidă jucată, salvată local (entitatea Room a tabelului {@value #TABLE}) și afișată în
 * profil.
 *
 * <p>Câmpul {@code uid} separă istoricul conturilor care folosesc același telefon; indexul pe
 * (uid, categoryId) grăbește istoricul și recordurile unui utilizator.</p>
 */
@Entity(tableName = GameHistory.TABLE, indices = {@Index({"uid", "categoryId"})})
public class GameHistory {

    public static final String TABLE = "game_history";

    @PrimaryKey(autoGenerate = true)
    private long id;
    private String uid;
    private String categoryId;
    private int questionCount;
    private int correctCount;
    private int score;
    /** Momentul partidei, în milisecunde (System.currentTimeMillis()). */
    private long playedAt;

    public GameHistory() {
    }

    @NonNull
    public static GameHistory of(@NonNull String uid, @NonNull String categoryId, int questionCount,
                                 int correctCount, int score, long playedAt) {
        GameHistory game = new GameHistory();
        game.uid = uid;
        game.categoryId = categoryId;
        game.questionCount = questionCount;
        game.correctCount = correctCount;
        game.score = score;
        game.playedAt = playedAt;
        return game;
    }

    /**
     * Punctajul mediu pe întrebare (scor ÷ număr de întrebări). După el se compară recordurile
     * din categorii, ca un quiz de 10 întrebări să poată fi comparat corect cu unul de 30.
     */
    public double getAverage() {
        return questionCount == 0 ? 0 : (double) score / questionCount;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    public void setQuestionCount(int questionCount) {
        this.questionCount = questionCount;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public void setCorrectCount(int correctCount) {
        this.correctCount = correctCount;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public long getPlayedAt() {
        return playedAt;
    }

    public void setPlayedAt(long playedAt) {
        this.playedAt = playedAt;
    }
}
