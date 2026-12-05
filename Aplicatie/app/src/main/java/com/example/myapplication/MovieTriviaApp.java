package com.example.myapplication;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.example.myapplication.data.local.AppDatabase;
import com.example.myapplication.data.local.GamePreferences;
import com.example.myapplication.data.local.QuestionSeeder;
import com.example.myapplication.data.repository.AuthRepository;
import com.example.myapplication.data.repository.QuestionRepository;
import com.example.myapplication.data.repository.ScoreRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Clasa Application a aplicației (declarată în AndroidManifest.xml prin android:name).
 *
 * <p>Creează o singură dată dependențele folosite în toată aplicația (baza de date Room,
 * executorul ei și repository-urile), ca toate ecranele și ViewModel-urile să folosească
 * aceleași instanțe.</p>
 */
public class MovieTriviaApp extends Application {

    /**
     * Firul pe care rulează toate operațiile Room. Fiind unul singur, încărcarea întrebărilor
     * pornită în {@link #onCreate()} se termină înaintea oricărei interogări de mai târziu.
     */
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    private AppDatabase database;
    private QuestionRepository questionRepository;
    private ScoreRepository scoreRepository;
    private GamePreferences gamePreferences;
    private AuthRepository authRepository;

    /** Instanța aplicației, pornind de la orice Context (Activity, ViewModel etc.). */
    @NonNull
    public static MovieTriviaApp from(@NonNull Context context) {
        return (MovieTriviaApp) context.getApplicationContext();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        database = AppDatabase.getInstance(this);
        Executor mainExecutor = ContextCompat.getMainExecutor(this);
        questionRepository = new QuestionRepository(database.questionDao(), databaseExecutor,
                mainExecutor);
        scoreRepository = new ScoreRepository(database.gameHistoryDao(), databaseExecutor,
                mainExecutor);
        gamePreferences = new GamePreferences(this);
        // la prima pornire (sau când crește versiunea din questions.json) întrebările se
        // încarcă din assets, pe firul bazei de date
        databaseExecutor.execute(new QuestionSeeder(this, database)::seedIfNeeded);
    }

    @NonNull
    public AppDatabase getDatabase() {
        return database;
    }

    @NonNull
    public ExecutorService getDatabaseExecutor() {
        return databaseExecutor;
    }

    @NonNull
    public QuestionRepository getQuestionRepository() {
        return questionRepository;
    }

    @NonNull
    public ScoreRepository getScoreRepository() {
        return scoreRepository;
    }

    @NonNull
    public GamePreferences getGamePreferences() {
        return gamePreferences;
    }

    @NonNull
    public synchronized AuthRepository getAuthRepository() {
        if (authRepository == null) {
            authRepository = new AuthRepository(FirebaseAuth.getInstance(),
                    FirebaseFirestore.getInstance());
        }
        return authRepository;
    }
}
