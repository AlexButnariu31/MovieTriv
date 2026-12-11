package com.example.myapplication.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.example.myapplication.model.Category;
import com.example.myapplication.model.Question;
import com.example.myapplication.model.Quiz;
import com.example.myapplication.model.QuizCategory;
import com.google.gson.JsonParseException;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class QuizJsonParserTest {

    /** Testele unitare rulează din folderul modulului „app”. */
    private static final File ASSET = new File("src/main/assets/" + QuestionSeeder.ASSET_FILE);

    private static Reader openAsset() throws IOException {
        return Files.newBufferedReader(ASSET.toPath(), StandardCharsets.UTF_8);
    }

    private static QuizJsonParser.Result parseAsset() throws IOException {
        try (Reader reader = openAsset()) {
            return QuizJsonParser.parse(reader);
        }
    }

    // --- Fișierul real din assets ---

    @Test
    public void assetFileHasValidQuizzesOfTenQuestions() throws IOException {
        QuizJsonParser.Result result = parseAsset();
        assertTrue("versiunea trebuie să fie cel puțin 1", result.version >= 1);
        assertTrue("sunt prea puține quiz-uri: " + result.quizzes.size(), result.quizzes.size() >= 90);
        assertEquals(result.quizzes.size() * Quiz.QUESTION_COUNT, result.questions.size());
    }

    @Test
    public void noQuestionAppearsTwiceInTheAssetFile() throws IOException {
        Set<String> texts = new HashSet<>();
        for (Question question : parseAsset().questions) {
            assertTrue("întrebare duplicată: " + question.getText(), texts.add(question.getText()));
        }
    }

    @Test
    public void everyCategoryExceptGeneralHasQuizzes() throws IOException {
        Map<String, Integer> counts = new HashMap<>();
        for (QuizCategory link : parseAsset().links) {
            counts.merge(link.getCategoryId(), 1, Integer::sum);
        }
        for (Category category : Category.ALL) {
            Integer count = counts.get(category.getId());
            if (category.isAll()) {
                assertEquals("General nu are quiz-uri proprii", null, count);
            } else {
                assertTrue(category.getId() + " are prea puține quiz-uri: " + count,
                        count != null && count >= 4);
            }
        }
    }

    @Test
    public void readVersionMatchesTheFullParse() throws IOException {
        int version;
        try (Reader reader = openAsset()) {
            version = QuizJsonParser.readVersion(reader);
        }
        assertEquals(parseAsset().version, version);
    }

    @Test
    public void readVersionWorksWhenVersionComesLast() throws IOException {
        assertEquals(7, QuizJsonParser.readVersion(
                new StringReader("{\"quizzes\": [{\"id\": \"x\"}], \"version\": 7}")));
    }

    // --- Un quiz valid ---

    @Test
    public void validQuizKeepsTheQuestionOrderAndItsCategories() {
        QuizJsonParser.Result result = parse(quiz("drama-mix-1", "[\"drama\", \"decades\"]",
                questions(Quiz.QUESTION_COUNT)));

        assertEquals(1, result.quizzes.size());
        Quiz quiz = result.quizzes.get(0);
        assertEquals("drama-mix-1", quiz.getId());
        assertEquals("Dramă: de toate", quiz.getTitle());
        assertEquals(2, quiz.getDifficulty());
        assertEquals(0, quiz.getSortOrder());
        assertEquals(Arrays.asList("drama", "decades"), result.categoryIds.get("drama-mix-1"));
        assertEquals(2, result.links.size());

        List<Question> questions = result.questions;
        assertEquals(Quiz.QUESTION_COUNT, questions.size());
        for (int i = 0; i < questions.size(); i++) {
            assertEquals("drama-mix-1", questions.get(i).getQuizId());
            assertEquals(i, questions.get(i).getPosition());
            assertEquals("Întrebarea " + (i + 1) + "?", questions.get(i).getText());
        }
        // sursa lipsă înseamnă o întrebare originală
        assertEquals(Question.SOURCE_ORIGINAL, questions.get(0).getSource());
        assertEquals("d", questions.get(0).getCorrectAnswer());
    }

    // --- Quiz-uri greșite, respinse cu numărul și ID-ul lor ---

    @Test
    public void quizWithoutTenQuestionsIsRejected() {
        assertRejected(quiz("drama-mix-1", "[\"drama\"]", questions(9)),
                "Quiz-ul nr. 1 (drama-mix-1)", "exact 10 întrebări");
    }

    @Test
    public void unknownOrGeneralCategoryIsRejected() {
        assertRejected(quiz("x-1", "[\"western\"]", questions(10)), "categorie inexistentă");
        assertRejected(quiz("x-1", "[\"general\"]", questions(10)), "categorie inexistentă");
        assertRejected(quiz("x-1", "[]", questions(10)), "între 1 și 3 categorii");
        assertRejected(quiz("x-1", "[\"drama\", \"comedy\", \"horror\", \"scifi\"]", questions(10)),
                "între 1 și 3 categorii");
        assertRejected(quiz("x-1", "[\"drama\", \"drama\"]", questions(10)), "categorie repetată");
    }

    @Test
    public void duplicateQuizIdIsRejected() {
        String quiz = quiz("drama-mix-1", "[\"drama\"]", questions(10));
        assertRejected(quiz + ", " + quiz, "Quiz-ul nr. 2 (drama-mix-1)", "ID duplicat");
    }

    @Test
    public void wrongQuestionIsRejectedWithItsNumber() {
        String bad = questions(9) + ", {\"text\": \"Î?\", \"options\": [\"a\", \"b\", \"c\", \"d\"],"
                + " \"correctIndex\": 4, \"difficulty\": 1}";
        assertRejected(quiz("drama-mix-1", "[\"drama\"]", bad), "întrebarea nr. 10",
                "Index corect invalid");

        String emptyOption = questions(9) + ", {\"text\": \"Î?\", \"options\": [\"a\", \" \", \"c\","
                + " \"d\"], \"correctIndex\": 0, \"difficulty\": 1}";
        assertRejected(quiz("drama-mix-1", "[\"drama\"]", emptyOption), "o variantă este goală");

        String badSource = questions(9) + ", {\"text\": \"Î?\", \"options\": [\"a\", \"b\", \"c\","
                + " \"d\"], \"correctIndex\": 0, \"difficulty\": 1, \"source\": \"sporcle\"}";
        assertRejected(quiz("drama-mix-1", "[\"drama\"]", badSource), "sursă necunoscută");
    }

    // --- ajutoare ---

    private static String quiz(String id, String categories, String questions) {
        return "{\"id\": \"" + id + "\", \"title\": \"Dramă: de toate\","
                + " \"description\": \"Zece întrebări despre drame.\", \"categories\": " + categories
                + ", \"difficulty\": 2, \"questions\": [" + questions + "]}";
    }

    private static String questions(int count) {
        StringBuilder json = new StringBuilder();
        for (int i = 1; i <= count; i++) {
            if (i > 1) {
                json.append(", ");
            }
            json.append("{\"text\": \"Întrebarea ").append(i).append("?\",")
                    .append(" \"options\": [\"a\", \"b\", \"c\", \"d\"], \"correctIndex\": 3,")
                    .append(" \"difficulty\": ").append(1 + i % 3).append('}');
        }
        return json.toString();
    }

    private static QuizJsonParser.Result parse(String quizzesJson) {
        return QuizJsonParser.parse(new StringReader(
                "{\"version\": 1, \"quizzes\": [" + quizzesJson + "]}"));
    }

    private static void assertRejected(String quizzesJson, String... expectedParts) {
        try {
            parse(quizzesJson);
            fail("trebuia respins: " + quizzesJson);
        } catch (JsonParseException e) {
            for (String part : expectedParts) {
                assertTrue("mesaj neașteptat: " + e.getMessage(), e.getMessage().contains(part));
            }
        }
    }
}
