package com.example.myapplication.data.local;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.myapplication.model.GameHistory;
import com.example.myapplication.model.Question;

/**
 * Baza de date Room a aplicației (fișierul {@value #NAME}): întrebările și istoricul partidelor.
 *
 * <p>Este singleton: deschiderea unei baze este costisitoare, iar mai multe instanțe ar putea
 * vedea date diferite. Dacă schema se schimbă, crește {@code version} și adaugă o migrare
 * (schema fiecărei versiuni se salvează în app/schemas).</p>
 */
@Database(entities = {Question.class, GameHistory.class}, version = 1)
public abstract class AppDatabase extends RoomDatabase {

    public static final String NAME = "movie_trivia.db";

    private static volatile AppDatabase instance;

    public abstract QuestionDao questionDao();

    public abstract GameHistoryDao gameHistoryDao();

    @NonNull
    public static AppDatabase getInstance(@NonNull Context context) {
        AppDatabase result = instance;
        if (result == null) {
            synchronized (AppDatabase.class) {
                result = instance;
                if (result == null) {
                    result = Room.databaseBuilder(context.getApplicationContext(),
                            AppDatabase.class, NAME).build();
                    instance = result;
                }
            }
        }
        return result;
    }
}
