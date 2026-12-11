package com.example.myapplication.ui.quiz;

import android.app.Application;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.myapplication.MovieTriviaApp;
import com.example.myapplication.data.repository.QuizRepository;
import com.example.myapplication.model.Question;
import com.example.myapplication.model.QuizWithCategories;
import com.example.myapplication.util.Event;
import com.example.myapplication.util.QuestionShuffler;
import com.example.myapplication.util.ScoreCalculator;

import java.util.List;
import java.util.Random;

/**
 * Logica unei partide (taskul 27): încarcă cele 10 întrebări ale quiz-ului, mereu în aceeași
 * ordine (doar variantele de răspuns se amestecă), ține scorul și temporizatorul, primește
 * răspunsurile și trece la întrebarea următoare. O dată pe partidă, jucătorul poate sări peste o
 * întrebare ({@link #skip()}).
 *
 * <p>Temporizatorul (CountDownTimer) și pauza de 1,5 s de după răspuns stau aici, nu în
 * Activity: ViewModel-ul supraviețuiește rotirii ecranului, deci jocul nu se resetează.
 * Jocul se oprește cât ecranul nu este vizibil (aplicația în fundal), cât fereastra nu are
 * focusul (ecranul Recents, bara de notificări) și cât este deschis dialogul „Părăsești jocul?”,
 * apoi continuă de unde a rămas.</p>
 */
public class QuizViewModel extends AndroidViewModel {

    /** Cât timp rămâne afișat răspunsul corect înainte de întrebarea următoare. */
    public static final long REVEAL_DELAY_MS = 1500;
    private static final long TICK_MS = 100;

    private final QuizRepository quizRepository;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable advance = this::nextQuestion;

    private final MutableLiveData<QuizState> state = new MutableLiveData<>();
    private final MutableLiveData<Long> timeLeftMs = new MutableLiveData<>();
    private final MutableLiveData<Event<Boolean>> answerFeedback = new MutableLiveData<>();
    private final MutableLiveData<Event<QuizResult>> finished = new MutableLiveData<>();
    private final MutableLiveData<Boolean> loadFailed = new MutableLiveData<>(false);

    private String quizId;
    private List<Question> questions;
    private long timePerQuestionMs;
    private int index;
    private int score;
    private int correctCount;
    /** Săritura peste o întrebare a fost folosită în partida aceasta. */
    private boolean skipUsed;

    private boolean started;
    private boolean cleared;
    private boolean over;
    /** Răspunsul este afișat, iar trecerea la întrebarea următoare așteaptă. */
    private boolean advancePending;
    @Nullable
    private CountDownTimer timer;
    private long remainingMs;

    private boolean inBackground;
    private boolean windowFocusLost;
    private boolean exitDialogShown;
    private boolean paused;

    public QuizViewModel(@NonNull Application application) {
        super(application);
        quizRepository = MovieTriviaApp.from(application).getQuizRepository();
    }

    /**
     * Pornește partida. Se apelează din fiecare {@code onCreate()}, dar doar primul apel are
     * efect, deci după rotire jocul continuă.
     */
    public void start(@NonNull String quizId, int secondsPerQuestion) {
        if (started) {
            return;
        }
        started = true;
        this.quizId = quizId;
        timePerQuestionMs = secondsPerQuestion * 1000L;
        quizRepository.getQuizQuestions(quizId, loaded -> {
            if (cleared) {
                return;
            }
            if (loaded.isEmpty()) {
                loadFailed.setValue(true);
                return;
            }
            questions = QuestionShuffler.prepare(loaded, new Random());
            showQuestion(0);
        });
    }

    /** Quiz-ul jucat, pentru titlul de sus ({@code null} dacă nu există). */
    @NonNull
    public LiveData<QuizWithCategories> observeQuiz(@NonNull String id) {
        return quizRepository.observeQuiz(id);
    }

    @NonNull
    public LiveData<QuizState> getState() {
        return state;
    }

    /** Timpul rămas pentru întrebarea curentă, în milisecunde. */
    @NonNull
    public LiveData<Long> getTimeLeftMs() {
        return timeLeftMs;
    }

    public long getTimePerQuestionMs() {
        return timePerQuestionMs;
    }

    /** După fiecare răspuns (sau timp expirat): {@code true} dacă răspunsul a fost corect. */
    @NonNull
    public LiveData<Event<Boolean>> getAnswerFeedback() {
        return answerFeedback;
    }

    /** Partida s-a terminat; conține rezultatul pentru ResultActivity. */
    @NonNull
    public LiveData<Event<QuizResult>> getFinished() {
        return finished;
    }

