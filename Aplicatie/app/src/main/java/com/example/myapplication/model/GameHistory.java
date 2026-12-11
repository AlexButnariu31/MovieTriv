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
 * (uid, quizId) grăbește istoricul și recordurile unui utilizator. {@code quizId} este ID-ul
 * quiz-ului jucat ({@link Quiz#getId()}).</p>
 */
@Entity(tableName = GameHistory.TABLE, indices = {@Index({"uid", "quizId"})})
public class GameHistory {

    public static final String TABLE = "game_history";

    @PrimaryKey(autoGenerate = true)
    private long id;
    private String uid;
    private String quizId;
    private int questionCount;
    private int correctCount;
    private int score;
    /** Momentul partidei, în milisecunde (System.currentTimeMillis()). */
    private long playedAt;

    public GameHistory() {
    }

    @NonNull
    public static GameHistory of(@NonNull String uid, @NonNull String quizId, int questionCount,
                                 int correctCount, int score, long playedAt) {
        GameHistory game = new GameHistory();
        game.uid = uid;
        game.quizId = quizId;
        game.questionCount = questionCount;
        game.correctCount = correctCount;
        game.score = score;
        game.playedAt = playedAt;
        return game;
    }

    /**
     * Punctajul mediu pe întrebare (scor ÷ număr de întrebări). După el se compară recordurile;
     * toate quiz-urile au acum 10 întrebări, deci ordinea este aceeași ca după scor.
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

    public String getQuizId() {
        return quizId;
    }

    public void setQuizId(String quizId) {
        this.quizId = quizId;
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
