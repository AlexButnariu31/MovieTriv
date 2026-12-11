package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.example.myapplication.R;

import java.util.regex.Pattern;

/**
 * Validarea câmpurilor din ecranele de autentificare și înregistrare.
 *
 * <p>Fiecare metodă întoarce {@link #VALID} dacă valoarea este corectă sau ID-ul mesajului de
 * eroare din strings.xml, care se afișează cu {@code TextInputLayout.setError()}. Clasa nu
 * folosește clase Android (nici {@code android.util.Patterns}), ca să poată fi testată cu JUnit
 * direct pe calculator.</p>
 */
public final class Validators {

    /** Rezultatul pentru o valoare corectă. */
    public static final int VALID = 0;

    /** Minimul cerut de Firebase Authentication. */
    public static final int MIN_PASSWORD_LENGTH = 6;
    public static final int MIN_NAME_LENGTH = 3;
    public static final int MAX_NAME_LENGTH = 20;

    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$");
    /** Litere (inclusiv cu diacritice), cifre, spațiu, punct, liniuță și underscore. */
    private static final Pattern NAME = Pattern.compile("^[\\p{L}0-9 ._-]+$");
    private static final Pattern NOT_NAME_CHARACTER = Pattern.compile("[^\\p{L}0-9 ._-]");

    /** Numele folosit când nu se poate deduce unul valid. */
    public static final String FALLBACK_NAME = "Jucător";

    private Validators() {
    }

    @StringRes
    public static int validateEmail(@Nullable String email) {
        String value = email == null ? "" : email.trim();
        if (value.isEmpty()) {
            return R.string.error_email_required;
        }
        if (!EMAIL.matcher(value).matches()) {
            return R.string.error_email_invalid;
        }
        return VALID;
    }

    @StringRes
    public static int validatePassword(@Nullable String password) {
        if (password == null || password.isEmpty()) {
            return R.string.error_password_required;
        }
        if (password.length() < MIN_PASSWORD_LENGTH) {
            return R.string.error_password_too_short;
        }
        return VALID;
    }

    /**
     * La autentificare parola este doar obligatorie: lungimea o verifică Firebase, iar un mesaj
     * „prea scurtă” ar da indicii despre parolă.
     */
    @StringRes
    public static int validateLoginPassword(@Nullable String password) {
        return password == null || password.isEmpty() ? R.string.error_password_required : VALID;
    }

    @StringRes
    public static int validatePasswordConfirmation(@Nullable String password,
                                                   @Nullable String confirmation) {
        if (confirmation == null || confirmation.isEmpty()) {
            return R.string.error_password_confirmation_required;
        }
        if (!confirmation.equals(password)) {
            return R.string.error_passwords_do_not_match;
        }
        return VALID;
    }

    @StringRes
    public static int validateDisplayName(@Nullable String name) {
        String value = name == null ? "" : name.trim();
        if (value.isEmpty()) {
            return R.string.error_name_required;
        }
        if (value.length() < MIN_NAME_LENGTH || value.length() > MAX_NAME_LENGTH) {
            return R.string.error_name_length;
        }
        if (!NAME.matcher(value).matches()) {
            return R.string.error_name_characters;
        }
        return VALID;
    }

    /**
     * Numele afișat pentru un cont fără profil în Firestore: numele din Firebase Auth (la
     * conectarea cu Google, numele contului Google) sau, dacă lipsește, partea din email
     * dinaintea lui „@”. Caracterele nepermise se elimină, iar numele se scurtează la
     * {@link #MAX_NAME_LENGTH}; dacă niciunul nu ajunge, {@link #FALLBACK_NAME}.
     */
    @NonNull
    public static String defaultDisplayName(@Nullable String authName, @Nullable String email) {
        String name = toDisplayName(authName);
        if (validateDisplayName(name) == VALID) {
            return name;
        }
        String prefix = email == null ? "" : email;
        int at = prefix.indexOf('@');
        if (at >= 0) {
            prefix = prefix.substring(0, at);
        }
        prefix = toDisplayName(prefix);
        return validateDisplayName(prefix) == VALID ? prefix : FALLBACK_NAME;
    }

    /** Prima literă (sau cifră) a numelui, cu majusculă, pentru cercul din bara de sus. */
    @NonNull
    public static String initialOf(@NonNull String name) {
        int index = 0;
        while (index < name.length()) {
            int character = name.codePointAt(index);
            if (Character.isLetterOrDigit(character)) {
                return new String(Character.toChars(Character.toUpperCase(character)));
            }
            index += Character.charCount(character);
        }
        return "?";
    }

    /** Elimină caracterele nepermise și scurtează textul, dacă se poate între două cuvinte. */
    @NonNull
    private static String toDisplayName(@Nullable String text) {
        String name = text == null ? "" : NOT_NAME_CHARACTER.matcher(text).replaceAll("").trim();
        if (name.length() <= MAX_NAME_LENGTH) {
            return name;
        }
        int space = name.lastIndexOf(' ', MAX_NAME_LENGTH);
        return name.substring(0, space >= MIN_NAME_LENGTH ? space : MAX_NAME_LENGTH).trim();
    }
}
