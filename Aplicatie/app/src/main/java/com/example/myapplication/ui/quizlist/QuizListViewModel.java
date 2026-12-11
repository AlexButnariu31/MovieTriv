package com.example.myapplication.ui.quizlist;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.VisibleForTesting;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myapplication.MovieTriviaApp;
import com.example.myapplication.data.local.GameHistoryDao;
import com.example.myapplication.data.repository.QuizRepository;
import com.example.myapplication.data.repository.ScoreRepository;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.QuizWithCategories;
import com.example.myapplication.util.Event;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Starea listei de quiz-uri a unei categorii: quiz-urile (din Room) cu recordul personal al
 * fiecăruia și mesajele de după „Resetează istoricul local”.
 *
 * <p>Lista se recalculează (MediatorLiveData) când se schimbă quiz-urile sau istoricul
 * partidelor, de exemplu când utilizatorul revine dintr-o partidă cu un record nou.</p>
 */
public class QuizListViewModel extends AndroidViewModel {

    private final QuizRepository quizRepository;
    private final ScoreRepository scoreRepository;
    /** UID-ul utilizatorului logat; istoricul din Room este separat pe conturi. */
    @NonNull
    private final String uid;

    private final MediatorLiveData<List<QuizItem>> quizzes = new MediatorLiveData<>();
    private final MutableLiveData<Event<HistoryReset>> historyReset = new MutableLiveData<>();

    @Nullable
    private Category category;
    @Nullable
    private List<QuizWithCategories> loaded;
    private Map<String, Double> bestAverages = Collections.emptyMap();

    public QuizListViewModel(@NonNull Application application) {
        super(application);
        MovieTriviaApp app = MovieTriviaApp.from(application);
        quizRepository = app.getQuizRepository();
        scoreRepository = app.getScoreRepository();
        FirebaseUser user = app.getAuthRepository().getCurrentUser();
        uid = user == null ? "" : user.getUid();
    }

    /** Se apelează din fiecare {@code onCreate()}; doar primul apel pornește încărcarea. */
    public void init(@NonNull Category newCategory) {
        if (category != null) {
            return;
        }
        category = newCategory;
        quizzes.addSource(quizRepository.observeQuizzes(newCategory), rows -> {
            loaded = rows;
            rebuild();
        });
        if (!uid.isEmpty()) {
            quizzes.addSource(scoreRepository.observeBestAverages(uid), rows -> {
                bestAverages = toMap(rows);
                rebuild();
            });
        }
    }

    /** Rândurile listei; nimic până la prima citire din Room. */
    @NonNull
    public LiveData<List<QuizItem>> getQuizzes() {
        return quizzes;
    }

    /** Rezultatul unei resetări de istoric, de afișat o singură dată într-un Snackbar. */
    @NonNull
    public LiveData<Event<HistoryReset>> getHistoryReset() {
        return historyReset;
    }

    /**
     * Șterge istoricul local al utilizatorului pentru un quiz (după confirmare). Room
     * actualizează singur recordurile, deci rândul revine la „Nejucat”.
     */
    public void resetHistory(@NonNull QuizItem item) {
        if (uid.isEmpty()) {
            return;
        }
        String title = item.getQuiz().getTitle();
        scoreRepository.resetHistory(uid, item.getId(),
                deleted -> historyReset.setValue(new Event<>(new HistoryReset(title, deleted))));
    }

    private void rebuild() {
        if (loaded == null || category == null) {
            return;
        }
        quizzes.setValue(buildItems(loaded, bestAverages, category.isAll()));
    }

    /**
     * Rândurile listei, în ordinea din Room, fiecare cu recordul lui. În lista General rândurile
     * își arată și categoriile.
     */
    @VisibleForTesting
    @NonNull
    static List<QuizItem> buildItems(@NonNull List<QuizWithCategories> rows,
                                     @NonNull Map<String, Double> bestAverages,
                                     boolean showCategories) {
        List<QuizItem> items = new ArrayList<>(rows.size());
        for (QuizWithCategories row : rows) {
            items.add(new QuizItem(row, bestAverages.get(row.quiz.getId()), showCategories));
        }
        return Collections.unmodifiableList(items);
    }

    @NonNull
    private static Map<String, Double> toMap(@Nullable List<GameHistoryDao.QuizBest> rows) {
        if (rows == null || rows.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, Double> map = new HashMap<>();
        for (GameHistoryDao.QuizBest row : rows) {
            map.put(row.quizId, row.bestAverage);
        }
        return map;
    }

    /** Câte partide s-au șters dintr-un quiz la „Resetează istoricul local”. */
    public static final class HistoryReset {
        @NonNull
        public final String quizTitle;
        public final int deletedGames;

        HistoryReset(@NonNull String quizTitle, int deletedGames) {
            this.quizTitle = quizTitle;
            this.deletedGames = deletedGames;
        }
    }
}
