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
import com.example.myapplication.data.repository.PlayerStatsLiveData;
import com.example.myapplication.data.repository.QuizRepository;
import com.example.myapplication.data.repository.ScoreRepository;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.PlayerStats;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Starea ecranului principal, de sus în jos: cardul „Statistici” (scorul total, partidele,
 * quiz-urile terminate), grupul „Genuri” și grupul „Colecții”, fiecare card de categorie cu
 * numărul de quiz-uri și câte dintre ele a jucat utilizatorul.
 *
 * <p>Lista se recalculează (MediatorLiveData) când se schimbă oricare dintre surse: profilul din
 * Firestore, numărul de quiz-uri sau istoricul partidelor din Room.</p>
 */
public class MainViewModel extends AndroidViewModel {

    private final MediatorLiveData<List<HomeItem>> items = new MediatorLiveData<>();

    private PlayerStats stats = PlayerStats.EMPTY;
    @Nullable
    private Map<String, Integer> quizCounts;
    private Map<String, Integer> played = Collections.emptyMap();

    public MainViewModel(@NonNull Application application) {
        super(application);
        MovieTriviaApp app = MovieTriviaApp.from(application);
        QuizRepository quizRepository = app.getQuizRepository();
        ScoreRepository scoreRepository = app.getScoreRepository();
        FirebaseUser user = app.getAuthRepository().getCurrentUser();
        String uid = user == null ? "" : user.getUid();

        items.addSource(new PlayerStatsLiveData(app.getAuthRepository(), scoreRepository,
                quizRepository, uid), value -> {
            stats = value;
            rebuild();
        });
        items.addSource(quizRepository.observeCategoryCounts(), rows -> {
            quizCounts = countsOf(rows);
            rebuild();
        });
        if (!uid.isEmpty()) {
            items.addSource(scoreRepository.observePlayedPerCategory(uid), rows -> {
                played = playedOf(rows);
                rebuild();
            });
        }
        rebuild();
    }

    /** Rândurile grilei, în ordinea de pe ecran. */
    @NonNull
    public LiveData<List<HomeItem>> getItems() {
        return items;
    }

    private void rebuild() {
        items.setValue(buildItems(stats, quizCounts, played));
    }

    /**
     * Grila: cardul „Statistici”, titlul „Genuri”, cele 6 genuri, titlul „Colecții” și cele 5
     * colecții. General numără toate quiz-urile și toate quiz-urile jucate; cât timp numerele
     * nu sunt citite, cardurile arată „Se încarcă…”.
     */
    @VisibleForTesting
    @NonNull
    static List<HomeItem> buildItems(@NonNull PlayerStats stats,
                                     @Nullable Map<String, Integer> quizCounts,
                                     @NonNull Map<String, Integer> played) {
        List<HomeItem> items = new ArrayList<>(Category.ALL.size() + 3);
        items.add(new HomeItem.Stats(stats));
        Category.Group group = null;
        for (Category category : Category.ALL) {
            if (category.getGroup() != group) {
                group = category.getGroup();
                items.add(new HomeItem.Header(group));
            }
            int count;
            int playedCount;
            if (category.isAll()) {
                count = stats.isQuizCountKnown() ? stats.getTotalQuizzes() : HomeItem.UNKNOWN_COUNT;
                playedCount = stats.getQuizzesPlayed();
            } else {
                Integer value = quizCounts == null ? null : quizCounts.get(category.getId());
                count = quizCounts == null ? HomeItem.UNKNOWN_COUNT : value == null ? 0 : value;
                Integer playedValue = played.get(category.getId());
                playedCount = playedValue == null ? 0 : playedValue;
            }
            items.add(new HomeItem.CategoryCard(category, count, playedCount));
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
