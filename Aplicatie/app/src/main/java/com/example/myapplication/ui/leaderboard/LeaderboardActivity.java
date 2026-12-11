package com.example.myapplication.ui.leaderboard;

import android.content.Context;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ActivityLeaderboardBinding;
import com.example.myapplication.model.QuizWithCategories;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;

/**
 * Clasamentul (taskurile 36–38): clasamentul global (suma recordurilor) și, când ecranul este
 * deschis pentru un quiz, clasamentul acelui quiz (cel mai bun punctaj mediu pe întrebare), între
 * care alege un ChipGroup. Lista se reîmprospătează prin
 * swipe-to-refresh; fără internet apare eticheta „Date offline”, iar la eroare, butonul
 * „Reîncearcă”. Rândul utilizatorului curent este evidențiat.
 */
public class LeaderboardActivity extends AppCompatActivity {

    private static final String EXTRA_QUIZ_ID = "com.example.myapplication.extra.QUIZ_ID";

    private ActivityLeaderboardBinding binding;
    private LeaderboardViewModel viewModel;
    /** Starea pentru care s-a afișat deja Snackbar-ul de eroare. */
    @Nullable
    private LeaderboardViewModel.UiState shownErrorState;

    /**
     * Deschide clasamentul unui quiz (de exemplu, din ecranul de rezultat) sau, pentru
     * {@code quizId == null}, clasamentul global.
     */
    public static void start(@NonNull Context context, @Nullable String quizId) {
        context.startActivity(new Intent(context, LeaderboardActivity.class)
                .putExtra(EXTRA_QUIZ_ID, quizId));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityLeaderboardBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        applyWindowInsets();
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        viewModel = new ViewModelProvider(this).get(LeaderboardViewModel.class);
        String requested = getIntent().getStringExtra(EXTRA_QUIZ_ID);
        viewModel.init(requested);

        LeaderboardAdapter adapter = new LeaderboardAdapter();
        binding.recyclerLeaderboard.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerLeaderboard.setAdapter(adapter);

        addChips(requested);
        binding.chipGroupLeaderboard.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = group.findViewById(checkedIds.get(0));
                viewModel.select((String) chip.getTag());
                revealChip(chip);
            }
        });

        // lista stă într-un FrameLayout împreună cu mesajele, așa că SwipeRefreshLayout trebuie
        // să întrebe direct lista dacă mai poate derula în sus
        binding.swipeRefresh.setOnChildScrollUpCallback((parent, child) ->
                binding.recyclerLeaderboard.canScrollVertically(-1));
        binding.swipeRefresh.setOnRefreshListener(viewModel::refresh);
        binding.buttonRetry.setOnClickListener(v -> viewModel.refresh());

        viewModel.getState().observe(this, state -> {
            adapter.submitList(state.items);
            render(state);
        });
    }

    /**
     * Chip-urile filtrului: „Global” și, dacă ecranul a fost deschis pentru un quiz, chip-ul
     * acelui quiz (cu titlul citit din Room). Fără quiz, filtrul nu are ce alege și este ascuns.
     */
    private void addChips(@Nullable String quizId) {
        Chip global = addChip(getString(R.string.leaderboard_global), null);
        if (quizId == null) {
            binding.scrollChips.setVisibility(View.GONE);
            binding.chipGroupLeaderboard.check(global.getId());
            return;
        }
        Chip quizChip = addChip(getString(R.string.loading), quizId);
        binding.chipGroupLeaderboard.check(
                quizId.equals(viewModel.getQuizId()) ? quizChip.getId() : global.getId());
        viewModel.observeQuiz(quizId).observe(this, quiz -> showQuizChip(quizChip, global, quiz));
    }

    /** Titlul quiz-ului pe chip; un quiz care nu (mai) există lasă doar clasamentul global. */
    private void showQuizChip(@NonNull Chip quizChip, @NonNull Chip global,
                              @Nullable QuizWithCategories quiz) {
        if (quiz == null) {
            binding.chipGroupLeaderboard.check(global.getId());
            binding.scrollChips.setVisibility(View.GONE);
            return;
        }
        quizChip.setText(getString(R.string.details_title, quiz.getIcon(), quiz.quiz.getTitle()));
    }

    /** Un chip atins când era tăiat de marginea ecranului este adus complet în vedere. */
    private void revealChip(@NonNull Chip chip) {
        chip.post(() -> chip.requestRectangleOnScreen(
                new Rect(0, 0, chip.getWidth(), chip.getHeight()), false));
    }

    @NonNull
    private Chip addChip(@NonNull String text, @Nullable String quizId) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_leaderboard_filter,
                binding.chipGroupLeaderboard, false);
        chip.setId(View.generateViewId());
        chip.setText(text);
        chip.setTag(quizId);
        binding.chipGroupLeaderboard.addView(chip);
        return chip;
    }

    private void render(@NonNull LeaderboardViewModel.UiState state) {
        boolean global = viewModel.getQuizId() == null;
        binding.textDescription.setText(global
                ? R.string.leaderboard_description_global
                : R.string.leaderboard_description_quiz);
        binding.swipeRefresh.setRefreshing(state.loading);

        boolean empty = state.items.isEmpty();
        binding.textOffline.setVisibility(state.fromCache && !empty ? View.VISIBLE : View.GONE);

        int message = 0;
        boolean retry = false;
        if (state.errorMessage != 0) {
            if (empty) {
                message = state.errorMessage;
                retry = true;
            } else if (state != shownErrorState) {
                // reîmprospătarea a eșuat, dar lista veche rămâne afișată
                shownErrorState = state;
                Snackbar.make(binding.main, state.errorMessage, Snackbar.LENGTH_LONG)
                        .setAction(R.string.action_retry, v -> viewModel.refresh())
                        .show();
            }
        } else if (!state.loading && empty) {
            // fără internet și fără date salvate local, lista goală nu înseamnă „niciun scor”
            message = state.fromCache ? R.string.leaderboard_offline_empty : R.string.leaderboard_empty;
            retry = state.fromCache;
        }
        binding.layoutMessage.setVisibility(message != 0 ? View.VISIBLE : View.GONE);
        if (message != 0) {
            binding.textMessage.setText(message);
            binding.buttonRetry.setVisibility(retry ? View.VISIBLE : View.GONE);
        }
    }

    /**
     * Edge-to-edge: bara de sus primește spațiul barei de stare, lista pe cel al barei de
     * navigare (derulează pe sub ea), iar în peisaj totul se retrage din dreptul barelor laterale.
     */
    private void applyWindowInsets() {
        int listPadding = binding.recyclerLeaderboard.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, 0, bars.right, 0);
            binding.appBar.setPadding(0, bars.top, 0, 0);
            binding.recyclerLeaderboard.setPadding(0, binding.recyclerLeaderboard.getPaddingTop(),
                    0, listPadding + bars.bottom);
            return insets;
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