    @NonNull
    public LiveData<Boolean> getLoadFailed() {
        return loadFailed;
    }

    /** Utilizatorul a ales varianta {@code optionIndex} (0–3). */
    public void answer(int optionIndex) {
        QuizState current = state.getValue();
        if (current == null || current.isRevealed() || paused || over) {
            return;
        }
        stopTimer();
        Question question = current.getQuestion();
        boolean correct = question.isCorrect(optionIndex);
        int points = ScoreCalculator.pointsFor(correct, remainingMs, timePerQuestionMs);
        score += points;
        if (correct) {
            correctCount++;
        }
        reveal(optionIndex, false, points, false);
        answerFeedback.setValue(new Event<>(correct));
    }

    /**
     * Sare peste întrebarea curentă (taskul 45), o singură dată pe partidă: 0 puncte, dar nu se
     * numără ca greșită. Nu are efect după alegerea unui răspuns sau cât jocul este pe pauză.
     *
     * @return dacă întrebarea a fost sărită
     */
    public boolean skip() {
        QuizState current = state.getValue();
        if (skipUsed || current == null || current.isRevealed() || paused || over) {
            return false;
        }
        stopTimer();
        skipUsed = true;
        reveal(QuizState.NO_SELECTION, false, 0, true);
        return true;
    }

    public boolean isSkipUsed() {
        return skipUsed;
    }

    /** Activity-ul a trecut în fundal ({@code onStop}) sau a revenit ({@code onStart}). */
    public void setInBackground(boolean inBackground) {
        this.inBackground = inBackground;
        updatePaused();
    }

    /**
     * Fereastra jocului a pierdut sau a primit focusul. În ecranul Recents activitatea rămâne
     * „resumed” (nu se apelează onPause/onStop), deci doar pierderea focusului arată că
     * utilizatorul nu mai vede jocul.
     */
    public void setWindowFocused(boolean focused) {
        windowFocusLost = !focused;
        updatePaused();
    }

    /** Dialogul „Părăsești jocul?” oprește temporizatorul cât este deschis. */
    public void setExitDialogShown(boolean shown) {
        exitDialogShown = shown;
        updatePaused();
    }

    public boolean isExitDialogShown() {
        return exitDialogShown;
    }

    @Override
    protected void onCleared() {
        cleared = true;
        stopTimer();
        handler.removeCallbacksAndMessages(null);
    }

    private void showQuestion(int newIndex) {
        index = newIndex;
        remainingMs = timePerQuestionMs;
        state.setValue(new QuizState(questions.get(index), index, questions.size(), score,
                correctCount, QuizState.NO_SELECTION, false, false, 0, false, !skipUsed));
        timeLeftMs.setValue(remainingMs);
        if (!paused) {
            startTimer();
        }
    }

    private void onTimeUp() {
        QuizState current = state.getValue();
        if (current == null || current.isRevealed()) {
            return;
        }
        remainingMs = 0;
        timeLeftMs.setValue(0L);
        reveal(QuizState.NO_SELECTION, true, 0, false);
        answerFeedback.setValue(new Event<>(false));
    }

    private void reveal(int selectedIndex, boolean timedOut, int points, boolean skipped) {
        state.setValue(new QuizState(questions.get(index), index, questions.size(), score,
                correctCount, selectedIndex, true, timedOut, points, skipped, !skipUsed));
        advancePending = true;
        if (!paused) {
            handler.postDelayed(advance, REVEAL_DELAY_MS);
        }
    }

    private void nextQuestion() {
        advancePending = false;
        if (index + 1 < questions.size()) {
            showQuestion(index + 1);
        } else {
            over = true;
            finished.setValue(new Event<>(new QuizResult(quizId, questions.size(),
                    correctCount, score, skipUsed ? 1 : 0)));
        }
    }

    private void updatePaused() {
        boolean shouldPause = inBackground || windowFocusLost || exitDialogShown;
        if (shouldPause == paused) {
            return;
        }
        paused = shouldPause;
        if (paused) {
            stopTimer();
            handler.removeCallbacks(advance);
        } else if (questions != null && !over) {
            if (advancePending) {
                handler.postDelayed(advance, REVEAL_DELAY_MS);
            } else {
                startTimer();
            }
        }
    }

    private void startTimer() {
        stopTimer();
        timer = new CountDownTimer(remainingMs, TICK_MS) {
            @Override
            public void onTick(long millisUntilFinished) {
                remainingMs = millisUntilFinished;
                timeLeftMs.setValue(millisUntilFinished);
            }

            @Override
            public void onFinish() {
                timer = null;
                onTimeUp();
            }
        }.start();
    }

    private void stopTimer() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }
}
