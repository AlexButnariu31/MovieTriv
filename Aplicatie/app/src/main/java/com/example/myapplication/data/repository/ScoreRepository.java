package com.example.myapplication.data.repository;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;
import androidx.lifecycle.LiveData;

import com.example.myapplication.data.local.GameHistoryDao;
import com.example.myapplication.data.local.PendingRecords;
import com.example.myapplication.model.GameHistory;
import com.example.myapplication.model.LeaderboardEntry;
import com.example.myapplication.model.UserProfile;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;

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
 *   <li>trimite cea mai bună partidă locală din categorie în {@code bestScores/{uid}_{categoryId}},
 *   într-o tranzacție care înlocuiește recordul doar dacă punctajul mediu este mai bun.</li>
 * </ol>
 *
 * <p>Tranzacțiile au nevoie de server. Fără internet, categoria este notată în
 * {@link PendingRecords}, iar {@link #syncPendingRecords} trimite recordul când revine
 * conexiunea. Se trimite mereu cea mai bună partidă locală, nu doar ultima, ca un record făcut
 * offline să ajungă în clasament chiar dacă partidele de după el au fost mai slabe.</p>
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

        /**
         * Clasamentul online nu a putut fi actualizat acum (de obicei, fără internet). Recordul
         * rămâne în {@link PendingRecords} și va fi trimis mai târziu.
         */
        void onLeaderboardUpdateFailed();
    }

    private final GameHistoryDao historyDao;
    private final FirebaseFirestore db;
    private final PendingRecords pendingRecords;
    private final BooleanSupplier isOnline;
    private final Executor databaseExecutor;
    private final Executor mainExecutor;

    /**
     * @param isOnline spune dacă telefonul are internet acum (vezi
     *                 {@link com.example.myapplication.util.NetworkMonitor#isOnline()})
     */
    public ScoreRepository(@NonNull GameHistoryDao historyDao, @NonNull FirebaseFirestore db,
                           @NonNull PendingRecords pendingRecords, @NonNull BooleanSupplier isOnline,
                           @NonNull Executor databaseExecutor, @NonNull Executor mainExecutor) {
        this.historyDao = historyDao;
        this.db = db;
        this.pendingRecords = pendingRecords;
        this.isOnline = isOnline;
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
        addToUserTotals(game);
        databaseExecutor.execute(() -> {
            Double previousBest = historyDao.getBestAverage(game.getUid(), game.getCategoryId());
            historyDao.insert(game);
            boolean newRecord = isNewRecord(previousBest, game.getAverage());
            mainExecutor.execute(() -> listener.onSavedLocally(newRecord));
            submitLocalBest(game.getUid(), game.getCategoryId(), displayName,
                    listener::onLeaderboardUpdateFailed);
        });
    }

    /**
     * Trimite recordurile rămase netrimise ale utilizatorului (partide jucate fără internet).
     * Se apelează când revine conexiunea; poate fi apelată de pe orice fir.
     */
    public void syncPendingRecords(@NonNull String uid, @NonNull String displayName) {
        databaseExecutor.execute(() -> {
            for (String categoryId : pendingRecords.categoriesFor(uid)) {
                submitLocalBest(uid, categoryId, displayName, null);
            }
        });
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
     * Trimite în clasament cea mai bună partidă locală din categorie. Rulează pe firul bazei de
     * date; {@code onFailure} (dacă există) este apelat pe firul principal.
     */
    @WorkerThread
    private void submitLocalBest(@NonNull String uid, @NonNull String categoryId,
                                 @NonNull String displayName, @Nullable Runnable onFailure) {
        GameHistory best = historyDao.getBestGame(uid, categoryId);
        if (best == null) {
            pendingRecords.remove(uid, categoryId);
            return;
        }
        if (!isOnline.getAsBoolean()) {
            // fără internet tranzacția ar eșua abia după zeci de secunde: renunțăm imediat
            pendingRecords.add(uid, categoryId);
            if (onFailure != null) {
                mainExecutor.execute(onFailure);
            }
            return;
        }
        submitBestScore(best, LeaderboardEntry.fromGame(displayName, best), onFailure);
    }

    /**
     * Citește recordul din clasament și îl înlocuiește doar dacă partida {@code best} este mai
     * bună (punctaj mediu, apoi numărul de întrebări). Citirea și scrierea sunt într-o
     * tranzacție, ca două partide terminate aproape simultan să nu se suprascrie greșit.
     */
    private void submitBestScore(@NonNull GameHistory best, @NonNull LeaderboardEntry candidate,
                                 @Nullable Runnable onFailure) {
        String uid = candidate.getUid();
        String categoryId = candidate.getCategoryId();
        DocumentReference ref = db.collection(LeaderboardEntry.COLLECTION)
                .document(LeaderboardEntry.documentId(uid, categoryId));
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
                .addOnSuccessListener(updated -> {
                    Log.d(TAG, "Record în clasament actualizat: " + updated);
                    databaseExecutor.execute(() -> {
                        // dacă între timp s-a jucat offline o partidă și mai bună, categoria
                        // rămâne de trimis
                        GameHistory current = historyDao.getBestGame(uid, categoryId);
                        if (current == null || current.getId() == best.getId()) {
                            pendingRecords.remove(uid, categoryId);
                        }
                    });
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Recordul din clasament nu a putut fi verificat", e);
                    pendingRecords.add(uid, categoryId);
                    if (onFailure != null) {
                        onFailure.run();
                    }
                });
    }
}
