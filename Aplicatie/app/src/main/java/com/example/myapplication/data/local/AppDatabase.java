package com.example.myapplication.data.local;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.example.myapplication.model.GameHistory;
import com.example.myapplication.model.Question;
import com.example.myapplication.model.Quiz;
import com.example.myapplication.model.QuizCategory;

/**
 * Baza de date Room a aplicației (fișierul {@value #NAME}): quiz-urile, categoriile lor,
 * întrebările și istoricul partidelor.
 *
 * <p>Este singleton: deschiderea unei baze este costisitoare, iar mai multe instanțe ar putea
 * vedea date diferite. Schema fiecărei versiuni se salvează în app/schemas.</p>
 *
 * <p>Versiunea 2 a trecut de la întrebări alese aleatoriu pe categorie la quiz-uri cu set fix de
 * întrebări. Migrarea de la versiunea 1 este distructivă: tabelele se recreează, quiz-urile se
 * reîncarcă din assets, iar istoricul vechi (partide cu întrebări aleatorii) se șterge o singură
 * dată, la fel ca recordurile din Firestore. Dacă schema se schimbă din nou, crește
 * {@code version} și adaugă o migrare.</p>
 */
@Database(entities = {Quiz.class, QuizCategory.class, Question.class, GameHistory.class},
        version = 2)
public abstract class AppDatabase extends RoomDatabase {

    public static final String NAME = "movie_trivia.db";

    private static volatile AppDatabase instance;

    public abstract QuizDao quizDao();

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
                                    AppDatabase.class, NAME)
                            .fallbackToDestructiveMigrationFrom(true, 1)
                            .build();
                    instance = result;
                }
            }
        }
        return result;
    }
}
