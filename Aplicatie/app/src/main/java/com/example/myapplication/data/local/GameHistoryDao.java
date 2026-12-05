package com.example.myapplication.data.local;

import androidx.annotation.NonNull;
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
