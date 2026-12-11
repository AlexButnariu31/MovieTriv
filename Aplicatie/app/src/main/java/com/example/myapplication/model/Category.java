package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.myapplication.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;

/**
 * O categorie de pe ecranul principal. Categoriile sunt definite în cod, nu într-un tabel; o
 * categorie deschide lista ei de quiz-uri. Legătura dintre quiz-uri și categorii vine din
 * tabelul {@code quiz_categories} ({@link QuizCategory}): un quiz poate face parte din 1–3
 * categorii, de exemplu „Anii ’90 în comedie” apare și la Comedie, și la Decenii.
 *
 * <p>Categoriile sunt împărțite în două grupuri: 6 genuri și 5 colecții. {@link #GENERAL} nu
 * are quiz-uri proprii: lista ei conține toate quiz-urile ({@link #isAll()}).</p>
 *
 * <p>{@link #getId()} este stabil: apare în Intent extras și în fișierul quizzes.json, deci nu
 * trebuie schimbat. Titlurile și descrierile afișate sunt în strings.xml, iar iconița este un
 * emoji.</p>
 */
public final class Category {

    public enum Group { GENRE, COLLECTION }

    public static final Category ACTION = genre("action", "💥",
            R.string.category_action, R.string.category_action_description);
    public static final Category ADVENTURE = genre("adventure", "🧭",
            R.string.category_adventure, R.string.category_adventure_description);
    public static final Category COMEDY = genre("comedy", "😂",
            R.string.category_comedy, R.string.category_comedy_description);
    public static final Category DRAMA = genre("drama", "🎭",
            R.string.category_drama, R.string.category_drama_description);
    public static final Category HORROR = genre("horror", "👻",
            R.string.category_horror, R.string.category_horror_description);
    public static final Category SCIFI = genre("scifi", "🚀",
            R.string.category_scifi, R.string.category_scifi_description);

    public static final Category GENERAL = collection("general", "🎬",
            R.string.category_general, R.string.category_general_description);
    public static final Category ACTORS = collection("actors", "🌟",
            R.string.category_actors, R.string.category_actors_description);
    public static final Category OSCAR = collection("oscar", "🏆",
            R.string.category_oscar, R.string.category_oscar_description);
    public static final Category DISNEY = collection("disney", "🏰",
            R.string.category_disney, R.string.category_disney_description);
    public static final Category DECADES = collection("decades", "📅",
            R.string.category_decades, R.string.category_decades_description);

    /** Cele 6 genuri, în ordinea de pe ecran. */
    public static final List<Category> GENRES = Collections.unmodifiableList(Arrays.asList(
            ACTION, ADVENTURE, COMEDY, DRAMA, HORROR, SCIFI));

    /** Cele 5 colecții, cu General prima. */
    public static final List<Category> COLLECTIONS = Collections.unmodifiableList(Arrays.asList(
            GENERAL, ACTORS, OSCAR, DISNEY, DECADES));

    /** Toate cele 11 categorii: întâi genurile, apoi colecțiile. */
    public static final List<Category> ALL;

    static {
        List<Category> all = new ArrayList<>(GENRES);
        all.addAll(COLLECTIONS);
        ALL = Collections.unmodifiableList(all);
    }

    private final String id;
    private final Group group;
    private final String icon;
    @StringRes
    private final int titleRes;
    @StringRes
    private final int descriptionRes;

    private Category(@NonNull String id, @NonNull Group group, @NonNull String icon,
                     @StringRes int titleRes, @StringRes int descriptionRes) {
        this.id = id;
        this.group = group;
        this.icon = icon;
        this.titleRes = titleRes;
        this.descriptionRes = descriptionRes;
    }

    private static Category genre(String id, String icon, int titleRes, int descriptionRes) {
        return new Category(id, Group.GENRE, icon, titleRes, descriptionRes);
    }

    private static Category collection(String id, String icon, int titleRes, int descriptionRes) {
        return new Category(id, Group.COLLECTION, icon, titleRes, descriptionRes);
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

    /**
     * Iconița primei categorii (în ordinea de pe ecranul principal) dintre cele cu ID-urile date
     * sau a categoriei General, dacă niciun ID nu este cunoscut. Așa își alege iconița un quiz.
     */
    @NonNull
    public static String iconFor(@NonNull Collection<String> ids) {
        for (Category category : ALL) {
            if (ids.contains(category.id)) {
                return category.icon;
            }
        }
        return GENERAL.icon;
    }

    /**
     * Spune dacă un quiz poate fi pus în această categorie în quizzes.json. General nu poate,
     * pentru că lista ei le cuprinde oricum pe toate.
     */
    public static boolean isAssignable(@Nullable String id) {
        Category category = findById(id);
        return category != null && !category.isAll();
    }

    /** {@code true} doar pentru General, a cărei listă conține toate quiz-urile. */
    public boolean isAll() {
        return this == GENERAL;
    }

    @NonNull
    public String getId() {
        return id;
    }

    @NonNull
    public Group getGroup() {
        return group;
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
