package com.example.myapplication.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.Category;
import com.example.myapplication.model.Question;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Citește fișierul assets/questions.json cu Gson:
 * {@code {"version": 1, "questions": [{text, options[4], correctIndex, genre, year, actor,
 * difficulty, source}, ...]}}.
 *
 * <p>Fiecare întrebare este verificată (4 variante, index corect, gen cunoscut, dificultate 1–3),
 * iar o greșeală oprește încărcarea cu un mesaj care spune numărul întrebării. Clasa nu
 * folosește clase Android, ca fișierul real să poată fi verificat cu JUnit.</p>
 */
public final class QuestionJsonParser {

    /** Conținutul fișierului: versiunea și întrebările. */
    public static final class Result {
        public final int version;
        @NonNull
        public final List<Question> questions;

        Result(int version, @NonNull List<Question> questions) {
            this.version = version;
            this.questions = Collections.unmodifiableList(questions);
        }
    }

    private QuestionJsonParser() {
    }

    /**
     * Citește doar câmpul „version”, fără să încarce întrebările în memorie. Așa, la fiecare
     * pornire se verifică repede dacă baza de date trebuie reîncărcată.
     */
    public static int readVersion(@NonNull Reader reader) throws IOException {
        JsonReader json = new JsonReader(reader);
        json.beginObject();
        while (json.hasNext()) {
            if ("version".equals(json.nextName())) {
                return json.nextInt();
            }
            json.skipValue();
        }
        throw new JsonParseException("Fișierul de întrebări nu are câmpul „version”");
    }

    /** Citește tot fișierul. Aruncă {@link JsonParseException} dacă o întrebare este greșită. */
    @NonNull
    public static Result parse(@NonNull Reader reader) {
        JsonElement rootElement = JsonParser.parseReader(reader);
        if (!rootElement.isJsonObject()) {
            throw new JsonParseException("Fișierul de întrebări trebuie să fie un obiect JSON");
        }
        JsonObject root = rootElement.getAsJsonObject();
        int version = requiredInt(root, "version");
        JsonElement questionsElement = root.get("questions");
        if (questionsElement == null || !questionsElement.isJsonArray()) {
            throw new JsonParseException("Lipsește lista „questions”");
        }

        JsonArray array = questionsElement.getAsJsonArray();
        List<Question> questions = new ArrayList<>(array.size());
        for (int i = 0; i < array.size(); i++) {
            try {
                questions.add(toQuestion(array.get(i).getAsJsonObject()));
            } catch (RuntimeException e) {
                throw new JsonParseException("Întrebarea nr. " + (i + 1) + ": " + e.getMessage(), e);
            }
        }
        return new Result(version, questions);
    }

    @NonNull
    private static Question toQuestion(@NonNull JsonObject json) {
        String text = requiredString(json, "text");

        JsonElement optionsElement = json.get("options");
        if (optionsElement == null || !optionsElement.isJsonArray()) {
            throw new IllegalArgumentException("lipsesc variantele („options”)");
        }
        List<String> options = new ArrayList<>();
        for (JsonElement option : optionsElement.getAsJsonArray()) {
            String value = option.isJsonNull() ? "" : option.getAsString().trim();
            if (value.isEmpty()) {
                throw new IllegalArgumentException("o variantă este goală");
            }
            options.add(value);
        }

        String genre = requiredString(json, "genre");
        if (!isKnownGenre(genre)) {
            throw new IllegalArgumentException("gen necunoscut: " + genre);
        }
        int difficulty = requiredInt(json, "difficulty");
        if (difficulty < Question.DIFFICULTY_EASY || difficulty > Question.DIFFICULTY_HARD) {
            throw new IllegalArgumentException("dificultatea trebuie să fie între 1 și 3: " + difficulty);
        }
        String source = optionalString(json, "source");
        if (source == null) {
            source = Question.SOURCE_ORIGINAL;
        } else if (!Question.SOURCE_ORIGINAL.equals(source) && !Question.SOURCE_OPENTDB.equals(source)) {
            throw new IllegalArgumentException("sursă necunoscută: " + source);
        }

        // Question.of verifică numărul de variante și indexul răspunsului corect
        return Question.of(text, options, requiredInt(json, "correctIndex"), genre,
                requiredInt(json, "year"), optionalString(json, "actor"), difficulty, source);
    }

    private static boolean isKnownGenre(@NonNull String genre) {
        for (Category category : Category.ALL) {
            if (category.getType() == Category.Type.GENRE && genre.equals(category.getGenre())) {
                return true;
            }
        }
        return false;
    }

    @NonNull
    private static String requiredString(@NonNull JsonObject json, @NonNull String name) {
        String value = optionalString(json, name);
        if (value == null) {
            throw new IllegalArgumentException("lipsește câmpul „" + name + "”");
        }
        return value;
    }

    /** Valoarea câmpului fără spații la capete sau {@code null} dacă lipsește ori este goală. */
    @Nullable
    private static String optionalString(@NonNull JsonObject json, @NonNull String name) {
        JsonElement element = json.get(name);
        if (element == null || element.isJsonNull()) {
            return null;
        }
        String value = element.getAsString().trim();
        return value.isEmpty() ? null : value;
    }

    private static int requiredInt(@NonNull JsonObject json, @NonNull String name) {
        JsonElement element = json.get(name);
        if (element == null || element.isJsonNull()) {
            throw new IllegalArgumentException("lipsește câmpul „" + name + "”");
        }
        try {
            return element.getAsInt();
        } catch (NumberFormatException | UnsupportedOperationException | IllegalStateException e) {
            throw new IllegalArgumentException("câmpul „" + name + "” trebuie să fie număr", e);
        }
    }
}
