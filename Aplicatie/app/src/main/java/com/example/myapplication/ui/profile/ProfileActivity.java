package com.example.myapplication.ui.profile;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ActivityProfileBinding;
import com.example.myapplication.databinding.DialogEditNameBinding;
import com.example.myapplication.model.UserProfile;
import com.example.myapplication.util.Validators;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Profilul utilizatorului (taskurile 40–41): numele afișat, emailul (vizibil doar lui), scorul
 * total, numărul de partide și ultimele 10 partide jucate pe acest telefon. Numele se poate
 * schimba dintr-un dialog cu validare la tastare.
 */
public class ProfileActivity extends AppCompatActivity {

    private ActivityProfileBinding binding;
    private ProfileViewModel viewModel;

    public static void start(@NonNull Context context) {
        context.startActivity(new Intent(context, ProfileActivity.class));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        applyWindowInsets();
        setSupportActionBar(binding.toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        viewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        binding.textEmail.setText(viewModel.getEmail());
        binding.textDisplayName.setText(viewModel.getDisplayName());
        binding.buttonEditName.setOnClickListener(v -> showEditNameDialog());

        viewModel.getProfile().observe(this, this::showProfile);
        viewModel.getProfileError().observe(this, error ->
                binding.textStatsError.setVisibility(Boolean.TRUE.equals(error) ? View.VISIBLE : View.GONE));
        viewModel.getRenaming().observe(this, renaming -> {
            boolean busy = Boolean.TRUE.equals(renaming);
            binding.progressRename.setVisibility(busy ? View.VISIBLE : View.GONE);
            binding.buttonEditName.setEnabled(!busy);
        });
        viewModel.getMessage().observe(this, event -> {
            Integer text = event.getContentIfNotHandled();
            if (text != null) {
                Snackbar.make(binding.main, text, Snackbar.LENGTH_LONG).show();
            }
        });

        HistoryAdapter adapter = new HistoryAdapter();
        binding.recyclerHistory.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerHistory.setAdapter(adapter);
        viewModel.getRecentGames().observe(this, games -> {
            adapter.submitList(games);
            binding.textHistoryEmpty.setVisibility(games.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private void showProfile(UserProfile profile) {
        binding.textDisplayName.setText(viewModel.getDisplayName());
        if (profile == null) {
            binding.textTotalScore.setText(R.string.profile_value_unknown);
            binding.textGamesPlayed.setText(R.string.profile_value_unknown);
            return;
        }
        Locale locale = getResources().getConfiguration().getLocales().get(0);
        NumberFormat numbers = NumberFormat.getIntegerInstance(locale);
        binding.textTotalScore.setText(numbers.format(profile.getTotalScore()));
        binding.textGamesPlayed.setText(numbers.format(profile.getGamesPlayed()));
    }

    /**
     * Dialogul de schimbare a numelui. Butonul „Salvează” nu închide dialogul cât timp numele
     * este invalid; eroarea apare sub câmp, la tastare și la apăsare.
     */
    private void showEditNameDialog() {
        DialogEditNameBinding dialogBinding = DialogEditNameBinding.inflate(getLayoutInflater());
        dialogBinding.editName.setText(viewModel.getDisplayName());
        dialogBinding.editName.setSelection(dialogBinding.editName.length());
        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.edit_name_title)
                .setMessage(R.string.edit_name_message)
                .setView(dialogBinding.getRoot())
                .setPositiveButton(R.string.action_save, null)
                .setNegativeButton(R.string.action_cancel, null)
                .create();

        Runnable save = () -> {
            int error = viewModel.rename(String.valueOf(dialogBinding.editName.getText()));
            if (error == Validators.VALID) {
                dialog.dismiss();
            } else {
                dialogBinding.layoutName.setError(getString(error));
            }
        };
        dialogBinding.editName.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                int error = Validators.validateDisplayName(s.toString());
                dialogBinding.layoutName.setError(error == Validators.VALID ? null : getString(error));
            }
        });
        dialogBinding.editName.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                save.run();
                return true;
            }
            return false;
        });
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> save.run()));
        dialog.show();
        dialogBinding.editName.requestFocus();
    }

    /** Edge-to-edge: bara de sus sub bara de stare, conținutul deasupra barei de navigare. */
    private void applyWindowInsets() {
        int contentPadding = binding.layoutContent.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars()
                    | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, 0, bars.right, 0);
            binding.appBar.setPadding(0, bars.top, 0, 0);
            binding.layoutContent.setPadding(binding.layoutContent.getPaddingLeft(),
                    binding.layoutContent.getPaddingTop(), binding.layoutContent.getPaddingRight(),
                    contentPadding + bars.bottom);
            return insets;
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
