package com.example.myapplication.ui.quizlist;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.EdgeToEdge;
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
import com.example.myapplication.ui.common.CategoryStyle;
import com.example.myapplication.ui.search.SearchActivity;

/**
 * Lista de quiz-uri a unei categorii, deschisă din grila ecranului principal. Pentru General
 * apar toate quiz-urile, fiecare cu categoriile lui.
 *
 * <ul>
 *   <li>antetul: iconița, descrierea categoriei și „8 quiz-uri · 3 jucate”;</li>
 *   <li>lupa din bara de sus → {@link SearchActivity}, cu această categorie deja aleasă;</li>
 *   <li>click pe un quiz → {@link StartQuizBottomSheet}; long click → meniul contextual
 *   ({@link QuizActions}).</li>
 * </ul>
 *
 * <p>După o partidă, „Alte quiz-uri” și Back din ecranul de rezultat revin aici, cu recordul
 * actualizat (lista urmărește istoricul din Room).</p>
 */
public class QuizListActivity extends AppCompatActivity {

    private static final String TAG = "QuizListActivity";
    private static final String EXTRA_CATEGORY_ID = "com.example.myapplication.extra.CATEGORY_ID";

    private ActivityQuizListBinding binding;
    private Category category;

    /** Deschide lista de quiz-uri a categoriei date. */
    public static void start(@NonNull Context context, @NonNull String categoryId) {
        context.startActivity(new Intent(context, QuizListActivity.class)
                .putExtra(EXTRA_CATEGORY_ID, categoryId));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        category = Category.findById(getIntent().getStringExtra(EXTRA_CATEGORY_ID));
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
            getSupportActionBar().setTitle(category.getTitleRes());
        }
        CategoryStyle.bindEmoji(binding.textEmoji, category);
        binding.textDescription.setText(category.getDescriptionRes());

        QuizListViewModel viewModel = new ViewModelProvider(this).get(QuizListViewModel.class);
        viewModel.init(category);
        QuizAdapter adapter = new QuizAdapter(new QuizActions(this, viewModel, binding.main));
        binding.recyclerQuizzes.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerQuizzes.setAdapter(adapter);

        viewModel.getQuizzes().observe(this, items -> {
            adapter.submitList(items);
            binding.progress.setVisibility(View.GONE);
            binding.textEmpty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
            int played = QuizListViewModel.countPlayed(items);
            binding.textProgress.setText(getString(R.string.category_quiz_progress,
                    getResources().getQuantityString(R.plurals.quiz_count, items.size(),
                            items.size()),
                    getResources().getQuantityString(R.plurals.quiz_played_count, played,
                            played)));
        });
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_quiz_list, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_search) {
            SearchActivity.start(this, category.isAll() ? null : category.getId());
            return true;
        }
        return super.onOptionsItemSelected(item);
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
