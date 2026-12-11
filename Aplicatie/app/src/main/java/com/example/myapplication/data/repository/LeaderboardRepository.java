package com.example.myapplication.data.repository;

import androidx.annotation.NonNull;

import com.example.myapplication.model.LeaderboardEntry;
import com.example.myapplication.model.UserProfile;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.List;

/**
 * Clasamentele din Firestore (etapa 7), câte un rând pentru fiecare utilizator:
 *
 * <ul>
 *   <li>global – colecția {@code users}, ordonată după {@code totalScore} (suma recordurilor
 *   din toate quiz-urile);</li>
 *   <li>pe quiz – colecția {@code bestScores}, ordonată după punctajul mediu pe întrebare,
 *   apoi după numărul de întrebări. Interogarea cere indexul compus din
 *   {@code firestore.indexes.json}.</li>
 * </ul>
 *
 * <p>Fără internet, Firestore răspunde din memoria locală (ultimele date primite), iar
 * {@link Callback#onLoaded} primește {@code fromCache = true}.</p>
 */
public class LeaderboardRepository {

    /** Câți utilizatori apar într-un clasament. */
    public static final int LIMIT = 50;
    /** Câte recorduri se citesc, cel mult, ca să se afle cele mai populare quiz-uri. */
    static final int RECORDS_LIMIT = 1000;

    /** Rezultatul unei interogări, primit pe firul principal. */
    public interface Callback<T> {
        void onLoaded(@NonNull List<T> rows, boolean fromCache);

        void onError(@NonNull Exception error);
    }

    private final FirebaseFirestore db;

    public LeaderboardRepository(@NonNull FirebaseFirestore db) {
        this.db = db;
    }

    /** Clasamentul global: utilizatorii cu cel mai mare scor total. */
    public void loadGlobal(@NonNull Callback<UserProfile> callback) {
        run(db.collection(UserProfile.COLLECTION)
                        .orderBy("totalScore", Query.Direction.DESCENDING)
                        .limit(LIMIT),
                UserProfile.class, callback);
    }

    /** Clasamentul unui quiz: cele mai bune recorduri (punctaj mediu pe întrebare). */
    public void loadQuiz(@NonNull String quizId, @NonNull Callback<LeaderboardEntry> callback) {
        run(db.collection(LeaderboardEntry.COLLECTION)
                        .whereEqualTo("quizId", quizId)
                        .orderBy("average", Query.Direction.DESCENDING)
                        .orderBy("questionCount", Query.Direction.DESCENDING)
                        .limit(LIMIT),
                LeaderboardEntry.class, callback);
    }

    /**
     * Recordurile tuturor jucătorilor, din toate quiz-urile, fără o ordine anume: din ele se
     * numără câți jucători are fiecare quiz. Firestore nu poate grupa rezultatele.
     */
    public void loadRecords(@NonNull Callback<LeaderboardEntry> callback) {
        run(db.collection(LeaderboardEntry.COLLECTION).limit(RECORDS_LIMIT),
                LeaderboardEntry.class, callback);
    }

    private static <T> void run(@NonNull Query query, @NonNull Class<T> type,
                                @NonNull Callback<T> callback) {
        query.get()
                .addOnSuccessListener(snapshot -> deliver(snapshot, type, callback))
                .addOnFailureListener(callback::onError);
    }

    private static <T> void deliver(@NonNull QuerySnapshot snapshot, @NonNull Class<T> type,
                                    @NonNull Callback<T> callback) {
        callback.onLoaded(snapshot.toObjects(type), snapshot.getMetadata().isFromCache());
    }
}
