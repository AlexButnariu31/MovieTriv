package com.example.myapplication.ui.leaderboard;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ActivityLeaderboardBinding;
import com.example.myapplication.model.QuizWithCategories;
import com.example.myapplication.ui.common.PlayerStatsBinder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ecranul Statistici (fostul Clasament), deschis din cardul „Statistici” de pe ecranul
 * principal, din ecranul de rezultat și din meniul contextual al unui quiz.
 *
 * <ul>
 *   <li>sus, „Statisticile mele”: scorul total, partidele, quiz-urile terminate și media pe
 *   întrebare;</li>
 *   <li>tab-ul „Global”: clasamentul după suma recordurilor;</li>
 *   <li>tab-ul „Pe quiz”: o listă derulantă cu toate quiz-urile și clasamentul celui ales (cel
 *   mai bun punctaj mediu pe întrebare). Deschis pentru un quiz, ecranul pornește direct aici;
 *   altfel, până la alegerea unui quiz apar cele mai populare trei.</li>
 * </ul>
 *
 * <p>Clasamentul se reîmprospătează prin swipe-to-refresh; fără internet apare eticheta „Date
 * offline”, iar la eroare, butonul „Reîncearcă”. Rândul utilizatorului curent este
 * evidențiat.</p>
 */
public class LeaderboardActivity extends AppCompatActivity {

    private static final String EXTRA_QUIZ_ID = "com.example.myapplication.extra.QUIZ_ID";
    private static final int TAB_GLOBAL = 0;
    private static final int TAB_QUIZ = 1;

    private ActivityLeaderboardBinding binding;
    private LeaderboardViewModel viewModel;
    /** Starea pentru care s-a afișat deja Snackbar-ul de eroare. */
    @Nullable
    private LeaderboardViewModel.UiState shownErrorState;
    /** ID-urile quiz-urilor din lista derulantă, în aceeași ordine ca titlurile. */
    private List<String> quizIds = Collections.emptyList();

    /**
     * Deschide Statisticile pe clasamentul unui quiz (de exemplu, din ecranul de rezultat) sau,
     * pentru {@code quizId == null}, pe clasamentul global.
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
        viewModel.init(getIntent().getStringExtra(EXTRA_QUIZ_ID));

        viewModel.getPlayerStats().observe(this,
                stats -> PlayerStatsBinder.bind(binding.stats, stats, true));

        LeaderboardAdapter adapter = new LeaderboardAdapter();
        binding.recyclerLeaderboard.setLayoutManager(new LinearLayoutManager(this));
        // cele două liste nu apar niciodată împreună: una dintre ele este mereu goală
        PopularQuizAdapter popularAdapter = new PopularQuizAdapter(this::showPopularQuiz);
        binding.recyclerLeaderboard.setAdapter(new ConcatAdapter(popularAdapter, adapter));

        setUpTabs();
        setUpQuizPicker();

        // lista stă într-un FrameLayout împreună cu mesajele, așa că SwipeRefreshLayout trebuie
        // să întrebe direct lista dacă mai poate derula în sus
        binding.swipeRefresh.setOnChildScrollUpCallback((parent, child) ->
                binding.recyclerLeaderboard.canScrollVertically(-1));
        binding.swipeRefresh.setOnRefreshListener(viewModel::refresh);
        binding.buttonRetry.setOnClickListener(v -> viewModel.refresh());

        viewModel.getState().observe(this, state -> {
            popularAdapter.submitList(state.popular);
            adapter.submitList(state.items);
            render(state);
        });
    }

    private void setUpTabs() {
        TabLayout.Tab selected = binding.tabs.getTabAt(viewModel.isQuizTab() ? TAB_QUIZ : TAB_GLOBAL);
        if (selected != null) {
            selected.select();
        }
        binding.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                // starea nouă (încărcarea sau „Alege un quiz”) reface ecranul prin observator
                viewModel.selectTab(tab.getPosition() == TAB_QUIZ);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    /** Lista derulantă cu titlurile tuturor quiz-urilor, în ordinea din quizzes.json. */
    private void setUpQuizPicker() {
        viewModel.getQuizzes().observe(this, quizzes -> {
            List<String> ids = new ArrayList<>(quizzes.size());
            List<String> titles = new ArrayList<>(quizzes.size());
            String selectedTitle = null;
            for (QuizWithCategories row : quizzes) {
                ids.add(row.quiz.getId());
                titles.add(row.quiz.getTitle());
                if (row.quiz.getId().equals(viewModel.getSelectedQuizId())) {
                    selectedTitle = row.quiz.getTitle();
                }
            }
            quizIds = ids;
            binding.dropdownQuiz.setAdapter(new ArrayAdapter<>(this,
                    R.layout.item_dropdown, titles));
            if (selectedTitle != null) {
                // false: textul se schimbă fără să filtreze lista derulantă
                binding.dropdownQuiz.setText(selectedTitle, false);
            }
        });
        binding.dropdownQuiz.setOnItemClickListener((parent, view, position, id) -> {
            if (position < quizIds.size()) {
                viewModel.selectQuiz(quizIds.get(position));
            }
        });
    }

    /** Click pe un quiz popular: ca și cum ar fi ales din lista derulantă. */
    private void showPopularQuiz(@NonNull PopularQuiz quiz) {
        binding.dropdownQuiz.setText(quiz.getTitle(), false);
        viewModel.selectQuiz(quiz.getQuizId());
    }

    private void render(@NonNull LeaderboardViewModel.UiState state) {
        boolean quizTab = viewModel.isQuizTab();
        boolean waiting = viewModel.isWaitingForQuiz();
        binding.layoutQuizPicker.setVisibility(quizTab ? View.VISIBLE : View.GONE);
        binding.textDescription.setText(waiting ? R.string.stats_popular_description
                : quizTab ? R.string.leaderboard_description_quiz
                : R.string.leaderboard_description_global);
        binding.swipeRefresh.setRefreshing(state.loading);

        boolean empty = state.isEmpty();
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
                Snackbar.make(binding.coordinator, state.errorMessage, Snackbar.LENGTH_LONG)
                        .setAction(R.string.action_retry, v -> viewModel.refresh())
                        .show();
            }
        } else if (!state.loading && empty) {
            // fără internet și fără date salvate local, lista goală nu înseamnă „niciun scor”
            message = state.fromCache ? R.string.leaderboard_offline_empty
                    : waiting ? R.string.stats_pick_quiz_message
                    : R.string.leaderboard_empty;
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
            binding.topBar.setPadding(0, bars.top, 0, 0);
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
