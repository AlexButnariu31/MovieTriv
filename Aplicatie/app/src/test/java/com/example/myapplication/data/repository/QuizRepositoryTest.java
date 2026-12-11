package com.example.myapplication.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;

import com.example.myapplication.data.local.FakeQuizDao;
import com.example.myapplication.data.local.QuestionDao;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.Question;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executor;

public class QuizRepositoryTest {

    /** Rulează imediat, pe firul testului (în locul firului bazei de date și al celui principal). */
    private static final Executor DIRECT = Runnable::run;

    /** Întrebările unui quiz, ca din Room: ordonate după poziție. */
    private static final class FakeQuestionDao implements QuestionDao {
        int reads;

        @Override
        public List<Question> getForQuiz(@NonNull String quizId) {
            reads++;
            if (!"scifi-mix-1".equals(quizId)) {
                return new ArrayList<>();
            }
            List<Question> questions = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                questions.add(Question.of(quizId, i, "Întrebarea " + (i + 1) + "?",
                        Arrays.asList("a", "b", "c", "d"), i % 4, 1 + i % 3,
                        Question.SOURCE_ORIGINAL));
            }
            return questions;
        }

        @Override
        public int count() {
            return 10;
        }
    }

    private final FakeQuizDao quizDao = new FakeQuizDao();
    private final FakeQuestionDao questionDao = new FakeQuestionDao();
    private final QuizRepository repository = new QuizRepository(quizDao, questionDao, DIRECT, DIRECT);

    @Test
    public void sameQuizGivesTheSameQuestionsInTheSameOrder() {
        List<List<String>> loads = new ArrayList<>();
        for (int load = 0; load < 2; load++) {
            repository.getQuizQuestions("scifi-mix-1", questions -> {
                List<String> texts = new ArrayList<>();
                for (Question question : questions) {
                    texts.add(question.getText());
                }
                loads.add(texts);
            });
        }

        assertEquals(2, questionDao.reads);
        assertEquals(10, loads.get(0).size());
        assertEquals("Întrebarea 1?", loads.get(0).get(0));
        assertEquals("Întrebarea 10?", loads.get(0).get(9));
        assertEquals(loads.get(0), loads.get(1));
    }

    @Test
    public void unknownQuizGivesAnEmptyList() {
        List<List<Question>> result = new ArrayList<>();
        repository.getQuizQuestions("nu-exista", result::add);
        assertEquals(Collections.emptyList(), result.get(0));
    }

    @Test(expected = UnsupportedOperationException.class)
    public void questionsCannotBeChangedByTheCaller() {
        List<List<Question>> result = new ArrayList<>();
        repository.getQuizQuestions("scifi-mix-1", result::add);
        result.get(0).clear();
    }

    @Test
    public void generalListsAllQuizzesAndOtherCategoriesOnlyTheirOwn() {
        repository.observeQuizzes(Category.GENERAL);
        repository.observeQuizzes(Category.DRAMA);
        assertEquals(Arrays.asList("all", "category:drama"), quizDao.calls);
        assertTrue(Category.GENERAL.isAll());
    }

    @Test
    public void searchNormalizesTheTextAndLooksInEveryCategoryForGeneral() {
        repository.search("  Acțiune   ȘI Groază ", Category.GENERAL);
        repository.search(null, null);
        repository.search("100%_sigur", Category.HORROR);
        assertEquals(Arrays.asList(
                "search:actiune si groaza|null",
                "search:|null",
                "search:100\\%\\_sigur|horror"), quizDao.calls);
    }
}
