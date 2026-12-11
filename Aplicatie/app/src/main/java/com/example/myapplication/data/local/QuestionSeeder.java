package com.example.myapplication.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.example.myapplication.model.Category;
import com.example.myapplication.model.Quiz;
import com.example.myapplication.util.SearchText;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Populează baza de date din assets/quizzes.json: quiz-urile, legăturile cu categoriile și
 * întrebările, într-o singură tranzacție.
 *
 * <p>Versiunea fișierului încărcat se păstrează în SharedPreferences. Quiz-urile se (re)încarcă
 * doar la prima pornire, când crește câmpul „version” din JSON sau dacă tabelul este gol (de
 * exemplu, după migrarea bazei la versiunea 2); altfel modificările din JSON nu ar ajunge în
 * aplicație. Tot aici se calculează cheia de căutare a fiecărui quiz. Rulează pe firul bazei de
 * date, niciodată pe cel principal.</p>
 */
public class QuestionSeeder {

    private static final String TAG = "QuestionSeeder";

    static final String ASSET_FILE = "quizzes.json";
    private static final String PREFS = "question_seed";
    private static final String KEY_VERSION = "quizzes_version";
    /** Cheia folosită de fișierul vechi, questions.json (înainte de quiz-urile fixe). */
    private static final String KEY_OLD_VERSION = "questions_version";

    private final Context context;
    private final AppDatabase database;

    public QuestionSeeder(@NonNull Context context, @NonNull AppDatabase database) {
        this.context = context.getApplicationContext();
        this.database = database;
    }

    /** Încarcă quiz-urile dacă e nevoie. O eroare se scrie în Logcat, fără să oprească aplicația. */
    @WorkerThread
    public void seedIfNeeded() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        QuizDao dao = database.quizDao();
        try {
            int fileVersion;
            try (Reader reader = openAsset()) {
                fileVersion = QuizJsonParser.readVersion(reader);
            }
            int loadedVersion = prefs.getInt(KEY_VERSION, 0);
            if (fileVersion <= loadedVersion && dao.count() > 0) {
                Log.d(TAG, "Quiz-urile sunt la zi (versiunea " + loadedVersion + ")");
                return;
            }

            QuizJsonParser.Result result;
            try (Reader reader = openAsset()) {
                result = QuizJsonParser.parse(reader);
            }
            for (Quiz quiz : result.quizzes) {
                quiz.setSearchKey(searchKey(quiz, result.categoryIds.get(quiz.getId())));
            }
            dao.replaceAll(result.quizzes, result.links, result.questions);
            prefs.edit().putInt(KEY_VERSION, result.version).remove(KEY_OLD_VERSION).apply();
            Log.i(TAG, "Încărcate " + result.quizzes.size() + " quiz-uri cu "
                    + result.questions.size() + " întrebări (versiunea " + result.version
                    + ", înainte " + loadedVersion + ")");
        } catch (IOException | RuntimeException e) {
            Log.e(TAG, "Quiz-urile din " + ASSET_FILE + " nu au putut fi încărcate", e);
        }
    }

    /** Titlul quiz-ului și numele categoriilor lui, ca „comedie” să găsească quiz-urile de comedie. */
    @NonNull
    private String searchKey(@NonNull Quiz quiz, List<String> categoryIds) {
        List<String> names = new ArrayList<>();
        if (categoryIds != null) {
            for (String id : categoryIds) {
                Category category = Category.findById(id);
                if (category != null) {
                    names.add(context.getString(category.getTitleRes()));
                }
            }
        }
        return SearchText.searchKey(quiz.getTitle(), names);
    }

    @NonNull
    private Reader openAsset() throws IOException {
        return new InputStreamReader(context.getAssets().open(ASSET_FILE), StandardCharsets.UTF_8);
    }
}
