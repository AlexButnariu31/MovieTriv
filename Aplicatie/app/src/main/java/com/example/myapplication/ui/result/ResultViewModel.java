package com.example.myapplication.ui.result;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;

import com.example.myapplication.MovieTriviaApp;
import com.example.myapplication.R;
import com.example.myapplication.data.repository.ScoreRepository;
import com.example.myapplication.model.GameHistory;
import com.example.myapplication.model.QuizWithCategories;
import com.example.myapplication.ui.quiz.QuizResult;
import com.example.myapplication.util.Event;
import com.example.myapplication.util.Validators;
import com.google.firebase.auth.FirebaseUser;

/**
 * Salvează partida terminată (taskurile 33–34) și spune ecranului de rezultat dacă este un
 * record nou.
 *
 * <p>Partida se salvează o singură dată: la rotirea ecranului ViewModel-ul rămâne același, iar
 * dacă Android oprește procesul și recreează ecranul, {@link SavedStateHandle} își amintește că
 * partida a fost deja salvată (și dacă a fost record).</p>
 */
public class ResultViewModel extends AndroidViewModel {

    private static final String KEY_SAVED = "saved";
    private static final String KEY_NEW_RECORD = "new_record";

    private final SavedStateHandle state;
    private final ScoreRepository scoreRepository;
    private final MovieTriviaApp app;
    private final MutableLiveData<Event<Integer>> message = new MutableLiveData<>();

    public ResultViewModel(@NonNull Application application, @NonNull SavedStateHandle state) {
        super(application);
        this.state = state;
        app = MovieTriviaApp.from(application);
        scoreRepository = app.getScoreRepository();
    }

    /** Quiz-ul jucat, pentru titlul de pe ecran ({@code null} dacă nu există). */
    @NonNull
    public LiveData<QuizWithCategories> observeQuiz(@NonNull String quizId) {
        return app.getQuizRepository().observeQuiz(quizId);
    }

    /** {@code true} dacă partida este un record personal în quiz; gol până la salvare. */
    @NonNull
    public LiveData<Boolean> getNewRecord() {
        return state.getLiveData(KEY_NEW_RECORD);
    }

    /** Mesaje de afișat o singură dată (Snackbar), ca ID-uri din strings.xml. */
    @NonNull
    public LiveData<Event<Integer>> getMessage() {
        return message;
    }

    /** Salvează partida, dacă nu a fost deja salvată de acest ecran. */
    public void saveOnce(@NonNull QuizResult result) {
        if (Boolean.TRUE.equals(state.get(KEY_SAVED))) {
            return;
        }
        FirebaseUser user = app.getAuthRepository().getCurrentUser();
        if (user == null) {
            return;
        }
        state.set(KEY_SAVED, true);
        GameHistory game = GameHistory.of(user.getUid(), result.getQuizId(),
                result.getQuestionCount(), result.getCorrectCount(), result.getScore(),
                System.currentTimeMillis());
        String displayName = Validators.defaultDisplayName(user.getDisplayName(), user.getEmail());
        scoreRepository.saveGame(game, displayName, new ScoreRepository.SaveListener() {
            @Override
            public void onSavedLocally(boolean newRecord) {
                state.set(KEY_NEW_RECORD, newRecord);
            }

            @Override
            public void onLeaderboardUpdateFailed(boolean offline) {
                // doar un record schimbă clasamentul; o partidă mai slabă nu are ce trimite
                if (Boolean.TRUE.equals(state.get(KEY_NEW_RECORD))) {
                    message.setValue(new Event<>(offline
                            ? R.string.result_leaderboard_offline
                            : R.string.result_leaderboard_refused));
                }
            }
        });
    }
}
