package com.example.myapplication.data.repository;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;

import com.example.myapplication.data.local.GameHistoryDao;
import com.example.myapplication.model.GameHistory;
import com.example.myapplication.model.LeaderboardEntry;
import com.example.myapplication.model.UserProfile;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;
import java.util.concurrent.Executor;

/**
 * Scorurile utilizatorului: istoricul local din Room și scorurile din Firestore (etapa 7).
 *
 * <p>La finalul unei partide, {@link #saveGame} face trei lucruri:</p>
 * <ol>
 *   <li>salvează partida în Room (cu uid-ul utilizatorului) și spune dacă este un record
 *   personal în categorie;</li>
 *   <li>crește {@code totalScore} și {@code gamesPlayed} din {@code users/{uid}} cu
 *   {@link FieldValue#increment}; fără internet, Firestore păstrează scrierea în coadă și o
 *   trimite mai târziu;</li>
 *   <li>actualizează {@code bestScores/{uid}_{categoryId}} într-o tranzacție, doar dacă partida
 *   are un punctaj mediu mai bun. Tranzacțiile au nevoie de server, deci fără internet acest pas
 *   eșuează și este raportat prin {@link SaveListener#onLeaderboardUpdateFailed()}.</li>
 * </ol>
 */
public class ScoreRepository {

    private static final String TAG = "ScoreRepository";

    /** Câte partide apar în profil. */
    public static final int RECENT_GAMES = 10;

    /** Rezultatul salvării unei partide, primit pe firul principal. */
    public interface SaveListener {
        /**
         * Partida este salvată local. {@code newRecord} este adevărat când punctajul ei mediu
         * pe întrebare îl depășește pe al tuturor partidelor anterioare din categorie (sau când
         * este prima partidă din categorie).
         */
        void onSavedLocally(boolean newRecord);

        /** Recordul din clasamentul online nu a putut fi verificat (de obicei, fără internet). */
        void onLeaderboardUpdateFailed();
    }

    private final GameHistoryDao historyDao;
    private final FirebaseFirestore db;
    private final Executor databaseExecutor;
    private final Executor mainExecutor;

    public ScoreRepository(@NonNull GameHistoryDao historyDao, @NonNull FirebaseFirestore db,
                           @NonNull Executor databaseExecutor, @NonNull Executor mainExecutor) {
        this.historyDao = historyDao;
        this.db = db;
        this.databaseExecutor = databaseExecutor;
        this.mainExecutor = mainExecutor;
    }

    /**
     * Cel mai bun punctaj mediu pe întrebare în fiecare categorie jucată. Room actualizează
     * singur LiveData-ul când se salvează sau se șterge o partidă.
     */
    @NonNull
    public LiveData<List<GameHistoryDao.CategoryBest>> observeBestAverages(@NonNull String uid) {
        return historyDao.observeBestAverages(uid);
    }

    /** Ultimele {@link #RECENT_GAMES} partide ale utilizatorului, pentru profil. */
    @NonNull
    public LiveData<List<GameHistory>> observeRecentGames(@NonNull String uid) {
        return historyDao.observeRecentGames(uid, RECENT_GAMES);
    }

    /**
     * Șterge partidele locale ale utilizatorului dintr-o categorie. Clasamentul din cloud nu
     * este atins. Callback-ul primește numărul de partide șterse.
     */
    public void resetHistory(@NonNull String uid, @NonNull String categoryId,
                             @NonNull ResultCallback<Integer> callback) {
        databaseExecutor.execute(() -> {
            int deleted = historyDao.deleteHistory(uid, categoryId);
            mainExecutor.execute(() -> callback.onResult(deleted));
        });
    }

    /**
     * Salvează o partidă terminată: local, în totalul utilizatorului și, dacă este cazul, ca
     * record în clasamentul categoriei. {@code displayName} apare în clasament.
     */
    public void saveGame(@NonNull GameHistory game, @NonNull String displayName,
                         @NonNull SaveListener listener) {
        databaseExecutor.execute(() -> {
            Double previousBest = historyDao.getBestAverage(game.getUid(), game.getCategoryId());
            historyDao.insert(game);
            boolean newRecord = isNewRecord(previousBest, game.getAverage());
            mainExecutor.execute(() -> listener.onSavedLocally(newRecord));
        });
        addToUserTotals(game);
        submitBestScore(LeaderboardEntry.fromGame(displayName, game), listener);
    }

    /** Partida este record dacă nu există una anterioară sau dacă media ei este mai mare. */
    static boolean isNewRecord(@Nullable Double previousBest, double average) {
        return previousBest == null || average > previousBest;
    }

    private void addToUserTotals(@NonNull GameHistory game) {
        db.collection(UserProfile.COLLECTION).document(game.getUid())
                .update("totalScore", FieldValue.increment(game.getScore()),
                        "gamesPlayed", FieldValue.increment(1))
                .addOnFailureListener(e -> Log.w(TAG, "Totalul utilizatorului nu a fost actualizat", e));
    }

    /**
     * Citește recordul din clasament și îl înlocuiește doar dacă partida nouă este mai bună
     * (punctaj mediu, apoi numărul de întrebări). Citirea și scrierea sunt într-o tranzacție,
     * ca două partide terminate aproape simultan să nu se suprascrie greșit.
     */
    private void submitBestScore(@NonNull LeaderboardEntry candidate,
                                 @NonNull SaveListener listener) {
        DocumentReference ref = db.collection(LeaderboardEntry.COLLECTION)
                .document(LeaderboardEntry.documentId(candidate.getUid(), candidate.getCategoryId()));
        db.runTransaction(transaction -> {
                    DocumentSnapshot snapshot = transaction.get(ref);
                    LeaderboardEntry current = snapshot.exists()
                            ? snapshot.toObject(LeaderboardEntry.class)
                            : null;
                    if (current != null && !candidate.isBetterThan(current)) {
                        return false;
                    }
                    transaction.set(ref, candidate);
                    return true;
                })
                .addOnSuccessListener(updated -> Log.d(TAG, "Record în clasament actualizat: " + updated))
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Recordul din clasament nu a putut fi verificat", e);
                    listener.onLeaderboardUpdateFailed();
                });
    }
}
