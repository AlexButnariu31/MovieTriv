package com.example.myapplication.model;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.ServerTimestamp;

import java.util.Date;

/**
 * Profilul public al unui utilizator, documentul Firestore {@code users/{uid}}.
 *
 * <p>Nu conține emailul, pentru că documentul este citit de toți utilizatorii în clasamentul
 * global (ordonat după {@code totalScore}). Emailul se ia din FirebaseAuth, doar pentru
 * utilizatorul curent.</p>
 *
 * <p>Firestore are nevoie de constructorul fără parametri și de getteri/setteri pentru
 * {@code documentSnapshot.toObject(UserProfile.class)}.</p>
 */
public class UserProfile {

    public static final String COLLECTION = "users";

    /** Completat automat la citire cu ID-ul documentului; nu se scrie în document. */
    @DocumentId
    private String uid;
    private String displayName;
    /** Suma scorurilor tuturor partidelor. */
    private long totalScore;
    private int gamesPlayed;
    /** Rămâne null la creare, iar Firestore pune ora serverului (FieldValue.serverTimestamp()). */
    @ServerTimestamp
    private Date createdAt;

    public UserProfile() {
    }

    /** Profilul unui cont nou, fără partide jucate. */
    @NonNull
    public static UserProfile newUser(@NonNull String displayName) {
        UserProfile profile = new UserProfile();
        profile.displayName = displayName;
        profile.totalScore = 0;
        profile.gamesPlayed = 0;
        return profile;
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

    public long getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(long totalScore) {
        this.totalScore = totalScore;
    }

    public int getGamesPlayed() {
        return gamesPlayed;
    }

    public void setGamesPlayed(int gamesPlayed) {
        this.gamesPlayed = gamesPlayed;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Date createdAt) {
        this.createdAt = createdAt;
    }
}
