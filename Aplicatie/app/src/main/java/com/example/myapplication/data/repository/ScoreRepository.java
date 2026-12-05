package com.example.myapplication.data.repository;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;

import com.example.myapplication.data.local.GameHistoryDao;

import java.util.List;
import java.util.concurrent.Executor;

/**
 * Scorurile utilizatorului. Deocamdată doar partea locală (istoricul din Room): recordul pe
 * categorie afișat pe carduri și resetarea istoricului unei categorii. Salvarea partidelor și
 * clasamentul din Firestore se adaugă în etapa 7.
 */
public class ScoreRepository {

    private final GameHistoryDao historyDao;
    private final Executor databaseExecutor;
    private final Executor mainExecutor;

    public ScoreRepository(@NonNull GameHistoryDao historyDao, @NonNull Executor databaseExecutor,
                           @NonNull Executor mainExecutor) {
        this.historyDao = historyDao;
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
}
