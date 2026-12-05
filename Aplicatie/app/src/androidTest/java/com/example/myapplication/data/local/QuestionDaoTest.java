package com.example.myapplication.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.myapplication.data.repository.QuestionRepository;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.GameHistory;
import com.example.myapplication.model.Question;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Verifică interogările Room pe o bază în memorie (nu atinge baza reală a aplicației), populată
 * cu fișierul real din assets: filtrele SQL trebuie să dea aceleași rezultate ca
 * {@link Category#matches(Question)}.
 */
@RunWith(AndroidJUnit4.class)
public class QuestionDaoTest {

    private AppDatabase database;
    private QuestionDao dao;
    private List<Question> questions;

    @Before
    public void setUp() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).build();
        dao = database.questionDao();
        try (Reader reader = new InputStreamReader(
                context.getAssets().open(QuestionSeeder.ASSET_FILE), StandardCharsets.UTF_8)) {
            questions = QuestionJsonParser.parse(reader).questions;
        }
        dao.replaceAll(questions);
    }

    @After
    public void tearDown() {
        database.close();
    }

    @Test
    public void replaceAllDoesNotDuplicateQuestions() {
        dao.replaceAll(questions);
        assertEquals(questions.size(), dao.count());
    }

    @Test
    public void countsMatchTheCategoryFilters() {
        for (Category category : Category.ALL) {
            int expected = 0;
            for (Question question : questions) {
                if (category.matches(question)) {
                    expected++;
                }
            }
            assertEquals(category.getId(), expected, dao.countFor(category));
            assertTrue(category.getId(), dao.countFor(category) >= QuestionRepository.MAX_QUESTIONS);
        }
    }

    @Test
    public void randomQuestionsAreDistinctAndFromTheCategory() {
        for (Category category : Category.ALL) {
            List<Question> random = dao.getRandomFor(category, QuestionRepository.MAX_QUESTIONS);
            assertEquals(category.getId(), QuestionRepository.MAX_QUESTIONS, random.size());
            Set<Long> ids = new HashSet<>();
            for (Question question : random) {
                assertTrue(category.getId() + ": " + question, category.matches(question));
                assertTrue("întrebare repetată: " + question, ids.add(question.getId()));
            }
        }
    }

    @Test
    public void historyIsDeletedOnlyForOneUserAndCategory() {
        GameHistoryDao history = database.gameHistoryDao();
        history.insert(GameHistory.of("ana", "action", 10, 7, 980, 1L));
        history.insert(GameHistory.of("ana", "action", 20, 15, 2100, 2L));
        history.insert(GameHistory.of("ana", "horror", 10, 5, 600, 3L));
        history.insert(GameHistory.of("ion", "action", 10, 9, 1400, 4L));

        assertEquals(2, history.deleteHistory("ana", "action"));
        assertEquals(0, history.deleteHistory("ana", "action"));
        assertEquals(1, history.deleteHistory("ana", "horror"));
        assertEquals(1, history.deleteHistory("ion", "action"));
    }
}
