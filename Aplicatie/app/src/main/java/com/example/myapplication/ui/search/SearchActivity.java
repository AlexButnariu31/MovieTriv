package com.example.myapplication.ui.search;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SearchView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ActivitySearchBinding;
import com.example.myapplication.model.Category;
import com.example.myapplication.ui.quizlist.QuizActions;
import com.example.myapplication.ui.quizlist.QuizAdapter;
import com.google.android.material.chip.Chip;

import java.util.List;
import java.util.Objects;

/**
 * Căutarea quiz-urilor, deschisă din lupa ecranului principal sau a listei unei categorii. Un
 * quiz se găsește după titlu sau după numele categoriilor lui, cu sau fără diacritice
 * („actiune” găsește quiz-urile de la Acțiune).
 *
 * <ul>
 *   <li>câmpul de căutare este deschis de la început, cu tastatura afișată;</li>
 *   <li>chip-urile „Toate” și cele 11 categorii restrâng rezultatele;</li>
 *   <li>rezultatele se comportă ca lista de quiz-uri: click → BottomSheet-ul de start, long click
 *   → meniul contextual ({@link QuizActions});</li>
 *   <li>textul și categoria rămân după rotirea ecranului ({@link SearchViewModel}).</li>
 * </ul>
 */
public class SearchActivity extends AppCompatActivity {

    private static final String EXTRA_CATEGORY_ID = "com.example.myapplication.extra.CATEGORY_ID";

    private ActivitySearchBinding binding;
    private SearchViewModel viewModel;
    /** Căutarea ale cărei rezultate sunt pe ecran ({@code null} înainte de primele rezultate). */
    @Nullable
    private SearchViewModel.Query shownQuery;

    /**
     * Deschide căutarea; pentru {@code categoryId != null}, chip-ul acelei categorii este deja
     * ales.
     */
    public static void start(@NonNull Context context, @Nullable String categoryId) {
        context.startActivity(new Intent(context, SearchActivity.class)
                .putExtra(EXTRA_CATEGORY_ID, categoryId));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivitySearchBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        applyWindowInsets();
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
        }

        viewModel = new ViewModelProvider(this).get(SearchViewModel.class);
        viewModel.init(Category.findById(getIntent().getStringExtra(EXTRA_CATEGORY_ID)));

        QuizAdapter adapter = new QuizAdapter(new QuizActions(this, viewModel, binding.main));
        binding.recyclerResults.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerResults.setAdapter(adapter);
        // tastatura se ascunde când utilizatorul începe să deruleze rezultatele
        binding.recyclerResults.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(@NonNull RecyclerView recyclerView, int newState) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) {
                    binding.searchView.clearFocus();
                }
            }
        });

        setUpSearchView(savedInstanceState == null);
        addChips();

        viewModel.getQuizzes().observe(this, items -> {
            // o căutare nouă arată rezultatele de la început; aceeași căutare (de exemplu, după o
            // partidă, când se schimbă recordul, sau după rotire) păstrează locul din listă
            SearchViewModel.Query query = viewModel.getQuery().getValue();
            boolean newSearch = shownQuery != null && !shownQuery.equals(query);
            shownQuery = query;
            adapter.submitList(items, () -> {
                if (newSearch) {
                    binding.recyclerResults.scrollToPosition(0);
                }
            });
            showEmptyMessage(items);
        });
    }

    private void setUpSearchView(boolean firstStart) {
        SearchView searchView = binding.searchView;
        SearchViewModel.Query query = viewModel.getQuery().getValue();
        if (query != null) {
            searchView.setQuery(query.text, false);
        }
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String text) {
                // căutarea se face deja la fiecare literă; „Caută” doar ascunde tastatura
                searchView.clearFocus();
                return true;
            }

            @Override
            public boolean onQueryTextChange(String text) {
                viewModel.setText(text);
                return true;
            }
        });
        if (firstStart) {
            searchView.requestFocus();
        }
    }

    /** „Toate” și câte un chip pentru fiecare categorie, cu emoji-ul ei. */
    private void addChips() {
        SearchViewModel.Query query = viewModel.getQuery().getValue();
        Category selected = query == null ? null : query.category;
        addChip(getString(R.string.search_all), null, selected == null);
        for (Category category : Category.ALL) {
            addChip(getString(category.getTitleRes()), category, category.equals(selected));
        }
        binding.chipGroupCategories.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = group.findViewById(checkedIds.get(0));
                viewModel.setCategory((Category) chip.getTag());
            }
        });
    }

    private void addChip(@NonNull String text, @Nullable Category category, boolean checked) {
        Chip chip = (Chip) getLayoutInflater().inflate(R.layout.chip_filter,
                binding.chipGroupCategories, false);
        chip.setId(View.generateViewId());
        chip.setText(category == null ? text
                : getString(R.string.emoji_and_title, category.getEmoji(), text));
        chip.setContentDescription(text); // TalkBack citește doar numele, fără emoji
        chip.setTag(category);
        binding.chipGroupCategories.addView(chip);
        if (checked) {
            binding.chipGroupCategories.check(chip.getId());
            // chip-ul ales de la început (de exemplu, din lista Dramă) trebuie să se vadă
            // (fără marginea din stânga a grupului, ca primul chip să nu se lipească de margine)
            chip.post(() -> binding.scrollChips.smoothScrollTo(Math.max(0,
                    chip.getLeft() - binding.chipGroupCategories.getPaddingLeft()), 0));
        }
    }

    /**
     * Fără rezultate: „Niciun quiz găsit pentru «xyz».”; fără text, într-o categorie goală,
     * mesajul listei de quiz-uri.
     */
    private void showEmptyMessage(@NonNull List<?> items) {
        boolean empty = items.isEmpty();
        binding.textEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (!empty) {
            return;
        }
        SearchViewModel.Query query = Objects.requireNonNull(viewModel.getQuery().getValue());
        binding.textEmpty.setText(query.hasText()
                ? getString(R.string.search_no_results, query.text.trim())
                : getString(R.string.quiz_list_empty));
    }

    /**
     * Edge-to-edge: bara de sus primește spațiul barei de stare, iar lista pe cel al barei de
     * navigare sau, cât timp este deschisă, pe cel al tastaturii, ca ultimul rezultat să nu
     * rămână ascuns sub ea.
     */
    private void applyWindowInsets() {
        int listPadding = binding.recyclerResults.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, 0, bars.right, 0);
            binding.appBar.setPadding(0, bars.top, 0, 0);
            binding.recyclerResults.setPadding(binding.recyclerResults.getPaddingLeft(),
                    binding.recyclerResults.getPaddingTop(),
                    binding.recyclerResults.getPaddingRight(),
                    listPadding + Math.max(bars.bottom, ime.bottom));
            binding.textEmpty.setTranslationY(-Math.max(0, ime.bottom - bars.bottom) / 2f);
            return insets;
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
