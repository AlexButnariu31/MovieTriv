package com.example.myapplication.ui.auth;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.myapplication.databinding.ActivityLoginBinding;
import com.example.myapplication.ui.main.MainActivity;
import com.example.myapplication.util.Validators;
import com.example.myapplication.util.WindowInsetsHelper;
import com.google.android.material.snackbar.Snackbar;

/**
 * Ecranul de pornire: autentificare cu email și parolă sau cu Google, resetarea parolei și
 * trecerea la crearea unui cont. Dacă există deja o sesiune Firebase, deschide direct ecranul principal
 * (taskul 14).
 */
public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private AuthViewModel viewModel;
    private FormField email;
    private FormField password;

    /** Deschide ecranul de autentificare și închide toate celelalte (de exemplu, la deconectare). */
    public static void open(@NonNull Activity from) {
        from.startActivity(new Intent(from, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        from.finish();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        // Firebase păstrează sesiunea între porniri. Nu sărim peste ecran dacă o autentificare
        // este încă în curs (de exemplu, după rotire), ca profilul să apuce să fie verificat.
        if (viewModel.isAlreadySignedIn() && !Boolean.TRUE.equals(viewModel.getLoading().getValue())) {
            // profilul s-ar putea să nu fi ajuns pe server data trecută (de exemplu, fără rețea)
            viewModel.checkProfileInBackground();
            MainActivity.open(this);
            return;
        }

        EdgeToEdge.enable(this);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        WindowInsetsHelper.applySystemBarsAndIme(binding.main);

        email = new FormField(binding.inputEmail, Validators::validateEmail);
        password = new FormField(binding.inputPassword, Validators::validateLoginPassword);

        binding.editPassword.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submitLogin();
                return true;
            }
            return false;
        });
        binding.buttonLogin.setOnClickListener(view -> submitLogin());
        binding.buttonForgotPassword.setOnClickListener(view -> submitPasswordReset());
        binding.buttonRegister.setOnClickListener(view -> openRegister());
        binding.buttonGoogle.setOnClickListener(view -> submitGoogle());

        viewModel.getLoading().observe(this, this::showLoading);
        viewModel.getMessage().observe(this, event -> {
            Integer message = event.getContentIfNotHandled();
            if (message != null) {
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
        viewModel.getSignedIn().observe(this, event -> {
            if (event.getContentIfNotHandled() != null) {
                MainActivity.open(this);
            }
        });
    }

    private void submitLogin() {
        if (FormField.validateAll(email, password)) {
            WindowInsetsHelper.hideKeyboard(this);
            viewModel.signIn(email.getText(), password.getText());
        }
    }

    private void submitGoogle() {
        WindowInsetsHelper.hideKeyboard(this);
        viewModel.signInWithGoogle(this);
    }

    /** Pentru resetare este nevoie doar de email. */
    private void submitPasswordReset() {
        if (FormField.validateAll(email)) {
            WindowInsetsHelper.hideKeyboard(this);
            viewModel.sendPasswordReset(email.getText());
        }
    }

    /** Emailul deja scris este preluat în formularul de înregistrare. */
    private void openRegister() {
        Intent intent = new Intent(this, RegisterActivity.class);
        String typedEmail = email.getText().trim();
        if (!typedEmail.isEmpty()) {
            intent.putExtra(RegisterActivity.EXTRA_EMAIL, typedEmail);
        }
        startActivity(intent);
    }

    private void showLoading(Boolean loading) {
        boolean busy = Boolean.TRUE.equals(loading);
        binding.progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        email.setEnabled(!busy);
        password.setEnabled(!busy);
        binding.buttonLogin.setEnabled(!busy);
        binding.buttonForgotPassword.setEnabled(!busy);
        binding.buttonRegister.setEnabled(!busy);
        binding.buttonGoogle.setEnabled(!busy);
    }
}
