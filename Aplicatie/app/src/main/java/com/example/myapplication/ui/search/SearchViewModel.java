package com.example.myapplication.ui.search;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.Transformations;

import com.example.myapplication.model.Category;
import com.example.myapplication.ui.quizlist.QuizCollectionViewModel;

import java.util.Objects;

/**
 * Starea căutării: textul scris și categoria aleasă (chip-ul), păstrate la rotirea ecranului,
 * și rezultatele, cu recordul fiecărui quiz (vezi {@link QuizCollectionViewModel}).
 *
 * <p>Fiecare schimbare a textului sau a categoriei produce o cerere nouă către Room
 * ({@code Transformations.switchMap}); un text gol arată toate quiz-urile categoriei.</p>
 */
public class SearchViewModel extends QuizCollectionViewModel {

    /** O căutare: textul, așa cum l-a scris utilizatorul, și categoria ({@code null} = toate). */
    public static final class Query {
        @NonNull
        public final String text;
        @Nullable
        public final Category category;

        public Query(@NonNull String text, @Nullable Category category) {
            this.text = text;
            this.category = category;
        }

        /** Textul fără spațiile de la capete: o căutare doar cu spații nu filtrează nimic. */
        public boolean hasText() {
            return !text.trim().isEmpty();
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Query)) {
                return false;
            }
            Query other = (Query) o;
            return text.equals(other.text) && Objects.equals(category, other.category);
        }

        @Override
        public int hashCode() {
            return Objects.hash(text, category);
        }
    }

    private final MutableLiveData<Query> query = new MutableLiveData<>(new Query("", null));
    private boolean initialized;

    public SearchViewModel(@NonNull Application application) {
        super(application);
        showQuizzes(Transformations.switchMap(query,
                value -> quizRepository.search(value.text, value.category)), true);
    }

    /**
     * Prima deschidere: categoria cu care a fost pornit ecranul (din lista unei categorii) sau
     * {@code null} pentru toate. După rotire, alegerea utilizatorului rămâne.
     */
    public void init(@Nullable Category category) {
        if (initialized) {
            return;
        }
        initialized = true;
        setCategory(category);
    }

    /** Căutarea curentă (textul și categoria), pentru chip-uri și mesajul „Niciun quiz găsit”. */
    @NonNull
    public LiveData<Query> getQuery() {
        return query;
    }

    @NonNull
    private Query current() {
        Query value = query.getValue();
        return value == null ? new Query("", null) : value;
    }

    public void setText(@Nullable String text) {
        update(new Query(text == null ? "" : text, current().category));
    }

    /** Chip-ul ales: o categorie sau {@code null} pentru „Toate”. */
    public void setCategory(@Nullable Category category) {
        update(new Query(current().text, category));
    }

    private void update(@NonNull Query next) {
        if (!next.equals(query.getValue())) {
            query.setValue(next);
        }
    }
}
