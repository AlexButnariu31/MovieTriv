package com.example.myapplication.ui.quiz;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.util.Log;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.ViewModelProvider;

import com.example.myapplication.MovieTriviaApp;
import com.example.myapplication.R;
import com.example.myapplication.data.local.GamePreferences;
import com.example.myapplication.databinding.ActivityQuizBinding;
import com.example.myapplication.model.Question;
import com.example.myapplication.ui.result.ResultActivity;
import com.example.myapplication.util.ShakeDetector;
import com.example.myapplication.util.SoundEffects;
import com.example.myapplication.util.WindowInsetsHelper;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;

/**
 * Ecranul de joc (etapa 6). Toată logica stă în {@link QuizViewModel}; aici doar se afișează
 * starea și se trimit răspunsurile. Scuturarea telefonului sare peste întrebare, o dată pe joc.
 *
 * <p>Primește prin Intent ID-ul quiz-ului (vezi {@link #start}).
 * Back cere confirmare („Părăsești jocul?”) printr-un {@link OnBackPressedCallback}. La final se
 * deschide ResultActivity, iar acest ecran se închide, ca Back să nu revină în jocul terminat.</p>
 */
public class QuizActivity extends AppCompatActivity {

    private static final String TAG = "QuizActivity";
    private static final String EXTRA_QUIZ_ID = "com.example.myapplication.extra.QUIZ_ID";

    /** Variantele care nu sunt nici alese, nici corecte se estompează după răspuns. */
    private static final float DIMMED_ALPHA = 0.6f;
    /** Sub această fracțiune din timp, bara temporizatorului devine roșie. */
    private static final double LOW_TIME_FRACTION = 0.3;
    private static final int TIMER_PROGRESS_MAX = 1000;

    private ActivityQuizBinding binding;
    private QuizViewModel viewModel;
    private MaterialButton[] answerButtons;
    private ColorStateList defaultBackground;
    private ColorStateList defaultTextColor;
    private int timerColor;
    private int timerLowColor;
    @Nullable
    private SoundEffects soundEffects;
    private ShakeDetector shakeDetector;
    @Nullable
    private AlertDialog exitDialog;
    private boolean leaving;

