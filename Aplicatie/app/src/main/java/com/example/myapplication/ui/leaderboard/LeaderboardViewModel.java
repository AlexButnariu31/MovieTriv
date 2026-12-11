package com.example.myapplication.ui.leaderboard;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;

import com.example.myapplication.MovieTriviaApp;
import com.example.myapplication.R;
import com.example.myapplication.data.repository.LeaderboardRepository;
import com.example.myapplication.data.repository.PlayerStatsLiveData;
import com.example.myapplication.data.repository.QuizRepository;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.LeaderboardEntry;
import com.example.myapplication.model.PlayerStats;
import com.example.myapplication.model.QuizWithCategories;
import com.example.myapplication.model.UserProfile;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Starea ecranului Statistici (fostul Clasament): „Statisticile mele”, tab-ul ales (Global sau
 * Pe quiz), quiz-ul ales în lista derulantă și clasamentul afișat (sau, până la alegerea unui
 * quiz, cele mai populare quiz-uri), cu încărcarea, datele offline și erorile. Supraviețuiește rotirii, deci clasamentul nu se descarcă din nou.
 */
public class LeaderboardViewModel extends AndroidViewModel {

    private static final String TAG = "LeaderboardViewModel";

    /** Câte quiz-uri populare se afișează. */
    static final int POPULAR_COUNT = 3;

    /** Tot ce afișează ecranul la un moment dat. */
    public static final class UiState {
        public final boolean loading;
        @NonNull
        public final List<LeaderboardItem> items;
        /** Cele mai populare quiz-uri, doar cât timp nu este ales niciunul. */
        @NonNull
        public final List<PopularQuiz> popular;
        /** Răspunsul a venit din memoria locală (fără internet). */
        public final boolean fromCache;
        /** ID-ul mesajului de eroare sau 0 dacă nu este eroare. */
        @StringRes
        public final int errorMessage;

        UiState(boolean loading, @NonNull List<LeaderboardItem> items,
                @NonNull List<PopularQuiz> popular, boolean fromCache,
                @StringRes int errorMessage) {
            this.loading = loading;
            this.items = items;
            this.popular = popular;
            this.fromCache = fromCache;
            this.errorMessage = errorMessage;
        }

        /** Nu este nimic de afișat în listă. */
        public boolean isEmpty() {
            return items.isEmpty() && popular.isEmpty();
        }
    }

    private final LeaderboardRepository repository;
    private final QuizRepository quizRepository;
    private final String currentUid;
    private final MediatorLiveData<UiState> state = new MediatorLiveData<>(
            new UiState(true, Collections.emptyList(), Collections.emptyList(), false, 0));
    private final LiveData<List<QuizWithCategories>> quizzes;
    private final LiveData<PlayerStats> playerStats;

    /** Tab-ul „Pe quiz” este ales (altfel, „Global”). */
    private boolean quizTab;
    /** Quiz-ul ales în lista derulantă sau {@code null} cât timp nu a fost ales niciunul. */
    @Nullable
    private String quizId;
    private boolean initialized;
    /** Recordurile tuturor jucătorilor, din care se află cele mai populare quiz-uri. */
    private List<LeaderboardEntry> records = Collections.emptyList();
    /** Crește la fiecare cerere, ca un răspuns întârziat pentru alt clasament să fie ignorat. */
    private int requestId;

    public LeaderboardViewModel(@NonNull Application application) {
        super(application);
        MovieTriviaApp app = MovieTriviaApp.from(application);
        repository = app.getLeaderboardRepository();
        quizRepository = app.getQuizRepository();
        FirebaseUser user = app.getAuthRepository().getCurrentUser();
        currentUid = user == null ? "" : user.getUid();
        playerStats = new PlayerStatsLiveData(app.getAuthRepository(), app.getScoreRepository(),
                quizRepository, currentUid);
        quizzes = quizRepository.observeQuizzes(Category.GENERAL);
        // titlurile vin din baza locală, separat de recorduri: oricare poate ajunge primul
        state.addSource(quizzes, rows -> {
            UiState current = state.getValue();
            if (isWaitingForQuiz() && current != null) {
                state.setValue(new UiState(current.loading, Collections.emptyList(),
                        popularQuizzes(), current.fromCache, current.errorMessage));
            }
        });
    }

    @NonNull
    public LiveData<UiState> getState() {
        return state;
    }

    /** „Statisticile mele”: scorul total, partidele, quiz-urile terminate, media pe întrebare. */
    @NonNull
    public LiveData<PlayerStats> getPlayerStats() {
        return playerStats;
    }

    /** Toate quiz-urile, pentru lista derulantă a tab-ului „Pe quiz”. */
    @NonNull
    public LiveData<List<QuizWithCategories>> getQuizzes() {
        return quizzes;
    }

    public boolean isQuizTab() {
        return quizTab;
    }

    /** Quiz-ul ales în lista derulantă ({@code null} dacă nu a fost ales încă). */
    @Nullable
    public String getSelectedQuizId() {
        return quizId;
    }

    /**
     * Prima deschidere a ecranului: pentru un quiz (din rezultat sau din meniul contextual),
     * tab-ul „Pe quiz” cu acel quiz ales; altfel, clasamentul global.
     */
    public void init(@Nullable String initialQuizId) {
        if (initialized) {
            return;
        }
        initialized = true;
        quizTab = initialQuizId != null;
        quizId = initialQuizId;
        load(false);
    }

