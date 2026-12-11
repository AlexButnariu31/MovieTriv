package com.example.myapplication.ui.leaderboard;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myapplication.MovieTriviaApp;
import com.example.myapplication.R;
import com.example.myapplication.data.repository.LeaderboardRepository;
import com.example.myapplication.data.repository.QuizRepository;
import com.example.myapplication.model.LeaderboardEntry;
import com.example.myapplication.model.QuizWithCategories;
import com.example.myapplication.model.UserProfile;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestoreException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Starea ecranului de clasament (taskurile 36–38): clasamentul ales (global sau un quiz),
 * rândurile, încărcarea, datele offline și erorile. Supraviețuiește rotirii, deci clasamentul
 * nu se descarcă din nou.
 */
public class LeaderboardViewModel extends AndroidViewModel {

    private static final String TAG = "LeaderboardViewModel";

    /** Tot ce afișează ecranul la un moment dat. */
    public static final class UiState {
        public final boolean loading;
        @NonNull
        public final List<LeaderboardItem> items;
        /** Răspunsul a venit din memoria locală (fără internet). */
        public final boolean fromCache;
        /** ID-ul mesajului de eroare sau 0 dacă nu este eroare. */
        @StringRes
        public final int errorMessage;

        UiState(boolean loading, @NonNull List<LeaderboardItem> items, boolean fromCache,
                @StringRes int errorMessage) {
            this.loading = loading;
            this.items = items;
            this.fromCache = fromCache;
            this.errorMessage = errorMessage;
        }
    }

    private final LeaderboardRepository repository;
    private final QuizRepository quizRepository;
    private final String currentUid;
    private final MutableLiveData<UiState> state = new MutableLiveData<>(
            new UiState(true, Collections.emptyList(), false, 0));

    /** Quiz-ul ales sau {@code null} pentru clasamentul global. */
    @Nullable
    private String quizId;
    private boolean initialized;
    /** Crește la fiecare cerere, ca un răspuns întârziat pentru alt clasament să fie ignorat. */
    private int requestId;

    public LeaderboardViewModel(@NonNull Application application) {
        super(application);
        MovieTriviaApp app = MovieTriviaApp.from(application);
        repository = app.getLeaderboardRepository();
        quizRepository = app.getQuizRepository();
        FirebaseUser user = app.getAuthRepository().getCurrentUser();
        currentUid = user == null ? "" : user.getUid();
    }

    @NonNull
    public LiveData<UiState> getState() {
        return state;
    }

    @Nullable
    public String getQuizId() {
        return quizId;
    }

    /** Quiz-ul unui clasament, pentru titlul chip-ului ({@code null} dacă nu există). */
    @NonNull
    public LiveData<QuizWithCategories> observeQuiz(@NonNull String id) {
        return quizRepository.observeQuiz(id);
    }

    /** Prima deschidere a ecranului: încarcă clasamentul cerut prin Intent (sau cel global). */
    public void init(@Nullable String initialQuizId) {
        if (initialized) {
            return;
        }
        initialized = true;
        quizId = initialQuizId;
        load(false);
    }

    /** Alegerea unui Chip: global ({@code null}) sau quiz-ul. */
    public void select(@Nullable String newQuizId) {
        if (Objects.equals(quizId, newQuizId)) {
            return;
        }
        quizId = newQuizId;
        load(false);
    }

    /** Swipe-to-refresh sau butonul „Reîncearcă”: păstrează rândurile până vin cele noi. */
    public void refresh() {
        load(true);
    }

    private void load(boolean keepItems) {
        int request = ++requestId;
        UiState current = state.getValue();
        List<LeaderboardItem> shown = keepItems && current != null
                ? current.items
                : Collections.emptyList();
        state.setValue(new UiState(true, shown, false, 0));

        String quiz = quizId;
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

    private void showRows(@NonNull List<LeaderboardItem> items, boolean fromCache) {
        state.setValue(new UiState(false, items, fromCache, 0));
    }

    private void showError(@NonNull Exception error, @NonNull List<LeaderboardItem> shown) {
        // pentru indexul lipsă (FAILED_PRECONDITION), mesajul din Logcat conține linkul care îl creează
        Log.w(TAG, "Clasamentul nu a putut fi încărcat", error);
        state.setValue(new UiState(false, shown, false, messageFor(error)));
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