    /** Pornește quiz-ul dat (cele 10 întrebări ale lui). */
    public static void start(@NonNull Context context, @NonNull String quizId) {
        context.startActivity(new Intent(context, QuizActivity.class)
                .putExtra(EXTRA_QUIZ_ID, quizId));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String quizId = getIntent().getStringExtra(EXTRA_QUIZ_ID);
        if (quizId == null) {
            Log.w(TAG, "Lipsește ID-ul quiz-ului");
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        binding = ActivityQuizBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        WindowInsetsHelper.applySystemBarsAndIme(binding.main);

        GamePreferences preferences = MovieTriviaApp.from(this).getGamePreferences();
        if (preferences.isSoundEnabled()) {
            soundEffects = new SoundEffects(this);
        }

        answerButtons = new MaterialButton[]{binding.buttonAnswer1, binding.buttonAnswer2,
                binding.buttonAnswer3, binding.buttonAnswer4};
        defaultBackground = answerButtons[0].getBackgroundTintList();
        defaultTextColor = answerButtons[0].getTextColors();
        timerColor = binding.progressTimer.getIndicatorColor()[0];
        timerLowColor = ContextCompat.getColor(this, R.color.md_theme_error);
        binding.progressTimer.setMax(TIMER_PROGRESS_MAX);

        shakeDetector = new ShakeDetector(this, this::onShake);
        viewModel = new ViewModelProvider(this).get(QuizViewModel.class);
        viewModel.start(quizId, preferences.getSecondsPerQuestion());
        viewModel.observeQuiz(quizId).observe(this, quiz -> binding.textCategory.setText(
                quiz == null ? "" : quiz.quiz.getTitle()));

        for (int i = 0; i < answerButtons.length; i++) {
            int option = i;
            answerButtons[i].setOnClickListener(v -> viewModel.answer(option));
        }
        binding.buttonClose.setOnClickListener(v -> showExitDialog());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                showExitDialog();
            }
        });

        viewModel.getState().observe(this, this::render);
        viewModel.getTimeLeftMs().observe(this, this::renderTimer);
        viewModel.getAnswerFeedback().observe(this, event -> {
            Boolean correct = event.getContentIfNotHandled();
            if (correct != null && soundEffects != null) {
                soundEffects.playAnswer(correct);
            }
        });
        viewModel.getFinished().observe(this, event -> {
            QuizResult result = event.getContentIfNotHandled();
            if (result != null) {
                ResultActivity.start(this, result);
                finish();
            }
        });
        viewModel.getLoadFailed().observe(this, failed -> {
            if (Boolean.TRUE.equals(failed)) {
                Toast.makeText(this, R.string.quiz_load_error, Toast.LENGTH_LONG).show();
                finish();
            }
        });

        // dialogul era deschis înainte de rotire: îl redeschidem (jocul a rămas pe pauză)
        if (viewModel.isExitDialogShown()) {
            showExitDialog();
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (viewModel != null) {
            viewModel.setInBackground(false);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (shakeDetector != null && !viewModel.isSkipUsed()) {
            shakeDetector.start();
        }
    }

    @Override
    protected void onPause() {
        if (shakeDetector != null) {
            shakeDetector.stop();
        }
        super.onPause();
    }

    @Override
    protected void onStop() {
        if (viewModel != null) {
            viewModel.setInBackground(true);
        }
        super.onStop();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (viewModel != null) {
            viewModel.setWindowFocused(hasFocus);
        }
    }

    @Override
    protected void onDestroy() {
        if (exitDialog != null) {
            exitDialog.dismiss();
        }
        if (soundEffects != null) {
            soundEffects.release();
        }
        super.onDestroy();
    }

    /** Telefonul a fost scuturat: sărim peste întrebare, dacă se mai poate. */
    private void onShake() {
        if (viewModel.skip()) {
            binding.getRoot().performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            shakeDetector.stop(); // o singură dată pe joc
        }
    }

    private void showExitDialog() {
        if (exitDialog != null) {
            return;
        }
        viewModel.setExitDialogShown(true);
        exitDialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.quiz_exit_title)
                .setMessage(R.string.quiz_exit_message)
                .setPositiveButton(R.string.action_exit, (dialog, which) -> {
                    leaving = true;
                    finish();
                })
                .setNegativeButton(R.string.action_continue, null)
                .setOnDismissListener(dialog -> {
                    exitDialog = null;
                    // la rotire dialogul se închide doar ca să fie redeschis de noul Activity
                    if (!leaving && !isChangingConfigurations()) {
                        viewModel.setExitDialogShown(false);
                    }
                })
                .show();
    }

    private void render(@NonNull QuizState state) {
        binding.progressLoading.setVisibility(View.GONE);
        binding.groupContent.setVisibility(View.VISIBLE);

        Question question = state.getQuestion();
        binding.textProgress.setText(getString(R.string.quiz_progress, state.getIndex() + 1,
                state.getTotal()));
        binding.textScore.setText(getString(R.string.quiz_score, state.getScore()));
        binding.textQuestion.setText(question.getText());

        List<String> options = question.getOptions();
        for (int i = 0; i < answerButtons.length; i++) {
            renderAnswer(answerButtons[i], options.get(i), i, state);
        }

        // indicația stă în locul mesajului, cât întrebarea este activă și săritura e disponibilă
        binding.textSkipHint.setVisibility(!state.isRevealed() && state.isSkipAvailable()
                && shakeDetector.isAvailable() ? View.VISIBLE : View.INVISIBLE);
        if (!state.isRevealed()) {
            binding.textFeedback.setText(null);
        } else if (state.isSkipped()) {
            binding.textFeedback.setText(getString(R.string.quiz_feedback_skipped,
                    question.getCorrectAnswer()));
        } else if (state.isTimedOut()) {
            binding.textFeedback.setText(getString(R.string.quiz_feedback_timeout,
                    question.getCorrectAnswer()));
        } else if (state.isAnsweredCorrectly()) {
            binding.textFeedback.setText(getResources().getQuantityString(
                    R.plurals.quiz_feedback_correct, state.getLastPoints(), state.getLastPoints()));
        } else {
            binding.textFeedback.setText(getString(R.string.quiz_feedback_wrong,
                    question.getCorrectAnswer()));
        }
    }

    /**
     * O variantă: normală cât timp întrebarea este activă; după răspuns, cea corectă devine
     * verde cu ✓, cea aleasă greșit roșie cu ✗, iar celelalte se estompează. Iconițele și
     * descrierile pentru TalkBack fac diferența și fără culori.
     */
    private void renderAnswer(@NonNull MaterialButton button, @NonNull String text, int option,
                              @NonNull QuizState state) {
        button.setText(text);
        if (!state.isRevealed()) {
            resetAnswer(button);
            button.setClickable(true);
            return;
        }
        // butoanele nu mai primesc click-uri; nu folosim setEnabled(false), care le-ar face gri
        button.setClickable(false);
        if (state.getQuestion().isCorrect(option)) {
            highlightAnswer(button, R.color.answer_correct, R.color.answer_on_correct,
                    R.drawable.ic_check, getString(R.string.quiz_answer_correct, text));
        } else if (option == state.getSelectedIndex()) {
            highlightAnswer(button, R.color.answer_wrong, R.color.answer_on_wrong,
                    R.drawable.ic_close, getString(R.string.quiz_answer_wrong, text));
        } else {
            resetAnswer(button);
            button.setAlpha(DIMMED_ALPHA);
        }
    }

    private void resetAnswer(@NonNull MaterialButton button) {
        button.setBackgroundTintList(defaultBackground);
        button.setTextColor(defaultTextColor);
        button.setIcon(null);
        button.setContentDescription(null);
        button.setAlpha(1f);
    }

    private void highlightAnswer(@NonNull MaterialButton button, @ColorRes int background,
                                 @ColorRes int foreground, @DrawableRes int icon,
                                 @NonNull String description) {
        ColorStateList content = ColorStateList.valueOf(ContextCompat.getColor(this, foreground));
        button.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(this, background)));
        button.setTextColor(content);
        button.setIconResource(icon);
        button.setIconTint(content);
        button.setContentDescription(description);
        button.setAlpha(1f);
    }

    private void renderTimer(@Nullable Long timeLeftMs) {
        long total = viewModel.getTimePerQuestionMs();
        if (timeLeftMs == null || total <= 0) {
            return;
        }
        binding.progressTimer.setProgress((int) (timeLeftMs * TIMER_PROGRESS_MAX / total));
        binding.progressTimer.setIndicatorColor(
                timeLeftMs <= total * LOW_TIME_FRACTION ? timerLowColor : timerColor);
        binding.textTimer.setText(getString(R.string.quiz_time_left,
                (int) Math.ceil(timeLeftMs / 1000.0)));
    }
}