    /** Alegerea unui tab: „Global” ({@code false}) sau „Pe quiz” ({@code true}). */
    public void selectTab(boolean newQuizTab) {
        if (quizTab == newQuizTab) {
            return;
        }
        quizTab = newQuizTab;
        load(false);
    }

    /** Alegerea unui quiz din lista derulantă. */
    public void selectQuiz(@NonNull String newQuizId) {
        if (newQuizId.equals(quizId)) {
            return;
        }
        quizId = newQuizId;
        if (quizTab) {
            load(false);
        }
    }

    /** Swipe-to-refresh sau butonul „Reîncearcă”: păstrează rândurile până vin cele noi. */
    public void refresh() {
        load(true);
    }

    /** Tab-ul „Pe quiz” este ales, dar niciun quiz: ecranul arată cele mai populare. */
    public boolean isWaitingForQuiz() {
        return quizTab && quizId == null;
    }

    private void load(boolean keepItems) {
        int request = ++requestId;
        if (isWaitingForQuiz()) {
            loadPopular(request);
            return;
        }
        UiState current = state.getValue();
        List<LeaderboardItem> shown = keepItems && current != null
                ? current.items
                : Collections.emptyList();
        state.setValue(new UiState(true, shown, Collections.emptyList(), false, 0));

        String quiz = quizTab ? quizId : null;
        if (quiz == null) {
            repository.loadGlobal(new LeaderboardRepository.Callback<UserProfile>() {
                @Override
                public void onLoaded(@NonNull List<UserProfile> rows, boolean fromCache) {
                    if (request == requestId) {
                        showRows(globalItems(rows, currentUid), fromCache);
                    }
                }

                @Override
                public void onError(@NonNull Exception error) {
                    if (request == requestId) {
                        showError(error, shown);
                    }
                }
            });
        } else {
            repository.loadQuiz(quiz, new LeaderboardRepository.Callback<LeaderboardEntry>() {
                @Override
                public void onLoaded(@NonNull List<LeaderboardEntry> rows, boolean fromCache) {
                    if (request == requestId) {
                        showRows(quizItems(rows, currentUid), fromCache);
                    }
                }

                @Override
                public void onError(@NonNull Exception error) {
                    if (request == requestId) {
                        showError(error, shown);
                    }
                }
            });
        }
    }

    /** Cele mai populare quiz-uri; cele deja aflate rămân pe ecran până vin datele noi. */
    private void loadPopular(int request) {
        state.setValue(new UiState(true, Collections.emptyList(), popularQuizzes(), false, 0));
        repository.loadRecords(new LeaderboardRepository.Callback<LeaderboardEntry>() {
            @Override
            public void onLoaded(@NonNull List<LeaderboardEntry> rows, boolean fromCache) {
                if (request == requestId) {
                    records = rows;
                    state.setValue(new UiState(false, Collections.emptyList(), popularQuizzes(),
                            fromCache, 0));
                }
            }

            @Override
            public void onError(@NonNull Exception error) {
                if (request == requestId) {
                    showError(error, Collections.emptyList());
                }
            }
        });
    }

    @NonNull
    private List<PopularQuiz> popularQuizzes() {
        List<QuizWithCategories> known = quizzes.getValue();
        return PopularQuiz.top(records, known == null ? Collections.emptyList() : known,
                currentUid, POPULAR_COUNT);
    }

    private void showRows(@NonNull List<LeaderboardItem> items, boolean fromCache) {
        state.setValue(new UiState(false, items, Collections.emptyList(), fromCache, 0));
    }

    private void showError(@NonNull Exception error, @NonNull List<LeaderboardItem> shown) {
        // pentru indexul lipsă (FAILED_PRECONDITION), mesajul din Logcat conține linkul care îl creează
        Log.w(TAG, "Clasamentul nu a putut fi încărcat", error);
        state.setValue(new UiState(false, shown,
                isWaitingForQuiz() ? popularQuizzes() : Collections.emptyList(),
                false, messageFor(error)));
    }

    @StringRes
    static int messageFor(@NonNull Exception error) {
        if (error instanceof FirebaseFirestoreException
                && ((FirebaseFirestoreException) error).getCode()
                == FirebaseFirestoreException.Code.UNAVAILABLE) {
            return R.string.leaderboard_error_offline;
        }
        return R.string.leaderboard_error;
    }

    /** Rândurile clasamentului global; la scor total egal, utilizatorii împart locul. */
    @NonNull
    static List<LeaderboardItem> globalItems(@NonNull List<UserProfile> rows, @NonNull String currentUid) {
        int[] positions = LeaderboardRanking.positions(rows,
                (previous, next) -> previous.getTotalScore() == next.getTotalScore());
        List<LeaderboardItem> items = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            items.add(LeaderboardItem.global(positions[i], rows.get(i), currentUid));
        }
        return items;
    }

    /**
     * Rândurile clasamentului unui quiz; împart locul doar recordurile cu același punctaj
     * mediu și același număr de întrebări (la medie egală câștigă quiz-ul mai lung).
     */
    @NonNull
    static List<LeaderboardItem> quizItems(@NonNull List<LeaderboardEntry> rows,
                                           @NonNull String currentUid) {
        int[] positions = LeaderboardRanking.positions(rows,
                (previous, next) -> previous.getAverage() == next.getAverage()
                        && previous.getQuestionCount() == next.getQuestionCount());
        List<LeaderboardItem> items = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            items.add(LeaderboardItem.quiz(positions[i], rows.get(i), currentUid));
        }
        return items;
    }
}
