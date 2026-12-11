package com.example.myapplication.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.myapplication.model.GameHistory;

import java.util.List;

/**
 * Istoricul local al partidelor. Toate interogările filtrează după {@code uid}, ca fiecare cont
 * de pe telefon să-și vadă doar propriile partide.
 */
@Dao
public interface GameHistoryDao {

    /** Salvează o partidă și întoarce ID-ul ei. Se apelează de pe un fir secundar. */
    @Insert
    long insert(@NonNull GameHistory game);

    /** Istoricul utilizatorului, cele mai noi partide primele (pentru profil). */
    @Query("SELECT * FROM game_history WHERE uid = :uid ORDER BY playedAt DESC")
    LiveData<List<GameHistory>> observeHistory(@NonNull String uid);

    /** Ultimele {@code limit} partide ale utilizatorului, cele mai noi primele (profilul). */
    @Query("SELECT * FROM game_history WHERE uid = :uid ORDER BY playedAt DESC, id DESC LIMIT :limit")
    LiveData<List<GameHistory>> observeRecentGames(@NonNull String uid, int limit);

    /**
     * Cel mai bun punctaj mediu pe întrebare al utilizatorului într-o categorie sau {@code null}
     * dacă nu a jucat-o încă. Se apelează de pe un fir secundar, înainte de salvarea unei partide
     * noi, ca să se știe dacă partida este un record.
     */
    @Nullable
    @Query("SELECT MAX(CAST(score AS REAL) / questionCount) FROM game_history"
            + " WHERE uid = :uid AND categoryId = :categoryId AND questionCount > 0")
    Double getBestAverage(@NonNull String uid, @NonNull String categoryId);

    /**
     * Cea mai bună partidă a utilizatorului într-o categorie (punctaj mediu, apoi numărul de
     * întrebări, ca în clasament) sau {@code null}. Ea este trimisă în clasament, inclusiv
     * atunci când recordul a fost făcut fără internet. Se apelează de pe un fir secundar.
     */
    @Nullable
    @Query("SELECT * FROM game_history WHERE uid = :uid AND categoryId = :categoryId"
            + " AND questionCount > 0"
            + " ORDER BY CAST(score AS REAL) / questionCount DESC, questionCount DESC, playedAt"
            + " LIMIT 1")
    GameHistory getBestGame(@NonNull String uid, @NonNull String categoryId);

    /**
     * Cel mai bun punctaj mediu pe întrebare al utilizatorului în fiecare categorie jucată
     * (pentru cardurile din ecranul principal).
     */
    @Query("SELECT categoryId, MAX(CAST(score AS REAL) / questionCount) AS bestAverage"
            + " FROM game_history WHERE uid = :uid AND questionCount > 0 GROUP BY categoryId")
    LiveData<List<CategoryBest>> observeBestAverages(@NonNull String uid);

    /**
     * „Resetează istoricul local” pentru o categorie. Clasamentul din Firestore nu este atins.
     * Întoarce numărul de partide șterse. Se apelează de pe un fir secundar.
     */
    @Query("DELETE FROM game_history WHERE uid = :uid AND categoryId = :categoryId")
    int deleteHistory(@NonNull String uid, @NonNull String categoryId);

    /** Rezultatul lui {@link #observeBestAverages(String)}: un rând pe categorie. */
    class CategoryBest {
        @NonNull
        public String categoryId = "";
        public double bestAverage;
    }
}
