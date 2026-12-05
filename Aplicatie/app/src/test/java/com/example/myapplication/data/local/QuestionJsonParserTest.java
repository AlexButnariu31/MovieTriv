package com.example.myapplication.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.example.myapplication.data.repository.QuestionRepository;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.Question;
import com.google.gson.JsonParseException;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HashSet;
import java.util.Set;

public class QuestionJsonParserTest {

    /** Testele unitare rulează din folderul modulului „app”. */
    private static final File ASSET = new File("src/main/assets/" + QuestionSeeder.ASSET_FILE);

    private static Reader openAsset() throws IOException {
        return Files.newBufferedReader(ASSET.toPath(), StandardCharsets.UTF_8);
    }

    // --- Fișierul real din assets (taskurile 16 și 19) ---

    @Test
    public void assetFileIsValidAndHasEnoughQuestions() throws IOException {
        QuestionJsonParser.Result result;
        try (Reader reader = openAsset()) {
            result = QuestionJsonParser.parse(reader);
        }
        assertTrue("versiunea trebuie să fie cel puțin 1", result.version >= 1);
        assertTrue("planul cere cel puțin 150 de întrebări", result.questions.size() >= 150);

        Set<String> texts = new HashSet<>();
        for (Question question : result.questions) {
            assertTrue("întrebare duplicată: " + question.getText(), texts.add(question.getText()));
        }
    }

    @Test
    public void everyCategoryCanFillTheLongestQuiz() throws IOException {
        QuestionJsonParser.Result result;
        try (Reader reader = openAsset()) {
            result = QuestionJsonParser.parse(reader);
        }
        for (Category category : Category.ALL) {
            int count = 0;
            for (Question question : result.questions) {
                if (category.matches(question)) {
                    count++;
                }
            }
            assertTrue(category.getId() + " are doar " + count + " întrebări",
                    count >= QuestionRepository.MAX_QUESTIONS);
        }
    }

    @Test
    public void readVersionMatchesTheFullParse() throws IOException {
        int version;
        try (Reader reader = openAsset()) {
            version = QuestionJsonParser.readVersion(reader);
        }
        try (Reader reader = openAsset()) {
            assertEquals(QuestionJsonParser.parse(reader).version, version);
        }
    }

    // --- Validarea întrebărilor ---

    @Test
    public void optionalFieldsGetDefaults() {
        Question question = parseSingle("{\"text\": \"Î?\", \"options\": [\"a\", \"b\", \"c\", \"d\"],"
                + " \"correctIndex\": 3, \"genre\": \"SF\", \"year\": 1999, \"actor\": \"  \","
                + " \"difficulty\": 2}");
        assertEquals("d", question.getCorrectAnswer());
        assertNull("un actor gol devine null", question.getActor());
        assertEquals(Question.SOURCE_ORIGINAL, question.getSource());
    }

    @Test
    public void readVersionWorksWhenVersionComesLast() throws IOException {
        assertEquals(7, QuestionJsonParser.readVersion(
                new StringReader("{\"questions\": [{\"text\": \"x\"}], \"version\": 7}")));
    }

    @Test
    public void wrongQuestionsAreRejectedWithTheirNumber() {
        String valid = question("\"options\": [\"a\", \"b\", \"c\", \"d\"], \"correctIndex\": 0,"
                + " \"genre\": \"SF\"");
        assertRejected(valid + ", " + question("\"options\": [\"a\", \"b\", \"c\"], \"correctIndex\": 0,"
                + " \"genre\": \"SF\""), "Întrebarea nr. 2");
        assertRejected(question("\"options\": [\"a\", \"b\", \"c\", \"d\"], \"correctIndex\": 4,"
                + " \"genre\": \"SF\""), "Index corect invalid");
        assertRejected(question("\"options\": [\"a\", \"b\", \"c\", \"d\"], \"correctIndex\": 0,"
                + " \"genre\": \"Western\""), "gen necunoscut");
    }

    private static String question(String fields) {
        return "{\"text\": \"Î?\", " + fields + ", \"year\": 2000, \"difficulty\": 1}";
    }

    private static Question parseSingle(String questionJson) {
        return QuestionJsonParser.parse(new StringReader(
                "{\"version\": 1, \"questions\": [" + questionJson + "]}")).questions.get(0);
    }

    private static void assertRejected(String questionsJson, String expectedMessage) {
        try {
            QuestionJsonParser.parse(new StringReader(
                    "{\"version\": 1, \"questions\": [" + questionsJson + "]}"));
            fail("trebuia respins: " + questionsJson);
        } catch (JsonParseException e) {
            assertTrue("mesaj neașteptat: " + e.getMessage(), e.getMessage().contains(expectedMessage));
        }
    }
}
