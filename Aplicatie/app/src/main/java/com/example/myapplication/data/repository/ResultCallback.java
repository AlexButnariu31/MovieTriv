package com.example.myapplication.data.repository;

import androidx.annotation.NonNull;

/**
 * Rezultatul unei operații care rulează pe executorul bazei de date. Repository-urile îl apelează
 * întotdeauna pe firul principal, deci se pot actualiza direct LiveData sau view-urile.
 */
public interface ResultCallback<T> {
    void onResult(@NonNull T result);
}
