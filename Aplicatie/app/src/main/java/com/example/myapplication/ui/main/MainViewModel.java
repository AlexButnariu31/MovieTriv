package com.example.myapplication.ui.main;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myapplication.MovieTriviaApp;
import com.example.myapplication.data.local.GameHistoryDao;
import com.example.myapplication.data.repository.ScoreRepository;
import com.example.myapplication.model.Category;
import com.example.myapplication.util.Event;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Starea ecranului principal: lista de categorii (cu numărul de întrebări și recordul personal),
 * filtrul ales în ChipGroup și mesajele pentru Snackbar.
 *
 * <p>Lista afișată se recalculează (MediatorLiveData) când se schimbă oricare dintre cele trei
 * surse: numărul de întrebări, recordurile din Room sau filtrul. ViewModel-ul supraviețuiește
 * rotirii, deci filtrul ales rămâne.</p>
 */
public class MainViewModel extends AndroidViewModel {

    private final ScoreRepository scoreRepository;
    /** UID-ul utilizatorului logat; istoricul din Room este separat pe conturi. */
    @NonNull
    private final String uid;

    private final MutableLiveData<CategoryFilter> filter = new MutableLiveData<>(CategoryFilter.ALL);
    private final MediatorLiveData<List<CategoryItem>> categories = new MediatorLiveData<>();
    private final MutableLiveData<Event<HistoryReset>> historyReset = new MutableLiveData<>();

    @Nullable
    private Map<String, Integer> questionCounts;
    private Map<String, Double> bestAverages = Collections.emptyMap();
    private List<CategoryItem> allItems = Collections.emptyList();

    public MainViewModel(@NonNull Application application) {
        super(application);
        MovieTriviaApp app = MovieTriviaApp.from(application);
        scoreRepository = app.getScoreRepository();
        FirebaseUser user = app.getAuthRepository().getCurrentUser();
        uid = user == null ? "" : user.getUid();

        categories.addSource(filter, value -> rebuild());
        if (!uid.isEmpty()) {
            categories.addSource(scoreRepository.observeBestAverages(uid), rows -> {
                bestAverages = toMap(rows);
                rebuild();
            });
        }
        rebuild();
        // întrebările nu se schimbă cât rulează aplicația, deci numărul lor se citește o dată
        app.getQuestionRepository().getQuestionCounts(counts -> {
            questionCounts = counts;
            rebuild();
        });
    }

    /** Cardurile care trec de filtrul ales. */
    @NonNull
    public LiveData<List<CategoryItem>> getCategories() {
        return categories;
    }

    @NonNull
    public CategoryFilter getFilter() {
        CategoryFilter value = filter.getValue();
        return value == null ? CategoryFilter.ALL : value;
    }

    public void setFilter(@NonNull CategoryFilter value) {
        if (value != filter.getValue()) {
            filter.setValue(value);
        }
    }

    /** Rezultatul unei resetări de istoric, de afișat o singură dată într-un Snackbar. */
    @NonNull
    public LiveData<Event<HistoryReset>> getHistoryReset() {
        return historyReset;
    }

    /** Cardul unei categorii, chiar dacă filtrul curent îl ascunde (de exemplu, pentru BottomSheet). */
    @Nullable
    public CategoryItem findItem(@Nullable String categoryId) {
        for (CategoryItem item : allItems) {
            if (item.getCategory().getId().equals(categoryId)) {
                return item;
            }
        }
        return null;
    }

    /**
     * Șterge istoricul local al utilizatorului pentru o categorie (după confirmare). Room
     * actualizează singur recordurile, deci cardul revine la „Încă nejucată”.
     */
    public void resetHistory(@NonNull Category category) {
        if (uid.isEmpty()) {
            return;
        }
        scoreRepository.resetHistory(uid, category.getId(),
                deleted -> historyReset.setValue(new Event<>(new HistoryReset(category, deleted))));
    }

    private void rebuild() {
        List<CategoryItem> items = new ArrayList<>(Category.ALL.size());
        for (Category category : Category.ALL) {
            Integer count = questionCounts == null ? null : questionCounts.get(category.getId());
            items.add(new CategoryItem(category,
                    count == null ? CategoryItem.UNKNOWN_COUNT : count,
                    bestAverages.get(category.getId())));
        }
        allItems = Collections.unmodifiableList(items);

        CategoryFilter current = getFilter();
        List<CategoryItem> visible = new ArrayList<>();
        for (CategoryItem item : items) {
            if (current.matches(item.getCategory())) {
                visible.add(item);
            }
        }
        categories.setValue(Collections.unmodifiableList(visible));
    }

    /** Câte partide s-au șters dintr-o categorie la „Resetează istoricul local”. */
    public static final class HistoryReset {
        @NonNull
        public final Category category;
        public final int deletedGames;

        HistoryReset(@NonNull Category category, int deletedGames) {
            this.category = category;
            this.deletedGames = deletedGames;
        }
    }

    @NonNull
    private static Map<String, Double> toMap(@Nullable List<GameHistoryDao.CategoryBest> rows) {
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, Double> map = new HashMap<>();
        for (GameHistoryDao.CategoryBest row : rows) {
            map.put(row.categoryId, row.bestAverage);
        }
        return map;
    }
}
