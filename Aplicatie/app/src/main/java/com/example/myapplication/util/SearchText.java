package com.example.myapplication.util;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Normalizarea textului pentru căutarea quiz-urilor: litere mici, fără diacritice, apostroful
 * tipografic ’ înlocuit cu ', iar spațiile multiple reduse la unul. Același cod normalizează și
 * textul scris de utilizator, și cheia de căutare a quiz-ului ({@code searchKey}), deci
 * „Acțiune” și „actiune” se potrivesc.
 */
public final class SearchText {

    private static final Pattern MARKS = Pattern.compile("\\p{M}+");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    private SearchText() {
    }

    /** Textul normalizat; pentru {@code null} întoarce un șir gol. */
    @NonNull
    public static String normalize(@Nullable String text) {
        if (text == null) {
            return "";
        }
        // NFD desparte literele de semnele diacritice (ș = s + virgulă), apoi semnele se șterg
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        String plain = MARKS.matcher(decomposed).replaceAll("")
                .replace('’', '\'')
                .replace('‘', '\'')
                .toLowerCase(Locale.ROOT);
        return SPACES.matcher(plain).replaceAll(" ").trim();
    }

    /**
     * Cheia de căutare a unui quiz: titlul și numele categoriilor lui, normalizate și despărțite
     * prin spații.
     */
    @NonNull
    public static String searchKey(@NonNull String title, @NonNull Iterable<String> categoryNames) {
        StringBuilder key = new StringBuilder(normalize(title));
        for (String name : categoryNames) {
            key.append(' ').append(normalize(name));
        }
        return key.toString();
    }

    /**
     * Textul pregătit pentru {@code LIKE '%' || :text || '%' ESCAPE '\'}: caracterele cu sens
     * special în LIKE (%, _ și \) se caută ca atare.
     */
    @NonNull
    public static String escapeLike(@NonNull String normalized) {
        return normalized.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
