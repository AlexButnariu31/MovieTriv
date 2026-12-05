package com.example.myapplication.ui.auth;

import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.example.myapplication.util.Validators;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Objects;

/**
 * Un câmp de formular cu validare (taskul 13): un {@link TextInputLayout} și regula lui din
 * {@link Validators}.
 *
 * <p>Ca utilizatorul să nu vadă erori cât timp abia începe să scrie, câmpul se validează în timp
 * real (cu un {@link TextWatcher}) abia după ce a fost „atins”: după ce utilizatorul l-a părăsit
 * completat sau a apăsat butonul formularului. Eroarea se afișează cu
 * {@link TextInputLayout#setError(CharSequence)}.</p>
 */
final class FormField {

    /** Regula de validare: {@link Validators#VALID} sau ID-ul mesajului de eroare. */
    interface Rule {
        @StringRes
        int validate(@NonNull String value);
    }

    private final TextInputLayout layout;
    private final EditText editText;
    private final Rule rule;
    private boolean touched;

    FormField(@NonNull TextInputLayout layout, @NonNull Rule rule) {
        this.layout = layout;
        this.rule = rule;
        this.editText = Objects.requireNonNull(layout.getEditText(), "TextInputLayout fără EditText");
        onTextChanged(editText, this::refresh);
        editText.setOnFocusChangeListener((view, hasFocus) -> {
            if (!hasFocus && !getText().isEmpty()) {
                touched = true;
                refresh();
            }
        });
    }

    @NonNull
    String getText() {
        Editable text = editText.getText();
        return text == null ? "" : text.toString();
    }

    /** Validarea la trimiterea formularului: afișează eroarea chiar dacă câmpul este gol. */
    boolean validate() {
        touched = true;
        return showResult();
    }

    /**
     * Revalidează câmpul dacă a fost deja atins sau afișează o eroare (de exemplu, una restaurată
     * după rotirea ecranului). Se apelează și din afară: confirmarea parolei depinde de parolă.
     */
    void refresh() {
        if (touched || layout.getError() != null) {
            showResult();
        }
    }

    void requestFocus() {
        editText.requestFocus();
    }

    void setEnabled(boolean enabled) {
        layout.setEnabled(enabled);
    }

    private boolean showResult() {
        int error = rule.validate(getText());
        layout.setError(error == Validators.VALID ? null : layout.getContext().getString(error));
        return error == Validators.VALID;
    }

    /**
     * Validează toate câmpurile (ca să apară toate erorile odată) și mută focusul pe primul
     * câmp greșit.
     */
    static boolean validateAll(@NonNull FormField... fields) {
        FormField firstInvalid = null;
        for (FormField field : fields) {
            if (!field.validate() && firstInvalid == null) {
                firstInvalid = field;
            }
        }
        if (firstInvalid != null) {
            firstInvalid.requestFocus();
        }
        return firstInvalid == null;
    }

    /** Rulează {@code action} după fiecare modificare a textului. */
    static void onTextChanged(@NonNull EditText editText, @NonNull Runnable action) {
        editText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                action.run();
            }
        });
    }
}
