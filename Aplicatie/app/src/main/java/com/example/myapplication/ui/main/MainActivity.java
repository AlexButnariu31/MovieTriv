package com.example.myapplication.ui.main;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.method.LinkMovementMethod;
import android.text.util.Linkify;
import android.view.Menu;
import android.view.MenuItem;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.myapplication.MovieTriviaApp;
import com.example.myapplication.R;
import com.example.myapplication.data.repository.AuthRepository;
import com.example.myapplication.databinding.ActivityMainBinding;
import com.example.myapplication.model.Category;
import com.example.myapplication.ui.auth.LoginActivity;
import com.example.myapplication.ui.leaderboard.LeaderboardActivity;
import com.example.myapplication.ui.quizlist.QuizListActivity;
import com.example.myapplication.ui.profile.ProfileActivity;
import com.example.myapplication.ui.search.SearchActivity;
import com.example.myapplication.ui.settings.SettingsActivity;
import com.example.myapplication.util.Validators;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseUser;

/**
 * Ecranul principal: mesajul de bun venit, cardul „Statistici”, grila de categorii (împărțită
 * în „Genuri” și „Colecții”) și meniurile.
 *
 * <ul>
 *   <li>click pe un card de categorie → {@link QuizListActivity}, lista ei de quiz-uri;</li>
 *   <li>„Vezi statisticile” → {@link LeaderboardActivity}, ecranul Statistici;</li>
 *   <li>cercul cu inițiala jucătorului, din bara de sus → {@link ProfileActivity};</li>
 *   <li>lupa din bara de sus → {@link SearchActivity}, căutarea quiz-urilor;</li>
 *   <li>meniul ⋮ (res/menu/main_menu.xml): Profil, Setări, Despre, Deconectare.</li>
 * </ul>
 */
public class MainActivity extends AppCompatActivity implements CategoryAdapter.Listener {

    private ActivityMainBinding binding;
    private MainViewModel viewModel;
    private AuthRepository authRepository;

    /** Deschide ecranul principal și închide ecranele de autentificare din spate. */
    public static void open(@NonNull Activity from) {
        from.startActivity(new Intent(from, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        from.finish();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        authRepository = MovieTriviaApp.from(this).getAuthRepository();
        // ecranul principal cere un utilizator autentificat (de exemplu, după deconectare)
        FirebaseUser user = authRepository.getCurrentUser();
        if (user == null) {
            LoginActivity.open(this);
            return;
        }
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        applyWindowInsets();
        setSupportActionBar(binding.toolbar);
        binding.buttonProfile.setOnClickListener(v -> ProfileActivity.start(this));

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        CategoryAdapter adapter = new CategoryAdapter(this);
        int columns = getResources().getInteger(R.integer.category_columns);
        GridLayoutManager layoutManager = new GridLayoutManager(this, columns);
        // cardul „Statistici” și titlurile de grup („Genuri”, „Colecții”) ocupă un rând întreg
        layoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return adapter.isFullWidth(position) ? columns : 1;
            }
        });
        binding.recyclerCategories.setLayoutManager(layoutManager);
        binding.recyclerCategories.setAdapter(adapter);
        viewModel.getItems().observe(this, adapter::submitList);
    }

    /** Salutul și inițiala se refac la revenire, ca să apară numele nou după schimbarea lui din profil. */
    @Override
    protected void onResume() {
        super.onResume();
        FirebaseUser user = authRepository.getCurrentUser();
        if (binding != null && user != null) {
            String name = Validators.defaultDisplayName(user.getDisplayName(), user.getEmail());
            binding.textWelcome.setText(getString(R.string.welcome, name));
            binding.buttonProfile.setText(Validators.initialOf(name));
        }
    }

    /**
     * Edge-to-edge: bara de sus primește spațiul barei de stare, grila pe cel al barei de
     * navigare (derulează pe sub ea), iar în peisaj totul se retrage din dreptul barelor laterale.
     */
    private void applyWindowInsets() {
        int gridPadding = binding.recyclerCategories.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, 0, bars.right, 0);
            binding.appBar.setPadding(0, bars.top, 0, 0);
            binding.recyclerCategories.setPadding(
                    binding.recyclerCategories.getPaddingLeft(),
                    binding.recyclerCategories.getPaddingTop(),
                    binding.recyclerCategories.getPaddingRight(),
                    gridPadding + bars.bottom);
            return insets;
        });
    }

    // ---- grila de categorii ----

    @Override
    public void onCategoryClick(@NonNull Category category) {
        QuizListActivity.start(this, category.getId());
    }

    @Override
    public void onStatsClick() {
        LeaderboardActivity.start(this, null);
    }

    // ---- Options Menu ----

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_search) {
            SearchActivity.start(this, null);
            return true;
        } else if (id == R.id.action_profile) {
            ProfileActivity.start(this);
            return true;
        } else if (id == R.id.action_settings) {
            SettingsActivity.start(this);
            return true;
        } else if (id == R.id.action_about) {
            showAboutDialog();
            return true;
        } else if (id == R.id.action_logout) {
            confirmLogout();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void confirmLogout() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.logout_confirm_title)
                .setMessage(R.string.logout_confirm_message)
                .setPositiveButton(R.string.action_logout, (dialog, which) -> {
                    authRepository.signOut();
                    LoginActivity.open(this);
                })
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    /** Despre aplicație, cu sursa și licența întrebărilor din Open Trivia Database. */
    private void showAboutDialog() {
        SpannableString message = new SpannableString(getText(R.string.about_message));
        Linkify.addLinks(message, Linkify.WEB_URLS);
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.about_title)
                .setMessage(message)
                .setPositiveButton(android.R.string.ok, null)
                .show();
        // linkurile din text devin apăsabile
        TextView text = dialog.findViewById(android.R.id.message);
        if (text != null) {
            text.setMovementMethod(LinkMovementMethod.getInstance());
        }
    }
}
