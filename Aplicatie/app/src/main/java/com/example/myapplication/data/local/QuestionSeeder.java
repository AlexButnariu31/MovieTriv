package com.example.myapplication.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.example.myapplication.model.Category;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/**
 * Populează baza de date din assets/questions.json (taskul 17).
 *
 * <p>Versiunea fișierului încărcat se păstrează în SharedPreferences. Întrebările se (re)încarcă
 * doar la prima pornire, când crește câmpul „version” din JSON sau dacă tabelul este gol; altfel
 * modificările din JSON nu ar ajunge în aplicație. Rulează pe firul bazei de date, niciodată pe
 * cel principal.</p>
 */
public class QuestionSeeder {

    private static final String TAG = "QuestionSeeder";

    static final String ASSET_FILE = "questions.json";
    private static final String PREFS = "question_seed";
    private static final String KEY_VERSION = "questions_version";

    private final Context context;
    private final AppDatabase database;

    public QuestionSeeder(@NonNull Context context, @NonNull AppDatabase database) {
        this.context = context.getApplicationContext();
        this.database = database;
    }

    /** Încarcă întrebările dacă e nevoie. O eroare se scrie în Logcat, fără să oprească aplicația. */
    @WorkerThread
    public void seedIfNeeded() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        QuestionDao dao = database.questionDao();
        try {
            int fileVersion;
            try (Reader reader = openAsset()) {
                fileVersion = QuestionJsonParser.readVersion(reader);
            }
            int loadedVersion = prefs.getInt(KEY_VERSION, 0);
            if (fileVersion <= loadedVersion && dao.count() > 0) {
                Log.d(TAG, "Întrebările sunt la zi (versiunea " + loadedVersion + ")");
                return;
            }

            QuestionJsonParser.Result result;
            try (Reader reader = openAsset()) {
                result = QuestionJsonParser.parse(reader);
            }
            dao.replaceAll(result.questions);
            prefs.edit().putInt(KEY_VERSION, result.version).apply();
            Log.i(TAG, "Încărcate " + result.questions.size() + " întrebări (versiunea "
                    + result.version + ", înainte " + loadedVersion + ")");
            logCategoryCounts(dao);
        } catch (IOException | RuntimeException e) {
            Log.e(TAG, "Întrebările din " + ASSET_FILE + " nu au putut fi încărcate", e);
        }
    }

    @NonNull
    private Reader openAsset() throws IOException {
        return new InputStreamReader(context.getAssets().open(ASSET_FILE), StandardCharsets.UTF_8);
    }

    /** Numărul de întrebări pe categorie, pentru verificare în Logcat (taskul 19). */
    private static void logCategoryCounts(@NonNull QuestionDao dao) {
        for (Category category : Category.ALL) {
            Log.i(TAG, "  " + category.getId() + ": " + dao.countFor(category) + " întrebări");
        }
    }
}
