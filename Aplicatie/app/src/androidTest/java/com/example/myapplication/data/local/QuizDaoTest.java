package com.example.myapplication.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.room.Room;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.example.myapplication.model.Category;
import com.example.myapplication.model.GameHistory;
import com.example.myapplication.model.Question;
import com.example.myapplication.model.Quiz;
import com.example.myapplication.model.QuizCategory;
import com.example.myapplication.model.QuizWithCategories;
import com.example.myapplication.util.SearchText;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Verifică interogările Room pe o bază în memorie (nu atinge baza reală a aplicației), populată
 * cu fișierul real de quiz-uri din assets.
 */
@RunWith(AndroidJUnit4.class)
public class QuizDaoTest {

    private Context context;
    private AppDatabase database;
    private QuizDao quizDao;
    private QuestionDao questionDao;
    private QuizJsonParser.Result result;

    @Before
    public void setUp() throws Exception {
        context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase.class).build();
        quizDao = database.quizDao();
        questionDao = database.questionDao();
        try (Reader reader = new InputStreamReader(
                context.getAssets().open(QuestionSeeder.ASSET_FILE), StandardCharsets.UTF_8)) {
            result = QuizJsonParser.parse(reader);
        }
        for (Quiz quiz : result.quizzes) {
            List<String> names = new ArrayList<>();
            for (String id : result.categoryIds.get(quiz.getId())) {
                names.add(context.getString(Category.findById(id).getTitleRes()));
            }
            quiz.setSearchKey(SearchText.searchKey(quiz.getTitle(), names));
        }
        quizDao.replaceAll(result.quizzes, result.links, result.questions);
    }

    @After
    public void tearDown() {
        database.close();
    }

    @Test
    public void replaceAllDoesNotDuplicateQuizzesOrQuestions() {
        quizDao.replaceAll(result.quizzes, result.links, result.questions);
        assertEquals(result.quizzes.size(), quizDao.count());
        assertEquals(result.questions.size(), questionDao.count());
    }

    @Test
    public void everyQuizHasItsTenQuestionsInOrder() {
        for (Quiz quiz : result.quizzes) {
            List<Question> questions = questionDao.getForQuiz(quiz.getId());
            assertEquals(quiz.getId(), Quiz.QUESTION_COUNT, questions.size());
            for (int i = 0; i < questions.size(); i++) {
                assertEquals(quiz.getId(), i, questions.get(i).getPosition());
            }
        }
        assertTrue(questionDao.getForQuiz("nu-exista").isEmpty());
    }

    @Test
    public void categoryCountsMatchTheFile() throws Exception {
        Map<String, Integer> expected = new HashMap<>();
        for (QuizCategory link : result.links) {
            expected.merge(link.getCategoryId(), 1, Integer::sum);
        }
        Map<String, Integer> actual = new HashMap<>();
        for (QuizDao.CategoryCount row : valueOf(quizDao.observeCategoryCounts())) {
            actual.put(row.categoryId, row.quizCount);
        }
        assertEquals(expected, actual);
        assertEquals(Integer.valueOf(result.quizzes.size()), valueOf(quizDao.observeCount()));
    }

    @Test
    public void categoryListHoldsOnlyItsQuizzesSortedLikeTheFile() throws Exception {
        List<QuizWithCategories> drama = valueOf(quizDao.observeByCategory(Category.DRAMA.getId()));
        assertFalse(drama.isEmpty());
        int previous = -1;
        for (QuizWithCategories row : drama) {
            assertTrue(row.quiz.getId(), row.categoryIds.contains(Category.DRAMA.getId()));
            assertTrue(row.quiz.getSortOrder() > previous);
            previous = row.quiz.getSortOrder();
        }
        assertEquals(result.quizzes.size(), valueOf(quizDao.observeAll()).size());
    }

    @Test
    public void searchIgnoresDiacriticsAndFindsCategoryNames() throws Exception {
        List<QuizWithCategories> found = valueOf(quizDao.search(
                SearchText.escapeLike(SearchText.normalize("COMEDIE")), null));
        assertFalse(found.isEmpty());
        List<QuizWithCategories> onlyDecades = valueOf(quizDao.search(
                SearchText.escapeLike(SearchText.normalize("comedie")), Category.DECADES.getId()));
        assertTrue(onlyDecades.size() < found.size());
        for (QuizWithCategories row : onlyDecades) {
            assertTrue(row.categoryIds.contains(Category.DECADES.getId()));
        }
        assertTrue(valueOf(quizDao.search(SearchText.escapeLike("100%"), null)).isEmpty());
    }

    @Test
    public void historyIsDeletedOnlyForOneUserAndQuiz() {
        GameHistoryDao history = database.gameHistoryDao();
        history.insert(GameHistory.of("ana", "action-mix-1", 10, 7, 980, 1L));
        history.insert(GameHistory.of("ana", "action-mix-1", 10, 9, 1500, 2L));
        history.insert(GameHistory.of("ana", "horror-mix-1", 10, 5, 600, 3L));
        history.insert(GameHistory.of("ion", "action-mix-1", 10, 9, 1400, 4L));

        assertEquals(150.0, history.getBestAverage("ana", "action-mix-1"), 1e-9);
        GameHistory best = history.getBestGame("ana", "action-mix-1");
        assertNotNull(best);
        assertEquals(1500, best.getScore());

        assertEquals(2, history.deleteHistory("ana", "action-mix-1"));
        assertEquals(0, history.deleteHistory("ana", "action-mix-1"));
        assertEquals(1, history.deleteHistory("ana", "horror-mix-1"));
        assertEquals(1, history.deleteHistory("ion", "action-mix-1"));
    }

    /** Prima valoare a unui LiveData din Room, observat pe firul principal. */
    private static <T> T valueOf(LiveData<T> liveData) throws InterruptedException {
        AtomicReference<T> value = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Observer<T> observer = new Observer<T>() {
            @Override
            public void onChanged(T t) {
                value.set(t);
                latch.countDown();
                liveData.removeObserver(this);
            }
        };
        InstrumentationRegistry.getInstrumentation().runOnMainSync(
                () -> liveData.observeForever(observer));
        assertTrue("LiveData nu a primit nicio valoare", latch.await(5, TimeUnit.SECONDS));
        return value.get();
    }
}
