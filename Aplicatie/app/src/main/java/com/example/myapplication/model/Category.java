package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.myapplication.R;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * O categorie de quiz. Categoriile sunt definite în cod, nu într-un tabel: fiecare este un
 * filtru aplicat întrebărilor.
 *
 * <ul>
 *   <li>gen – {@code genre = ?} (5 categorii);</li>
 *   <li>deceniu – {@code year BETWEEN ? AND ?} (4 categorii);</li>
 *   <li>actori celebri – {@code actor IS NOT NULL} (1 categorie).</li>
 * </ul>
 *
 * <p>{@link #getId()} este stabil: apare în Intent extras, în istoricul local și în ID-urile
 * documentelor {@code bestScores}, deci nu trebuie schimbat după ce aplicația e folosită.
 * Titlurile și descrierile afișate sunt în strings.xml, iar iconița este un emoji.</p>
 */
public final class Category {

    public enum Type { GENRE, DECADE, ACTORS }

    /** Valorile câmpului „genre” din questions.json (trebuie să fie identice). */
    public static final String GENRE_ACTION = "Acțiune";
    public static final String GENRE_COMEDY = "Comedie";
    public static final String GENRE_HORROR = "Horror";
    public static final String GENRE_SCIFI = "SF";
    public static final String GENRE_DRAMA = "Dramă";

    /** Limita de sus pentru „anii 2010+”, ca interogarea BETWEEN să rămână aceeași. */
    public static final int NO_UPPER_YEAR = 9999;

    public static final Category ACTION = genre("action", GENRE_ACTION, "💥",
            R.string.category_action, R.string.category_action_description);
    public static final Category COMEDY = genre("comedy", GENRE_COMEDY, "😂",
            R.string.category_comedy, R.string.category_comedy_description);
    public static final Category HORROR = genre("horror", GENRE_HORROR, "👻",
            R.string.category_horror, R.string.category_horror_description);
    public static final Category SCIFI = genre("scifi", GENRE_SCIFI, "🚀",
            R.string.category_scifi, R.string.category_scifi_description);
    public static final Category DRAMA = genre("drama", GENRE_DRAMA, "🎭",
            R.string.category_drama, R.string.category_drama_description);

    public static final Category EIGHTIES = decade("80s", 1980, 1989, "📼",
            R.string.category_80s, R.string.category_80s_description);
    public static final Category NINETIES = decade("90s", 1990, 1999, "📺",
            R.string.category_90s, R.string.category_90s_description);
    public static final Category TWO_THOUSANDS = decade("2000s", 2000, 2009, "💿",
            R.string.category_2000s, R.string.category_2000s_description);
    public static final Category TWENTY_TENS_PLUS = decade("2010s", 2010, NO_UPPER_YEAR, "📱",
            R.string.category_2010s, R.string.category_2010s_description);

    public static final Category ACTORS = new Category("actors", Type.ACTORS, null, 0, 0, "🌟",
            R.string.category_actors, R.string.category_actors_description);

    /** Cele 10 categorii, în ordinea în care apar pe ecranul principal. */
    public static final List<Category> ALL = Collections.unmodifiableList(Arrays.asList(
            ACTION, COMEDY, HORROR, SCIFI, DRAMA,
            EIGHTIES, NINETIES, TWO_THOUSANDS, TWENTY_TENS_PLUS,
            ACTORS));

    private final String id;
    private final Type type;
    @Nullable
    private final String genre;
    private final int yearFrom;
    private final int yearTo;
    private final String icon;
    @StringRes
    private final int titleRes;
    @StringRes
    private final int descriptionRes;

    private Category(@NonNull String id, @NonNull Type type, @Nullable String genre,
                     int yearFrom, int yearTo, @NonNull String icon,
                     @StringRes int titleRes, @StringRes int descriptionRes) {
        this.id = id;
        this.type = type;
        this.genre = genre;
        this.yearFrom = yearFrom;
        this.yearTo = yearTo;
        this.icon = icon;
        this.titleRes = titleRes;
        this.descriptionRes = descriptionRes;
    }

    private static Category genre(String id, String genre, String icon, int titleRes,
                                  int descriptionRes) {
        return new Category(id, Type.GENRE, genre, 0, 0, icon, titleRes, descriptionRes);
    }

    private static Category decade(String id, int from, int to, String icon, int titleRes,
                                   int descriptionRes) {
        return new Category(id, Type.DECADE, null, from, to, icon, titleRes, descriptionRes);
    }

    /** Categoria cu ID-ul dat sau {@code null} dacă nu există (de exemplu, un extra lipsă). */
    @Nullable
    public static Category findById(@Nullable String id) {
        for (Category category : ALL) {
            if (category.id.equals(id)) {
                return category;
            }
        }
        return null;
    }

    /** Spune dacă întrebarea face parte din această categorie (același filtru ca în Room). */
    public boolean matches(@NonNull Question question) {
        switch (type) {
            case GENRE:
                return genre != null && genre.equals(question.getGenre());
            case DECADE:
                return question.getYear() >= yearFrom && question.getYear() <= yearTo;
            case ACTORS:
                return question.hasActor();
            default:
                return false;
        }
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public Type getType() {
        return type;
    }

    /** Genul filtrat; doar pentru {@link Type#GENRE}, altfel {@code null}. */
    @Nullable
    public String getGenre() {
        return genre;
    }

    /** Primul an inclus; doar pentru {@link Type#DECADE}. */
    public int getYearFrom() {
        return yearFrom;
    }

    /** Ultimul an inclus; doar pentru {@link Type#DECADE}. */
    public int getYearTo() {
        return yearTo;
    }

    /** Iconița cardului (un emoji, afișat într-un TextView). */
    @NonNull
    public String getIcon() {
        return icon;
    }

    @StringRes
    public int getTitleRes() {
        return titleRes;
    }

    @StringRes
    public int getDescriptionRes() {
        return descriptionRes;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Category && id.equals(((Category) o).id));
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @NonNull
    @Override
    public String toString() {
        return "Category{" + id + '}';
    }
}
