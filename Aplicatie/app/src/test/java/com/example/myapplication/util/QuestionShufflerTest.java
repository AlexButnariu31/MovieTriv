package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;

import com.example.myapplication.model.Question;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class QuestionShufflerTest {

    private static final String QUIZ_ID = "drama-quotes-1";

    private static Question question(long id, int position, int correctIndex, int difficulty) {
        Question question = Question.of(QUIZ_ID, position, "Întrebarea " + id + "?",
                Arrays.asList("A" + id, "B" + id, "C" + id, "D" + id), correctIndex,
                difficulty, Question.SOURCE_ORIGINAL);
        question.setId(id);
        return question;
    }

    @Test
    public void shuffledCopyKeepsTheCorrectAnswerIdQuizAndPosition() {
        Random random = new Random(42);
        for (int correct = 0; correct < Question.OPTION_COUNT; correct++) {
            Question original = question(7, 3, correct, Question.DIFFICULTY_MEDIUM);
            Question copy = QuestionShuffler.shuffleOptions(original, random);

            assertNotSame(original, copy);
            assertEquals(7, copy.getId());
            assertEquals(QUIZ_ID, copy.getQuizId());
            assertEquals(3, copy.getPosition());
            assertEquals(original.getText(), copy.getText());
            assertEquals(original.getCorrectAnswer(), copy.getCorrectAnswer());
            assertEquals(new HashSet<>(original.getOptions()), new HashSet<>(copy.getOptions()));
            // întrebarea primită nu se modifică
            assertEquals(correct, original.getCorrectIndex());
        }
    }

    @Test
    public void correctAnswerEndsUpOnEveryPosition() {
        Random random = new Random(1);
        Set<Integer> positions = new HashSet<>();
        for (int i = 0; i < 100; i++) {
            positions.add(QuestionShuffler.shuffleOptions(question(i, 0, 0, 1), random)
                    .getCorrectIndex());
        }
        assertEquals(Question.OPTION_COUNT, positions.size());
    }

    @Test
    public void preparedQuestionsKeepTheQuizOrder() {
        List<Question> questions = new ArrayList<>();
        int[] difficulties = {3, 1, 2, 3, 1, 2, 2, 3, 1, 1};
        for (int i = 0; i < difficulties.length; i++) {
            questions.add(question(100 + i, i, i % 4, difficulties[i]));
        }

        List<Question> prepared = QuestionShuffler.prepare(questions, new Random(5));

        assertEquals(questions.size(), prepared.size());
        for (int i = 0; i < prepared.size(); i++) {
            // ordinea nu se schimbă, chiar dacă dificultățile sunt amestecate
            assertEquals(100 + i, prepared.get(i).getId());
            assertEquals(i, prepared.get(i).getPosition());
            assertEquals(questions.get(i).getCorrectAnswer(), prepared.get(i).getCorrectAnswer());
        }
    }
}
