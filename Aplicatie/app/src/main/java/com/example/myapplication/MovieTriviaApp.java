package com.example.myapplication;

import android.app.Application;
import android.app.LocaleManager;
import android.content.Context;
import android.os.Build;
import android.os.LocaleList;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.content.ContextCompat;
import androidx.core.os.LocaleListCompat;

import com.example.myapplication.data.local.AppDatabase;
import com.example.myapplication.data.local.GamePreferences;
import com.example.myapplication.data.local.PendingRecords;
import com.example.myapplication.data.local.QuestionSeeder;
import com.example.myapplication.data.repository.AuthRepository;
import com.example.myapplication.data.repository.LeaderboardRepository;
import com.example.myapplication.data.repository.QuizRepository;
import com.example.myapplication.data.repository.ScoreRepository;
import com.example.myapplication.util.GoogleSignIn;
import com.example.myapplication.util.NetworkMonitor;
import com.example.myapplication.util.NotificationHelper;
import com.example.myapplication.util.ReminderScheduler;
import com.example.myapplication.util.Validators;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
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

    /** Aplicația are texte doar în română. */
    private static final String APP_LANGUAGE = "ro";

    /**
     * Firul pe care rulează toate operațiile Room. Fiind unul singur, încărcarea quiz-urilor
     * pornită în {@link #onCreate()} se termină înaintea oricărei interogări de mai târziu.
     */
    private final ExecutorService databaseExecutor = Executors.newSingleThreadExecutor();

    private AppDatabase database;
    private QuizRepository quizRepository;
    private ScoreRepository scoreRepository;
    private LeaderboardRepository leaderboardRepository;
    private GamePreferences gamePreferences;
    private AuthRepository authRepository;
    private GoogleSignIn googleSignIn;

    /** Instanța aplicației, pornind de la orice Context (Activity, ViewModel etc.). */
    @NonNull
    public static MovieTriviaApp from(@NonNull Context context) {
        return (MovieTriviaApp) context.getApplicationContext();
    }

    @Override
    public void onCreate() {
        super.onCreate();
        useRomanianLocale();
        gamePreferences = new GamePreferences(this);
        // tema aleasă în Setări se aplică înainte de primul ecran
        AppCompatDelegate.setDefaultNightMode(gamePreferences.getNightMode());

        database = AppDatabase.getInstance(this);
        Executor mainExecutor = ContextCompat.getMainExecutor(this);
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        NetworkMonitor networkMonitor = new NetworkMonitor(this);
        quizRepository = new QuizRepository(database.quizDao(), database.questionDao(),
                databaseExecutor, mainExecutor);
        scoreRepository = new ScoreRepository(database.gameHistoryDao(), firestore,
                new PendingRecords(this), networkMonitor::isOnline, databaseExecutor, mainExecutor);
        leaderboardRepository = new LeaderboardRepository(firestore);

        NotificationHelper.createChannel(this);
        if (gamePreferences.isReminderEnabled()) {
            // programarea este unică (KEEP), deci nu se dublează la fiecare pornire
            ReminderScheduler.schedule(this);
        }
        // la prima pornire (sau când crește versiunea din quizzes.json) quiz-urile și
        // întrebările lor se încarcă din assets, pe firul bazei de date
        databaseExecutor.execute(new QuestionSeeder(this, database)::seedIfNeeded);
        // recordurile făcute fără internet pleacă spre clasament când revine conexiunea
        // (și la pornirea aplicației, dacă există deja internet)
        networkMonitor.whenOnline(this::syncPendingRecords);
    }

    /** Trimite recordurile netrimise ale utilizatorului conectat, dacă există unul. */
    private void syncPendingRecords() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user != null) {
            scoreRepository.syncPendingRecords(user.getUid(),
                    Validators.defaultDisplayName(user.getDisplayName(), user.getEmail()));
        }
    }

    /**
     * Fixează limba aplicației la română, chiar dacă telefonul este în altă limbă. Altfel
     * Android ar alege pluralele după regulile limbii telefonului (de exemplu, în engleză ar
     * afișa „15 de secunde” în loc de „15 secunde”), iar numerele ar avea alt separator zecimal.
     *
     * <p>De la Android 13 limba per aplicație o păstrează sistemul (LocaleManager); pe versiunile
     * mai vechi AppCompat o aplică fiecărui AppCompatActivity, dacă este setată înainte să se
     * creeze primul ecran, adică aici.</p>
     */
    private void useRomanianLocale() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            LocaleManager localeManager = getSystemService(LocaleManager.class);
            LocaleList romanian = LocaleList.forLanguageTags(APP_LANGUAGE);
            if (localeManager != null && !romanian.equals(localeManager.getApplicationLocales())) {
                localeManager.setApplicationLocales(romanian);
            }
        } else {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(APP_LANGUAGE));
        }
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
    public QuizRepository getQuizRepository() {
        return quizRepository;
    }

    @NonNull
    public ScoreRepository getScoreRepository() {
        return scoreRepository;
    }

    @NonNull
    public LeaderboardRepository getLeaderboardRepository() {
        return leaderboardRepository;
    }

    @NonNull
    public GamePreferences getGamePreferences() {
        return gamePreferences;
    }

    @NonNull
    public synchronized AuthRepository getAuthRepository() {
        if (authRepository == null) {
            authRepository = new AuthRepository(FirebaseAuth.getInstance(),
                    FirebaseFirestore.getInstance(), getGoogleSignIn());
        }
        return authRepository;
    }

    @NonNull
    public synchronized GoogleSignIn getGoogleSignIn() {
        if (googleSignIn == null) {
            googleSignIn = new GoogleSignIn(this);
        }
        return googleSignIn;
    }
}
