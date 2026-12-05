package com.example.myapplication.ui.result;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ActivityResultBinding;
import com.example.myapplication.model.Category;
import com.example.myapplication.ui.leaderboard.LeaderboardActivity;
import com.example.myapplication.ui.quiz.QuizActivity;
import com.example.myapplication.ui.quiz.QuizResult;
import com.example.myapplication.util.ScoreCalculator;
import com.example.myapplication.util.WindowInsetsHelper;
import com.google.android.material.snackbar.Snackbar;

import java.text.NumberFormat;

/**
 * Rezultatul unei partide (taskurile 30 și 33): scorul, răspunsurile corecte, punctajul mediu pe
 * întrebare, mesajul „Record nou!” și butoanele „Joacă din nou”, „Vezi clasamentul” și „Meniu
 * principal”. Partida se salvează prin {@link ResultViewModel}.
 *
 * <p>QuizActivity se închide când deschide acest ecran, deci Back (ca și „Meniu principal”)
 * duce direct la ecranul principal.</p>
 */
public class ResultActivity extends AppCompatActivity {

    private static final String TAG = "ResultActivity";
    private static final String EXTRA_CATEGORY_ID = "com.example.myapplication.extra.CATEGORY_ID";
    private static final String EXTRA_QUESTION_COUNT = "com.example.myapplication.extra.QUESTION_COUNT";
    private static final String EXTRA_CORRECT_COUNT = "com.example.myapplication.extra.CORRECT_COUNT";
    private static final String EXTRA_SCORE = "com.example.myapplication.extra.SCORE";

    public static void start(@NonNull Context context, @NonNull QuizResult result) {
        context.startActivity(new Intent(context, ResultActivity.class)
                .putExtra(EXTRA_CATEGORY_ID, result.getCategoryId())
                .putExtra(EXTRA_QUESTION_COUNT, result.getQuestionCount())
                .putExtra(EXTRA_CORRECT_COUNT, result.getCorrectCount())
                .putExtra(EXTRA_SCORE, result.getScore()));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent intent = getIntent();
        Category category = Category.findById(intent.getStringExtra(EXTRA_CATEGORY_ID));
        int questionCount = intent.getIntExtra(EXTRA_QUESTION_COUNT, 0);
        int correctCount = intent.getIntExtra(EXTRA_CORRECT_COUNT, 0);
        int score = intent.getIntExtra(EXTRA_SCORE, 0);
        if (category == null || questionCount <= 0) {
            Log.w(TAG, "Extras invalide: categorie=" + category + ", întrebări=" + questionCount);
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        ActivityResultBinding binding = ActivityResultBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        WindowInsetsHelper.applySystemBarsAndIme(binding.main);

        binding.textHeadline.setText(headlineFor(correctCount, questionCount));
        binding.textCategory.setText(getString(R.string.result_category,
                getString(R.string.details_title, category.getIcon(), getString(category.getTitleRes()))));
        NumberFormat numbers = NumberFormat.getIntegerInstance(
                getResources().getConfiguration().getLocales().get(0));
        int maxScore = ScoreCalculator.maxScore(questionCount);
        binding.textScore.setText(numbers.format(score));
        binding.textMaxScore.setText(getResources().getQuantityString(R.plurals.result_max_score,
                maxScore, numbers.format(maxScore)));
        binding.textCorrect.setText(getString(R.string.result_correct, correctCount, questionCount));
        binding.textAverage.setText(getString(R.string.result_average,
                ScoreCalculator.average(score, questionCount)));

        ResultViewModel viewModel = new ViewModelProvider(this).get(ResultViewModel.class);
        viewModel.saveOnce(new QuizResult(category.getId(), questionCount, correctCount, score));
        viewModel.getNewRecord().observe(this, newRecord ->
                binding.cardNewRecord.setVisibility(Boolean.TRUE.equals(newRecord) ? View.VISIBLE : View.GONE));
        viewModel.getMessage().observe(this, event -> {
            Integer text = event.getContentIfNotHandled();
            if (text != null) {
                Snackbar.make(binding.main, text, Snackbar.LENGTH_LONG).show();
            }
        });

        binding.buttonPlayAgain.setOnClickListener(v -> {
            QuizActivity.start(this, category.getId(), questionCount);
            finish();
        });
        binding.buttonLeaderboard.setOnClickListener(v ->
                LeaderboardActivity.start(this, category.getId()));
        binding.buttonMainMenu.setOnClickListener(v -> finish());
    }

    /** Titlul ecranului, după procentul de răspunsuri corecte. */
    @StringRes
    static int headlineFor(int correctCount, int questionCount) {
        double ratio = (double) correctCount / questionCount;
        if (ratio >= 0.9) {
            return R.string.result_headline_excellent;
        } else if (ratio >= 0.7) {
            return R.string.result_headline_great;
        } else if (ratio >= 0.5) {
            return R.string.result_headline_good;
        }
        return R.string.result_headline_low;
    }
}
