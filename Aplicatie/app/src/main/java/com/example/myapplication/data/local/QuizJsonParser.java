package com.example.myapplication.data.local;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.Category;
import com.example.myapplication.model.Question;
import com.example.myapplication.model.Quiz;
import com.example.myapplication.model.QuizCategory;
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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Citește fișierul assets/quizzes.json cu Gson:
 * {@code {"version": 1, "quizzes": [{id, title, description, categories[], difficulty,
 * questions: [{text, options[4], correctIndex, difficulty, source}, ...]}, ...]}}.
 *
 * <p>Verifică fiecare quiz: ID unic, titlu, 1–3 categorii existente (fără General), dificultate
 * 1–3 și exact 10 întrebări, fiecare cu 4 variante și un index corect între 0 și 3. O greșeală
 * oprește încărcarea cu un mesaj care spune quiz-ul și întrebarea. Clasa nu folosește clase
 * Android, ca fișierul real să poată fi verificat cu JUnit.</p>
 */
public final class QuizJsonParser {

    /** Câte categorii poate avea un quiz. */
    public static final int MAX_CATEGORIES = 3;

    /** Conținutul fișierului: versiunea, quiz-urile, legăturile cu categoriile și întrebările. */
    public static final class Result {
        public final int version;
        @NonNull
        public final List<Quiz> quizzes;
        @NonNull
        public final List<QuizCategory> links;
        @NonNull
        public final List<Question> questions;
        /** ID-urile categoriilor fiecărui quiz, după ID-ul quiz-ului (pentru cheia de căutare). */
        @NonNull
        public final Map<String, List<String>> categoryIds;

        Result(int version, @NonNull List<Quiz> quizzes, @NonNull List<QuizCategory> links,
               @NonNull List<Question> questions, @NonNull Map<String, List<String>> categoryIds) {
            this.version = version;
            this.quizzes = Collections.unmodifiableList(quizzes);
            this.links = Collections.unmodifiableList(links);
            this.questions = Collections.unmodifiableList(questions);
            this.categoryIds = Collections.unmodifiableMap(categoryIds);
        }
    }

    private QuizJsonParser() {
    }

    /**
     * Citește doar câmpul „version”, fără să încarce quiz-urile în memorie. Așa, la fiecare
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
        throw new JsonParseException("Fișierul de quiz-uri nu are câmpul „version”");
    }

    /** Citește tot fișierul. Aruncă {@link JsonParseException} dacă un quiz este greșit. */
    @NonNull
    public static Result parse(@NonNull Reader reader) {
        JsonElement rootElement = JsonParser.parseReader(reader);
        if (!rootElement.isJsonObject()) {
            throw new JsonParseException("Fișierul de quiz-uri trebuie să fie un obiect JSON");
        }
        JsonObject root = rootElement.getAsJsonObject();
        int version = requiredInt(root, "version");
        JsonElement quizzesElement = root.get("quizzes");
        if (quizzesElement == null || !quizzesElement.isJsonArray()) {
            throw new JsonParseException("Lipsește lista „quizzes”");
        }

        JsonArray array = quizzesElement.getAsJsonArray();
        List<Quiz> quizzes = new ArrayList<>(array.size());
        List<QuizCategory> links = new ArrayList<>();
        List<Question> questions = new ArrayList<>(array.size() * Quiz.QUESTION_COUNT);
        Map<String, List<String>> categoryIds = new LinkedHashMap<>();
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < array.size(); i++) {
            String where = "Quiz-ul nr. " + (i + 1);
            try {
                JsonObject json = array.get(i).getAsJsonObject();
                String id = requiredString(json, "id");
                where += " (" + id + ")";
                if (!ids.add(id)) {
                    throw new IllegalArgumentException("ID duplicat");
                }
                quizzes.add(Quiz.of(id, requiredString(json, "title"),
                        requiredString(json, "description"), difficulty(json), i));
                List<String> categories = categories(json);
                categoryIds.put(id, categories);
                for (String categoryId : categories) {
                    links.add(QuizCategory.of(id, categoryId));
                }
                questions.addAll(questions(json, id));
            } catch (RuntimeException e) {
                throw new JsonParseException(where + ": " + e.getMessage(), e);
            }
        }
        return new Result(version, quizzes, links, questions, categoryIds);
    }

    @NonNull
    private static List<String> categories(@NonNull JsonObject json) {
        JsonElement element = json.get("categories");
        if (element == null || !element.isJsonArray()) {
            throw new IllegalArgumentException("lipsesc categoriile („categories”)");
        }
        List<String> categories = new ArrayList<>();
        for (JsonElement category : element.getAsJsonArray()) {
            String id = category.isJsonNull() ? "" : category.getAsString().trim();
            if (!Category.isAssignable(id)) {
                throw new IllegalArgumentException("categorie inexistentă: „" + id + "”");
            }
            if (categories.contains(id)) {
                throw new IllegalArgumentException("categorie repetată: " + id);
            }
            categories.add(id);
        }
        if (categories.isEmpty() || categories.size() > MAX_CATEGORIES) {
            throw new IllegalArgumentException("un quiz are între 1 și " + MAX_CATEGORIES
                    + " categorii, nu " + categories.size());
        }
        return categories;
    }

    @NonNull
    private static List<Question> questions(@NonNull JsonObject json, @NonNull String quizId) {
        JsonElement element = json.get("questions");
        if (element == null || !element.isJsonArray()) {
            throw new IllegalArgumentException("lipsesc întrebările („questions”)");
        }
        JsonArray array = element.getAsJsonArray();
        if (array.size() != Quiz.QUESTION_COUNT) {
            throw new IllegalArgumentException("un quiz are exact " + Quiz.QUESTION_COUNT
                    + " întrebări, nu " + array.size());
        }
        List<Question> questions = new ArrayList<>(array.size());
        for (int position = 0; position < array.size(); position++) {
            try {
                questions.add(toQuestion(array.get(position).getAsJsonObject(), quizId, position));
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("întrebarea nr. " + (position + 1) + ": "
                        + e.getMessage(), e);
            }
        }
        return questions;
    }

    @NonNull
    private static Question toQuestion(@NonNull JsonObject json, @NonNull String quizId,
                                       int position) {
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

        String source = optionalString(json, "source");
        if (source == null) {
            source = Question.SOURCE_ORIGINAL;
        } else if (!Question.SOURCE_ORIGINAL.equals(source) && !Question.SOURCE_OPENTDB.equals(source)) {
            throw new IllegalArgumentException("sursă necunoscută: " + source);
        }

        // Question.of verifică numărul de variante și indexul răspunsului corect
        return Question.of(quizId, position, text, options, requiredInt(json, "correctIndex"),
                difficulty(json), source);
    }

    private static int difficulty(@NonNull JsonObject json) {
        int difficulty = requiredInt(json, "difficulty");
        if (difficulty < Question.DIFFICULTY_EASY || difficulty > Question.DIFFICULTY_HARD) {
            throw new IllegalArgumentException("dificultatea trebuie să fie între 1 și 3: " + difficulty);
        }
        return difficulty;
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
