package com.example.myapplication.data.local;

import androidx.annotation.NonNull;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Transaction;

import com.example.myapplication.model.Category;
import com.example.myapplication.model.Question;

import java.util.List;
import java.util.Objects;

/**
 * Interogările pe tabelul de întrebări. Fiecare tip de categorie are filtrul lui (vezi
 * {@link com.example.myapplication.model.Category}): gen, interval de ani sau actor completat.
 *
 * <p>Este clasă abstractă, nu interfață, ca {@link #replaceAll(List)} să poată rula într-o
 * tranzacție. Metodele se apelează doar de pe un fir secundar (Room interzice firul
 * principal).</p>
 */
@Dao
public abstract class QuestionDao {

    @Insert
    public abstract void insertAll(@NonNull List<Question> questions);

    @Query("DELETE FROM questions")
    public abstract void deleteAll();

    /**
     * Înlocuiește toate întrebările (la prima pornire sau când crește versiunea fișierului
     * JSON). Tranzacția garantează că nu rămâne niciodată o bază pe jumătate încărcată.
     */
    @Transaction
    public void replaceAll(@NonNull List<Question> questions) {
        deleteAll();
        insertAll(questions);
    }

    @Query("SELECT COUNT(*) FROM questions")
    public abstract int count();

    // --- N întrebări aleatorii pentru o categorie (fără repetări) ---

    @Query("SELECT * FROM questions WHERE genre = :genre ORDER BY RANDOM() LIMIT :limit")
    public abstract List<Question> getRandomByGenre(@NonNull String genre, int limit);

    @Query("SELECT * FROM questions WHERE year BETWEEN :yearFrom AND :yearTo"
            + " ORDER BY RANDOM() LIMIT :limit")
    public abstract List<Question> getRandomByYears(int yearFrom, int yearTo, int limit);

    @Query("SELECT * FROM questions WHERE actor IS NOT NULL ORDER BY RANDOM() LIMIT :limit")
    public abstract List<Question> getRandomWithActor(int limit);

    // --- Numărul de întrebări dintr-o categorie ---

    @Query("SELECT COUNT(*) FROM questions WHERE genre = :genre")
    public abstract int countByGenre(@NonNull String genre);

    @Query("SELECT COUNT(*) FROM questions WHERE year BETWEEN :yearFrom AND :yearTo")
    public abstract int countByYears(int yearFrom, int yearTo);

    @Query("SELECT COUNT(*) FROM questions WHERE actor IS NOT NULL")
    public abstract int countWithActor();

    // --- Alegerea filtrului după tipul categoriei (același filtru ca Category.matches) ---

    /** {@code limit} întrebări aleatorii din categorie (toate, dacă are mai puține). */
    @NonNull
    public List<Question> getRandomFor(@NonNull Category category, int limit) {
        switch (category.getType()) {
            case GENRE:
                return getRandomByGenre(requireGenre(category), limit);
            case DECADE:
                return getRandomByYears(category.getYearFrom(), category.getYearTo(), limit);
            case ACTORS:
                return getRandomWithActor(limit);
            default:
                throw new IllegalArgumentException("Tip de categorie necunoscut: " + category.getType());
        }
    }

    public int countFor(@NonNull Category category) {
        switch (category.getType()) {
            case GENRE:
                return countByGenre(requireGenre(category));
            case DECADE:
                return countByYears(category.getYearFrom(), category.getYearTo());
            case ACTORS:
                return countWithActor();
            default:
                throw new IllegalArgumentException("Tip de categorie necunoscut: " + category.getType());
        }
    }

    @NonNull
    private static String requireGenre(@NonNull Category category) {
        return Objects.requireNonNull(category.getGenre(), "Categoria de gen nu are gen: " + category.getId());
    }
}
