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
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Scorurile utilizatorului: istoricul local din Room și scorurile din Firestore.
 *
 * <p>La finalul unei partide, {@link #saveGame} face trei lucruri:</p>
 * <ol>
 *   <li>salvează partida în Room (cu uid-ul utilizatorului) și spune dacă este un record
 *   personal în quiz;</li>
 *   <li>crește {@code gamesPlayed} din {@code users/{uid}} cu {@link FieldValue#increment};
 *   fără internet, Firestore păstrează scrierea în coadă și o trimite mai târziu;</li>
 *   <li>trimite cea mai bună partidă locală din quiz în {@code bestScores/{uid}_{quizId}}, într-o
 *   tranzacție care înlocuiește recordul doar dacă punctajul mediu este mai bun.</li>
 * </ol>
 *
 * <p>Scorul total ({@code totalScore}) este suma recordurilor: în aceeași tranzacție, un record
 * nou îl crește doar cu diferența față de recordul vechi al quiz-ului. Așa, rejucarea aceluiași
 * quiz nu umflă clasamentul global, iar o partidă mai slabă nu îl schimbă deloc.</p>
 *
 * <p>Tranzacțiile au nevoie de server. Fără internet, quiz-ul este notat în
 * {@link PendingRecords}, iar {@link #syncPendingRecords} trimite recordul (și diferența de
 * scor) când revine conexiunea. Se trimite mereu cea mai bună partidă locală, nu doar ultima, ca
 * un record făcut offline să ajungă în clasament chiar dacă partidele de după el au fost mai
 * slabe.</p>
 */
public class ScoreRepository {

    private static final String TAG = "ScoreRepository";

    /** Câte partide apar în profil. */
    public static final int RECENT_GAMES = 10;

    /** Rezultatul salvării unei partide, primit pe firul principal. */
    public interface SaveListener {
        /**
         * Partida este salvată local. {@code newRecord} este adevărat când punctajul ei mediu
         * pe întrebare îl depășește pe al tuturor partidelor anterioare din quiz (sau când este
         * prima partidă din quiz).
         */
        void onSavedLocally(boolean newRecord);

        /**
         * Clasamentul online nu a putut fi actualizat acum. Recordul rămâne în
         * {@link PendingRecords} și va fi trimis mai târziu. {@code offline} este adevărat când
         * lipsește internetul și fals când serverul a refuzat scrierea (de exemplu, regulile
         * Firestore nu o permit).
         */
        void onLeaderboardUpdateFailed(boolean offline);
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
     * Cel mai bun punctaj mediu pe întrebare în fiecare quiz jucat. Room actualizează singur
     * LiveData-ul când se salvează sau se șterge o partidă.
     */
    @NonNull
    public LiveData<List<GameHistoryDao.QuizBest>> observeBestAverages(@NonNull String uid) {
        return historyDao.observeBestAverages(uid);
    }

    /** Recordul utilizatorului într-un quiz ({@code null} dacă nu l-a jucat). */
    @NonNull
    public LiveData<Double> observeBestAverage(@NonNull String uid, @NonNull String quizId) {
        return historyDao.observeBestAverage(uid, quizId);
    }

    /** Câte quiz-uri diferite a jucat utilizatorul în fiecare categorie. */
    @NonNull
    public LiveData<List<GameHistoryDao.CategoryPlayed>> observePlayedPerCategory(@NonNull String uid) {
        return historyDao.observePlayedPerCategory(uid);
    }

    /** Câte quiz-uri diferite a jucat utilizatorul, în total. */
    @NonNull
    public LiveData<Integer> observePlayedQuizCount(@NonNull String uid) {
        return historyDao.observePlayedQuizCount(uid);
    }

    /** Media pe întrebare a tuturor partidelor locale ({@code null} fără partide). */
    @NonNull
    public LiveData<Double> observeAveragePerQuestion(@NonNull String uid) {
        return historyDao.observeAveragePerQuestion(uid);
    }

    /** Ultimele {@link #RECENT_GAMES} partide ale utilizatorului, cu titlul quiz-ului, pentru profil. */
    @NonNull
    public LiveData<List<GameHistoryDao.GameWithQuiz>> observeRecentGames(@NonNull String uid) {
        return historyDao.observeRecentGames(uid, RECENT_GAMES);
    }

    /**
     * Șterge partidele locale ale utilizatorului dintr-un quiz. Clasamentul din cloud nu este
     * atins. Callback-ul primește numărul de partide șterse.
     */
    public void resetHistory(@NonNull String uid, @NonNull String quizId,
                             @NonNull ResultCallback<Integer> callback) {
        databaseExecutor.execute(() -> {
            int deleted = historyDao.deleteHistory(uid, quizId);
            mainExecutor.execute(() -> callback.onResult(deleted));
        });
    }

    /**
     * Salvează o partidă terminată: local, în numărul de partide al utilizatorului și, dacă
     * este cazul, ca record în clasamentul quiz-ului. {@code displayName} apare în clasament.
     */
    public void saveGame(@NonNull GameHistory game, @NonNull String displayName,
                         @NonNull SaveListener listener) {
        countGame(game.getUid());
        databaseExecutor.execute(() -> {
            Double previousBest = historyDao.getBestAverage(game.getUid(), game.getQuizId());
            historyDao.insert(game);
            boolean newRecord = isNewRecord(previousBest, game.getAverage());
            mainExecutor.execute(() -> listener.onSavedLocally(newRecord));
            submitLocalBest(game.getUid(), game.getQuizId(), displayName,
                    listener::onLeaderboardUpdateFailed);
        });
    }

    /**
     * Trimite recordurile rămase netrimise ale utilizatorului (partide jucate fără internet).
     * Se apelează când revine conexiunea; poate fi apelată de pe orice fir.
     */
    public void syncPendingRecords(@NonNull String uid, @NonNull String displayName) {
        databaseExecutor.execute(() -> {
            for (String quizId : pendingRecords.quizzesFor(uid)) {
                submitLocalBest(uid, quizId, displayName, null);
            }
        });
    }

    /** Partida este record dacă nu există una anterioară sau dacă media ei este mai mare. */
    static boolean isNewRecord(@Nullable Double previousBest, double average) {
        return previousBest == null || average > previousBest;
    }

    /**
     * Cu cât crește scorul total când recordul {@code current} (sau niciun record) este înlocuit
     * de {@code candidate}: diferența dintre scoruri, niciodată negativă.
     */
    static long totalIncrease(@Nullable LeaderboardEntry current, @NonNull LeaderboardEntry candidate) {
        long previous = current == null ? 0 : current.getScore();
        return Math.max(0, candidate.getScore() - previous);
    }

    private void countGame(@NonNull String uid) {
        db.collection(UserProfile.COLLECTION).document(uid)
                .update("gamesPlayed", FieldValue.increment(1))
                .addOnFailureListener(e -> Log.w(TAG, "Numărul de partide nu a fost actualizat", e));
    }

    /**
     * Trimite în clasament cea mai bună partidă locală din quiz. Rulează pe firul bazei de date;
     * {@code onFailure} (dacă există) este apelat pe firul principal și primește {@code true}
     * dacă recordul nu a plecat din lipsă de internet.
     */
    @WorkerThread
    private void submitLocalBest(@NonNull String uid, @NonNull String quizId,
                                 @NonNull String displayName,
                                 @Nullable Consumer<Boolean> onFailure) {
        GameHistory best = historyDao.getBestGame(uid, quizId);
        if (best == null) {
            pendingRecords.remove(uid, quizId);
            return;
        }
        if (!isOnline.getAsBoolean()) {
            // fără internet tranzacția ar eșua abia după zeci de secunde: renunțăm imediat
            pendingRecords.add(uid, quizId);
            if (onFailure != null) {
                mainExecutor.execute(() -> onFailure.accept(true));
            }
            return;
        }
        submitBestScore(best, LeaderboardEntry.fromGame(displayName, best), onFailure);
    }

    /**
     * Citește recordul din clasament și îl înlocuiește doar dacă partida {@code best} este mai
     * bună (punctaj mediu, apoi numărul de întrebări); în același timp, scorul total crește cu
     * diferența față de recordul vechi. Citirea și scrierile sunt într-o tranzacție, ca două
     * partide terminate aproape simultan să nu se suprascrie greșit și să nu adune de două ori.
     */
    private void submitBestScore(@NonNull GameHistory best, @NonNull LeaderboardEntry candidate,
                                 @Nullable Consumer<Boolean> onFailure) {
        String uid = candidate.getUid();
        String quizId = candidate.getQuizId();
        DocumentReference ref = db.collection(LeaderboardEntry.COLLECTION)
                .document(LeaderboardEntry.documentId(uid, quizId));
        DocumentReference user = db.collection(UserProfile.COLLECTION).document(uid);
        db.runTransaction(transaction -> {
                    DocumentSnapshot snapshot = transaction.get(ref);
                    LeaderboardEntry current = snapshot.exists()
                            ? snapshot.toObject(LeaderboardEntry.class)
                            : null;
                    if (current != null && !candidate.isBetterThan(current)) {
                        return false;
                    }
                    transaction.set(ref, candidate);
                    long increase = totalIncrease(current, candidate);
                    if (increase > 0) {
                        transaction.update(user, "totalScore", FieldValue.increment(increase));
                    }
                    return true;
                })
                .addOnSuccessListener(updated -> {
                    Log.d(TAG, "Record în clasament actualizat: " + updated);
                    databaseExecutor.execute(() -> {
                        // dacă între timp s-a jucat offline o partidă și mai bună, quiz-ul
                        // rămâne de trimis
                        GameHistory current = historyDao.getBestGame(uid, quizId);
                        if (current == null || current.getId() == best.getId()) {
                            pendingRecords.remove(uid, quizId);
                        }
                    });
                })
                .addOnFailureListener(e -> {
                    Log.w(TAG, "Recordul din clasament nu a putut fi verificat", e);
                    pendingRecords.add(uid, quizId);
                    if (onFailure != null) {
                        onFailure.accept(isConnectionError(e));
                    }
                });
    }

    /**
     * Eroarea vine de la conexiune (serverul nu a răspuns), nu dintr-un refuz al serverului, cum
     * este {@code PERMISSION_DENIED}.
     */
    static boolean isConnectionError(@Nullable Exception e) {
        if (!(e instanceof FirebaseFirestoreException)) {
            return false;
        }
        FirebaseFirestoreException.Code code = ((FirebaseFirestoreException) e).getCode();
        return code == FirebaseFirestoreException.Code.UNAVAILABLE
                || code == FirebaseFirestoreException.Code.DEADLINE_EXCEEDED;
    }
}
