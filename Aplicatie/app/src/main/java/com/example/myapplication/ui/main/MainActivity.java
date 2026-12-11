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
import com.example.myapplication.ui.settings.SettingsActivity;
import com.example.myapplication.util.Validators;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseUser;

/**
 * Ecranul principal (etapa 5): mesajul de bun venit, grila de categorii (împărțită în „Genuri”
 * și „Colecții”) și meniurile.
 *
 * <ul>
 *   <li>click pe card → {@link QuizListActivity}, lista de quiz-uri a categoriei;</li>
 *   <li>Options Menu (res/menu/main_menu.xml): Clasament, Profil, Setări, Despre, Deconectare;
 *   primele trei deschid {@link LeaderboardActivity}, {@link ProfileActivity} și
 *   {@link SettingsActivity}.</li>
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

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        CategoryAdapter adapter = new CategoryAdapter(this);
        int columns = getResources().getInteger(R.integer.category_columns);
        GridLayoutManager layoutManager = new GridLayoutManager(this, columns);
        // titlurile de grup („Genuri”, „Colecții”) ocupă un rând întreg
        layoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                return adapter.isHeader(position) ? columns : 1;
            }
        });
        binding.recyclerCategories.setLayoutManager(layoutManager);
        binding.recyclerCategories.setAdapter(adapter);
        viewModel.getCategories().observe(this, adapter::submitList);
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
