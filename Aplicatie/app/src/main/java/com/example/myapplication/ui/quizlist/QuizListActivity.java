package com.example.myapplication.ui.quizlist;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ActivityQuizListBinding;
import com.example.myapplication.model.Category;
import com.example.myapplication.ui.leaderboard.LeaderboardActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

/**
 * Lista de quiz-uri a unei categorii, deschisă din grila ecranului principal. Pentru General
 * apar toate quiz-urile, fiecare cu categoriile lui.
 *
 * <ul>
 *   <li>click pe un quiz → {@link StartQuizBottomSheet};</li>
 *   <li>long click → meniu contextual: Detalii, Joacă, Clasamentul quiz-ului, Resetează
 *   istoricul local.</li>
 * </ul>
 *
 * <p>După o partidă, „Alte quiz-uri” și Back din ecranul de rezultat revin aici, cu recordul
 * actualizat (lista urmărește istoricul din Room).</p>
 */
public class QuizListActivity extends AppCompatActivity implements QuizAdapter.Listener {

    private static final String TAG = "QuizListActivity";
    private static final String EXTRA_CATEGORY_ID = "com.example.myapplication.extra.CATEGORY_ID";

    private ActivityQuizListBinding binding;
    private QuizListViewModel viewModel;

    /** Deschide lista de quiz-uri a categoriei date. */
    public static void start(@NonNull Context context, @NonNull String categoryId) {
        context.startActivity(new Intent(context, QuizListActivity.class)
                .putExtra(EXTRA_CATEGORY_ID, categoryId));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Category category = Category.findById(getIntent().getStringExtra(EXTRA_CATEGORY_ID));
        if (category == null) {
            Log.w(TAG, "Categorie necunoscută: " + getIntent().getStringExtra(EXTRA_CATEGORY_ID));
            finish();
            return;
        }

        EdgeToEdge.enable(this);
        binding = ActivityQuizListBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        applyWindowInsets();
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(getString(R.string.details_title, category.getIcon(),
                    getString(category.getTitleRes())));
        }
        binding.textDescription.setText(category.getDescriptionRes());

        QuizAdapter adapter = new QuizAdapter(this);
        binding.recyclerQuizzes.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerQuizzes.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(QuizListViewModel.class);
        viewModel.init(category);
        viewModel.getQuizzes().observe(this, items -> {
            adapter.submitList(items);
            binding.progress.setVisibility(View.GONE);
            binding.textEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getHistoryReset().observe(this, event -> {
            QuizListViewModel.HistoryReset reset = event.getContentIfNotHandled();
            if (reset != null) {
                Snackbar.make(binding.main, reset.deletedGames == 0
                        ? getString(R.string.history_empty, reset.quizTitle)
                        : getResources().getQuantityString(R.plurals.history_deleted,
                        reset.deletedGames, reset.deletedGames, reset.quizTitle),
                        Snackbar.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public void onQuizClick(@NonNull QuizItem item) {
        StartQuizBottomSheet.showFor(getSupportFragmentManager(), item.getId());
    }

    @Override
    public void onQuizMenuItem(@NonNull QuizItem item, @IdRes int menuItemId) {
        if (menuItemId == R.id.action_details) {
            showDetailsDialog(item);
        } else if (menuItemId == R.id.action_play) {
            onQuizClick(item);
        } else if (menuItemId == R.id.action_quiz_leaderboard) {
            LeaderboardActivity.start(this, item.getId());
        } else if (menuItemId == R.id.action_reset_history) {
            confirmResetHistory(item);
        }
    }

    private void showDetailsDialog(@NonNull QuizItem item) {
        Double best = item.getBestAverage();
        String bestText = best == null
                ? getString(R.string.details_best_none)
                : getString(R.string.details_best_value, best);
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.details_title, item.getIcon(),
                        item.getQuiz().getTitle()))
                .setMessage(getString(R.string.details_message, item.getQuiz().getDescription(),
                        QuizAdapter.categoriesLine(this, item.getCategories()),
                        QuizAdapter.infoLine(this, item.getQuiz()), bestText))
                .setPositiveButton(R.string.action_play, (dialog, which) -> onQuizClick(item))
                .setNegativeButton(R.string.action_close, null)
                .show();
    }

    private void confirmResetHistory(@NonNull QuizItem item) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reset_confirm_title)
                .setMessage(getString(R.string.reset_confirm_message, item.getQuiz().getTitle()))
                .setPositiveButton(R.string.action_reset, (dialog, which) -> viewModel.resetHistory(item))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /**
     * Edge-to-edge: bara de sus primește spațiul barei de stare, lista pe cel al barei de
     * navigare (derulează pe sub ea), iar în peisaj totul se retrage din dreptul barelor laterale.
     */
    private void applyWindowInsets() {
        int listPadding = binding.recyclerQuizzes.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, 0, bars.right, 0);
            binding.appBar.setPadding(0, bars.top, 0, 0);
            binding.recyclerQuizzes.setPadding(binding.recyclerQuizzes.getPaddingLeft(),
                    binding.recyclerQuizzes.getPaddingTop(),
                    binding.recyclerQuizzes.getPaddingRight(), listPadding + bars.bottom);
            return insets;
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
