package com.example.myapplication.ui.main;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.example.myapplication.MovieTriviaApp;
import com.example.myapplication.data.local.GameHistoryDao;
import com.example.myapplication.data.local.QuizDao;
import com.example.myapplication.data.repository.QuizRepository;
import com.example.myapplication.data.repository.ScoreRepository;
import com.example.myapplication.model.Category;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Starea ecranului principal: grila de categorii, împărțită în „Genuri” și „Colecții”, cu
 * numărul de quiz-uri din fiecare categorie și câte dintre ele a jucat utilizatorul.
 *
 * <p>Lista se recalculează (MediatorLiveData) când se schimbă oricare dintre surse: numărul de
 * quiz-uri (după încărcarea lor din assets) sau istoricul partidelor din Room.</p>
 */
public class MainViewModel extends AndroidViewModel {

    private final MediatorLiveData<List<CategoryItem>> categories = new MediatorLiveData<>();

    @Nullable
    private Map<String, Integer> quizCounts;
    @Nullable
    private Integer totalQuizzes;
    private Map<String, Integer> played = Collections.emptyMap();
    private int totalPlayed;

    public MainViewModel(@NonNull Application application) {
        super(application);
        MovieTriviaApp app = MovieTriviaApp.from(application);
        QuizRepository quizRepository = app.getQuizRepository();
        ScoreRepository scoreRepository = app.getScoreRepository();
        FirebaseUser user = app.getAuthRepository().getCurrentUser();
        String uid = user == null ? "" : user.getUid();

        categories.addSource(quizRepository.observeCategoryCounts(), rows -> {
            quizCounts = countsOf(rows);
            rebuild();
        });
        categories.addSource(quizRepository.observeQuizCount(), count -> {
            totalQuizzes = count;
            rebuild();
        });
        if (!uid.isEmpty()) {
            categories.addSource(scoreRepository.observePlayedPerCategory(uid), rows -> {
                played = playedOf(rows);
                rebuild();
            });
            categories.addSource(scoreRepository.observePlayedQuizCount(uid), count -> {
                totalPlayed = count == null ? 0 : count;
                rebuild();
            });
        }
        rebuild();
    }

    /** Titlurile de grup și cardurile categoriilor, în ordinea de pe ecran. */
    @NonNull
    public LiveData<List<CategoryItem>> getCategories() {
        return categories;
    }

    private void rebuild() {
        categories.setValue(buildItems(quizCounts, totalQuizzes, played, totalPlayed));
    }

    /**
     * Grila: titlul „Genuri”, cele 6 genuri, titlul „Colecții” și cele 5 colecții. General
     * numără toate quiz-urile; cât timp numerele nu sunt citite, cardurile arată „Se încarcă…”.
     */
    @VisibleForTesting
    @NonNull
    static List<CategoryItem> buildItems(@Nullable Map<String, Integer> quizCounts,
                                         @Nullable Integer totalQuizzes,
                                         @NonNull Map<String, Integer> played, int totalPlayed) {
        List<CategoryItem> items = new ArrayList<>(Category.ALL.size() + 2);
        Category.Group group = null;
        for (Category category : Category.ALL) {
            if (category.getGroup() != group) {
                group = category.getGroup();
                items.add(CategoryItem.header(group));
            }
            int count;
            int playedCount;
            if (category.isAll()) {
                count = totalQuizzes == null ? CategoryItem.UNKNOWN_COUNT : totalQuizzes;
                playedCount = totalPlayed;
            } else {
                Integer value = quizCounts == null ? null : quizCounts.get(category.getId());
                count = quizCounts == null ? CategoryItem.UNKNOWN_COUNT : value == null ? 0 : value;
                Integer playedValue = played.get(category.getId());
                playedCount = playedValue == null ? 0 : playedValue;
            }
            items.add(CategoryItem.category(category, count, playedCount));
        }
        return Collections.unmodifiableList(items);
    }

    @NonNull
    private static Map<String, Integer> countsOf(@Nullable List<QuizDao.CategoryCount> rows) {
        Map<String, Integer> map = new HashMap<>();
        if (rows != null) {
            for (QuizDao.CategoryCount row : rows) {
                map.put(row.categoryId, row.quizCount);
            }
        }
        return map;
    }

    @NonNull
    private static Map<String, Integer> playedOf(@Nullable List<GameHistoryDao.CategoryPlayed> rows) {
        Map<String, Integer> map = new HashMap<>();
        if (rows != null) {
            for (GameHistoryDao.CategoryPlayed row : rows) {
                map.put(row.categoryId, row.played);
            }
        }
        return map;
    }
}
