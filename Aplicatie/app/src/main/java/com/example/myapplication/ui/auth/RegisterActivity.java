package com.example.myapplication.ui.auth;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.example.myapplication.databinding.ActivityRegisterBinding;
import com.example.myapplication.ui.main.MainActivity;
import com.example.myapplication.util.Validators;
import com.example.myapplication.util.WindowInsetsHelper;
import com.google.android.material.snackbar.Snackbar;

/**
 * Crearea unui cont: nume afișat, email, parolă și confirmarea parolei. După înregistrare,
 * utilizatorul este autentificat și ajunge direct în ecranul principal.
 */
public class RegisterActivity extends AppCompatActivity {

    /** Emailul scris deja în ecranul de autentificare (opțional). */
    static final String EXTRA_EMAIL = "com.example.myapplication.extra.EMAIL";

    private ActivityRegisterBinding binding;
    private AuthViewModel viewModel;
    private FormField name;
    private FormField email;
    private FormField password;
    private FormField passwordConfirmation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        WindowInsetsHelper.applySystemBarsAndIme(binding.main);

        viewModel = new ViewModelProvider(this).get(AuthViewModel.class);

        name = new FormField(binding.inputName, Validators::validateDisplayName);
        email = new FormField(binding.inputEmail, Validators::validateEmail);
        password = new FormField(binding.inputPassword, Validators::validatePassword);
        passwordConfirmation = new FormField(binding.inputPasswordConfirm,
                value -> Validators.validatePasswordConfirmation(password.getText(), value));
        // confirmarea depinde și de parolă, deci se revalidează când se schimbă parola
        FormField.onTextChanged(binding.editPassword, passwordConfirmation::refresh);

        if (savedInstanceState == null) {
            String typedEmail = getIntent().getStringExtra(EXTRA_EMAIL);
            if (typedEmail != null) {
                binding.editEmail.setText(typedEmail);
            }
        }

        binding.editPasswordConfirm.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                submitRegistration();
                return true;
            }
            return false;
        });
        binding.buttonRegister.setOnClickListener(view -> submitRegistration());
        binding.buttonHaveAccount.setOnClickListener(view -> finish());

        viewModel.getLoading().observe(this, this::showLoading);
        viewModel.getMessage().observe(this, event -> {
            Integer message = event.getContentIfNotHandled();
            if (message != null) {
                Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG).show();
            }
        });
        viewModel.getSignedIn().observe(this, event -> {
            if (event.getContentIfNotHandled() != null) {
                // închide și ecranul de autentificare de dedesubt
                MainActivity.open(this);
            }
        });
    }

    private void submitRegistration() {
        if (FormField.validateAll(name, email, password, passwordConfirmation)) {
            WindowInsetsHelper.hideKeyboard(this);
            viewModel.register(name.getText(), email.getText(), password.getText());
        }
    }

    private void showLoading(Boolean loading) {
        boolean busy = Boolean.TRUE.equals(loading);
        binding.progress.setVisibility(busy ? View.VISIBLE : View.GONE);
        name.setEnabled(!busy);
        email.setEnabled(!busy);
        password.setEnabled(!busy);
        passwordConfirmation.setEnabled(!busy);
        binding.buttonRegister.setEnabled(!busy);
        binding.buttonHaveAccount.setEnabled(!busy);
    }
}
