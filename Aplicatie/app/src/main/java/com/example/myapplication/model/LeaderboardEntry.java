package com.example.myapplication.model;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/**
 * Recordul unui utilizator într-o categorie, documentul Firestore
 * {@code bestScores/{uid}_{categoryId}}, folosit în clasamentul pe categorie.
 *
 * <p>Există un singur document pentru fiecare utilizator și categorie; se actualizează doar la
 * record nou, adică atunci când punctajul mediu pe întrebare ({@link #getAverage()}) crește.
 * Clasamentul global nu folosește această clasă: el citește colecția {@code users}
 * ({@link UserProfile}).</p>
 */
public class LeaderboardEntry {

    public static final String COLLECTION = "bestScores";

    private String uid;
    private String displayName;
    private String categoryId;
    /** Scor ÷ număr de întrebări; criteriul principal de ordonare. */
    private double average;
    private int score;
    /** Criteriul de departajare la punctaj mediu egal: câștigă partida mai lungă. */
    private int questionCount;
    @ServerTimestamp
    private Date updatedAt;

    public LeaderboardEntry() {
    }

    /** Recordul construit dintr-o partidă tocmai terminată. */
    @NonNull
    public static LeaderboardEntry fromGame(@NonNull String displayName, @NonNull GameHistory game) {
        LeaderboardEntry entry = new LeaderboardEntry();
        entry.uid = game.getUid();
        entry.displayName = displayName;
        entry.categoryId = game.getCategoryId();
        entry.average = game.getAverage();
        entry.score = game.getScore();
        entry.questionCount = game.getQuestionCount();
        return entry;
    }

    /** ID-ul documentului: câte unul pentru fiecare pereche utilizator–categorie. */
    @NonNull
    public static String documentId(@NonNull String uid, @NonNull String categoryId) {
        return uid + "_" + categoryId;
    }

    /** Spune dacă acest record îl bate pe {@code other} (punctaj mediu, apoi lungimea quiz-ului). */
    public boolean isBetterThan(@NonNull LeaderboardEntry other) {
        if (average != other.average) {
            return average > other.average;
        }
        return questionCount > other.questionCount;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(String categoryId) {
        this.categoryId = categoryId;
    }

    public double getAverage() {
        return average;
    }

    public void setAverage(double average) {
        this.average = average;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    public void setQuestionCount(int questionCount) {
        this.questionCount = questionCount;
    }

    public Date getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Date updatedAt) {
        this.updatedAt = updatedAt;
    }
}
