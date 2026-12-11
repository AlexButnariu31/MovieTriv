package com.example.myapplication.data.local;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Quiz-urile în care recordul local nu a ajuns încă în clasamentul online: partide jucate fără
 * internet sau o tranzacție eșuată. Lista stă în SharedPreferences, ca să rămână și după
 * închiderea aplicației, iar {@code ScoreRepository} o golește când trimiterea reușește.
 *
 * <p>Fiecare intrare are forma {@code uid/quizId}, ca fiecare cont de pe telefon să-și trimită
 * doar propriile recorduri. Intrările vechi, pe categorii (dinainte de quiz-urile fixe), stăteau
 * sub altă cheie și se șterg la prima folosire.</p>
 */
public class PendingRecords {

    private static final String FILE = "pending_records";
    private static final String KEY_ENTRIES = "quiz_entries";
    /** Cheia listei vechi, cu recorduri pe categorii. */
    private static final String KEY_OLD_ENTRIES = "entries";
    private static final char SEPARATOR = '/';

    private final SharedPreferences preferences;

    public PendingRecords(@NonNull Context context) {
        preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
        if (preferences.contains(KEY_OLD_ENTRIES)) {
            preferences.edit().remove(KEY_OLD_ENTRIES).apply();
        }
    }

    /** Marchează recordul din quiz ca netrimis. */
    public synchronized void add(@NonNull String uid, @NonNull String quizId) {
        Set<String> entries = new HashSet<>(entries());
        if (entries.add(key(uid, quizId))) {
            preferences.edit().putStringSet(KEY_ENTRIES, entries).apply();
        }
    }

    /** Recordul din quiz a ajuns în clasament (sau nu mai există nimic de trimis). */
    public synchronized void remove(@NonNull String uid, @NonNull String quizId) {
        Set<String> entries = new HashSet<>(entries());
        if (entries.remove(key(uid, quizId))) {
            preferences.edit().putStringSet(KEY_ENTRIES, entries).apply();
        }
    }

    /** Quiz-urile cu recorduri netrimise ale utilizatorului. */
    @NonNull
    public synchronized List<String> quizzesFor(@NonNull String uid) {
        return quizzesFor(entries(), uid);
    }

    @NonNull
    private Set<String> entries() {
        return preferences.getStringSet(KEY_ENTRIES, Collections.emptySet());
    }

    @NonNull
    static String key(@NonNull String uid, @NonNull String quizId) {
        return uid + SEPARATOR + quizId;
    }

    /** Quiz-urile din {@code entries} care îi aparțin lui {@code uid}, sortate. */
    @NonNull
    static List<String> quizzesFor(@NonNull Set<String> entries, @NonNull String uid) {
        String prefix = uid + SEPARATOR;
        List<String> quizzes = new ArrayList<>();
        for (String entry : entries) {
            if (entry.startsWith(prefix)) {
                quizzes.add(entry.substring(prefix.length()));
            }
        }
        Collections.sort(quizzes);
        return quizzes;
    }
}
