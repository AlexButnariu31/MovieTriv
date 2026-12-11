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
 * Categoriile în care recordul local nu a ajuns încă în clasamentul online: partide jucate fără
 * internet sau o tranzacție eșuată. Lista stă în SharedPreferences, ca să rămână și după
 * închiderea aplicației, iar {@code ScoreRepository} o golește când trimiterea reușește.
 *
 * <p>Fiecare intrare are forma {@code uid/categoryId}, ca fiecare cont de pe telefon să-și
 * trimită doar propriile recorduri.</p>
 */
public class PendingRecords {

    private static final String FILE = "pending_records";
    private static final String KEY_ENTRIES = "entries";
    private static final char SEPARATOR = '/';

    private final SharedPreferences preferences;

    public PendingRecords(@NonNull Context context) {
        preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /** Marchează recordul din categorie ca netrimis. */
    public synchronized void add(@NonNull String uid, @NonNull String categoryId) {
        Set<String> entries = new HashSet<>(entries());
        if (entries.add(key(uid, categoryId))) {
            preferences.edit().putStringSet(KEY_ENTRIES, entries).apply();
        }
    }

    /** Recordul din categorie a ajuns în clasament (sau nu mai există nimic de trimis). */
    public synchronized void remove(@NonNull String uid, @NonNull String categoryId) {
        Set<String> entries = new HashSet<>(entries());
        if (entries.remove(key(uid, categoryId))) {
            preferences.edit().putStringSet(KEY_ENTRIES, entries).apply();
        }
    }

    /** Categoriile cu recorduri netrimise ale utilizatorului. */
    @NonNull
    public synchronized List<String> categoriesFor(@NonNull String uid) {
        return categoriesFor(entries(), uid);
    }

    @NonNull
    private Set<String> entries() {
        return preferences.getStringSet(KEY_ENTRIES, Collections.emptySet());
    }

    @NonNull
    static String key(@NonNull String uid, @NonNull String categoryId) {
        return uid + SEPARATOR + categoryId;
    }

    /** Categoriile din {@code entries} care îi aparțin lui {@code uid}, sortate. */
    @NonNull
    static List<String> categoriesFor(@NonNull Set<String> entries, @NonNull String uid) {
        String prefix = uid + SEPARATOR;
        List<String> categories = new ArrayList<>();
        for (String entry : entries) {
            if (entry.startsWith(prefix)) {
                categories.add(entry.substring(prefix.length()));
            }
        }
        Collections.sort(categories);
        return categories;
    }
}
