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
import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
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
import com.example.myapplication.data.repository.QuestionRepository;
import com.example.myapplication.databinding.ActivityMainBinding;
import com.example.myapplication.model.Category;
import com.example.myapplication.ui.auth.LoginActivity;
import com.example.myapplication.ui.leaderboard.LeaderboardActivity;
import com.example.myapplication.ui.profile.ProfileActivity;
import com.example.myapplication.util.Validators;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.auth.FirebaseUser;

/**
 * Ecranul principal (etapa 5): mesajul de bun venit, filtrul de categorii (ChipGroup), grila de
 * categorii și meniurile.
 *
 * <ul>
 *   <li>click pe card → {@link StartQuizBottomSheet};</li>
 *   <li>long click pe card → meniu contextual: Detalii, Joacă, Resetează istoricul local;</li>
 *   <li>Options Menu (res/menu/main_menu.xml): Clasament, Profil, Setări, Despre, Deconectare.</li>
 * </ul>
 */
public class MainActivity extends AppCompatActivity implements CategoryAdapter.Listener {

    private ActivityMainBinding binding;
    private MainViewModel viewModel;
    private AuthRepository authRepository;
    /** Filtrul listei afișate acum în grilă. */
    private CategoryFilter shownFilter;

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

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);
        // după rotire grila își păstrează poziția; o readucem sus doar când se schimbă filtrul
        shownFilter = viewModel.getFilter();

        CategoryAdapter adapter = new CategoryAdapter(this);
        binding.recyclerCategories.setLayoutManager(new GridLayoutManager(this,
                getResources().getInteger(R.integer.category_columns)));
        binding.recyclerCategories.setAdapter(adapter);
        viewModel.getCategories().observe(this, items -> {
            CategoryFilter filter = viewModel.getFilter();
            if (filter == shownFilter) {
                adapter.submitList(items);
            } else {
                // altă selecție: lista pornește de sus (altfel ar păstra cardul din vârf)
                shownFilter = filter;
                adapter.submitList(items, () -> binding.recyclerCategories.scrollToPosition(0));
            }
        });

        binding.chipGroupFilter.check(chipFor(viewModel.getFilter()));
        binding.chipGroupFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                viewModel.setFilter(filterFor(checkedIds.get(0)));
            }
        });

        viewModel.getHistoryReset().observe(this, event -> {
            MainViewModel.HistoryReset reset = event.getContentIfNotHandled();
            if (reset != null) {
                String title = getString(reset.category.getTitleRes());
                showSnackbar(reset.deletedGames == 0
                        ? getString(R.string.history_empty, title)
                        : getResources().getQuantityString(R.plurals.history_deleted,
                        reset.deletedGames, reset.deletedGames, title));
            }
        });
    }

    /** Salutul se reface la revenire, ca să apară numele nou după schimbarea lui din profil. */
    @Override
    protected void onResume() {
        super.onResume();
        FirebaseUser user = authRepository.getCurrentUser();
        if (binding != null && user != null) {
            binding.textWelcome.setText(getString(R.string.welcome,
                    Validators.defaultDisplayName(user.getDisplayName(), user.getEmail())));
        }
    }

    /**
     * Edge-to-edge: bara de sus primește spațiul barei de stare, grila pe cel al barei de
     * navigare (derulează pe sub ea), iar în peisaj totul se retrage din dreptul barelor laterale.
     * Insets nu sunt consumate, ca Snackbar-ul să se poată poziționa singur deasupra navigării.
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
    public void onCategoryClick(@NonNull CategoryItem item) {
        if (!item.isCountKnown()) {
            showSnackbar(getString(R.string.loading));
            return;
        }
        if (item.getQuestionCount() < QuestionRepository.MIN_QUESTIONS) {
            showSnackbar(getString(R.string.not_enough_questions, QuestionRepository.MIN_QUESTIONS));
            return;
        }
        StartQuizBottomSheet.show(getSupportFragmentManager(), item.getCategory(),
                item.getQuestionCount());
    }

    @Override
    public void onCategoryMenuItem(@NonNull CategoryItem item, @IdRes int menuItemId) {
        if (menuItemId == R.id.action_details) {
            showDetailsDialog(item);
        } else if (menuItemId == R.id.action_play) {
            onCategoryClick(item);
        } else if (menuItemId == R.id.action_reset_history) {
            confirmResetHistory(item.getCategory());
        }
    }

    private void showDetailsDialog(@NonNull CategoryItem item) {
        Category category = item.getCategory();
        String count = item.isCountKnown()
                ? String.valueOf(item.getQuestionCount())
                : getString(R.string.loading);
        Double best = item.getBestAverage();
        String bestText = best == null
                ? getString(R.string.details_best_none)
                : getString(R.string.details_best_value, best);
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.details_title, category.getIcon(),
                        getString(category.getTitleRes())))
                .setMessage(getString(R.string.details_message,
                        getString(category.getDescriptionRes()), count, bestText))
                .setPositiveButton(R.string.action_play, (dialog, which) -> onCategoryClick(item))
                .setNegativeButton(R.string.action_close, null)
                .show();
    }

    private void confirmResetHistory(@NonNull Category category) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.reset_confirm_title)
                .setMessage(getString(R.string.reset_confirm_message, getString(category.getTitleRes())))
                .setPositiveButton(R.string.action_reset, (dialog, which) -> viewModel.resetHistory(category))
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    // ---- filtrul ----

    @IdRes
    private static int chipFor(@NonNull CategoryFilter filter) {
        switch (filter) {
            case GENRE:
                return R.id.chip_genre;
            case DECADE:
                return R.id.chip_decade;
            case ACTORS:
                return R.id.chip_actors;
            case ALL:
            default:
                return R.id.chip_all;
        }
    }

    @NonNull
    private static CategoryFilter filterFor(@IdRes int chipId) {
        if (chipId == R.id.chip_genre) {
            return CategoryFilter.GENRE;
        } else if (chipId == R.id.chip_decade) {
            return CategoryFilter.DECADE;
        } else if (chipId == R.id.chip_actors) {
            return CategoryFilter.ACTORS;
        }
        return CategoryFilter.ALL;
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
        if (id == R.id.action_leaderboard) {
            LeaderboardActivity.start(this, null);
            return true;
        } else if (id == R.id.action_profile) {
            ProfileActivity.start(this);
            return true;
        } else if (id == R.id.action_settings) {
            showComingSoon(R.string.action_settings);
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

    /** Clasamentul, profilul și setările au ecrane proprii în etapele 7 și 8. */
    private void showComingSoon(@StringRes int screen) {
        showSnackbar(getString(R.string.coming_soon, getString(screen)));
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

    private void showSnackbar(@NonNull String text) {
        Snackbar.make(binding.main, text, Snackbar.LENGTH_LONG).show();
    }
}
