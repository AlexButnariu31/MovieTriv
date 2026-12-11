package com.example.myapplication.ui.quizlist;

import android.view.View;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.myapplication.R;
import com.example.myapplication.ui.leaderboard.LeaderboardActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

/**
 * Ce se întâmplă cu un quiz dintr-o listă, la fel în lista unei categorii și în căutare:
 *
 * <ul>
 *   <li>click → {@link StartQuizBottomSheet};</li>
 *   <li>meniul contextual (long click): Detalii (dialog), Joacă, Clasamentul quiz-ului (ecranul
 *   Statistici, pe tab-ul „Pe quiz”) și Resetează istoricul local (cu confirmare și Snackbar).</li>
 * </ul>
 */
public final class QuizActions implements QuizAdapter.Listener {

    private final AppCompatActivity activity;
    private final QuizCollectionViewModel viewModel;

    /**
     * @param snackbarParent view-ul în care apare Snackbar-ul de după resetare (de obicei,
     *                       rădăcina ecranului)
     */
    public QuizActions(@NonNull AppCompatActivity activity,
                       @NonNull QuizCollectionViewModel viewModel, @NonNull View snackbarParent) {
        this.activity = activity;
        this.viewModel = viewModel;
        viewModel.getHistoryReset().observe(activity, event -> {
            QuizCollectionViewModel.HistoryReset reset = event.getContentIfNotHandled();
            if (reset != null) {
                Snackbar.make(snackbarParent, reset.deletedGames == 0
                        ? activity.getString(R.string.history_empty, reset.quizTitle)
                        : activity.getResources().getQuantityString(R.plurals.history_deleted,
                        reset.deletedGames, reset.deletedGames, reset.quizTitle),
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onQuizClick(@NonNull QuizItem item) {
        StartQuizBottomSheet.showFor(activity.getSupportFragmentManager(), item.getId());
    }

    @Override
    public void onQuizMenuItem(@NonNull QuizItem item, @IdRes int menuItemId) {
        if (menuItemId == R.id.action_details) {
            showDetailsDialog(item);
        } else if (menuItemId == R.id.action_play) {
            onQuizClick(item);
        } else if (menuItemId == R.id.action_quiz_leaderboard) {
            LeaderboardActivity.start(activity, item.getId());
        } else if (menuItemId == R.id.action_reset_history) {
            confirmResetHistory(item);
        }
    }

    private void showDetailsDialog(@NonNull QuizItem item) {
        Double best = item.getBestAverage();
        String bestText = best == null
                ? activity.getString(R.string.details_best_none)
                : activity.getString(R.string.details_best_value, best);
        new MaterialAlertDialogBuilder(activity)
                .setTitle(activity.getString(R.string.emoji_and_title,
                        item.getMainCategory().getEmoji(), item.getQuiz().getTitle()))
                .setMessage(activity.getString(R.string.details_message,
                        item.getQuiz().getDescription(),
                        QuizAdapter.categoriesLine(activity, item.getCategories()),
                        QuizAdapter.infoLine(activity, item.getQuiz()), bestText))
                .setPositiveButton(R.string.action_play, (dialog, which) -> onQuizClick(item))
                .setNegativeButton(R.string.action_close, null)
                .show();
    }

    private void confirmResetHistory(@NonNull QuizItem item) {
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.reset_confirm_title)
                .setMessage(activity.getString(R.string.reset_confirm_message,
                        item.getQuiz().getTitle()))
                .setPositiveButton(R.string.action_reset,
                        (dialog, which) -> viewModel.resetHistory(item))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }
}
