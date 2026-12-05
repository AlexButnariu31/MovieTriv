package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.model.Question;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class QuestionShufflerTest {

    private static Question question(long id, int correctIndex, int difficulty) {
        Question question = Question.of("Întrebarea " + id + "?",
                Arrays.asList("A" + id, "B" + id, "C" + id, "D" + id), correctIndex,
                "Dramă", 1994, null, difficulty, Question.SOURCE_ORIGINAL);
        question.setId(id);
        return question;
    }

    @Test
    public void shuffledCopyKeepsTheCorrectAnswerAndTheId() {
        Random random = new Random(42);
        for (int correct = 0; correct < Question.OPTION_COUNT; correct++) {
            Question original = question(7, correct, Question.DIFFICULTY_MEDIUM);
            Question copy = QuestionShuffler.shuffleOptions(original, random);

            assertNotSame(original, copy);
            assertEquals(7, copy.getId());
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
            positions.add(QuestionShuffler.shuffleOptions(question(i, 0, 1), random).getCorrectIndex());
        }
        assertEquals(Question.OPTION_COUNT, positions.size());
    }

    @Test
    public void preparedQuestionsGoFromEasyToHard() {
        List<Question> questions = new ArrayList<>();
        int[] difficulties = {3, 1, 2, 3, 1, 2, 2, 3, 1, 1};
        for (int i = 0; i < difficulties.length; i++) {
            questions.add(question(i, i % 4, difficulties[i]));
        }

        List<Question> prepared = QuestionShuffler.prepare(questions, new Random(5));

        assertEquals(questions.size(), prepared.size());
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < prepared.size(); i++) {
            assertTrue(ids.add(prepared.get(i).getId()));
            if (i > 0) {
                assertTrue(prepared.get(i - 1).getDifficulty() <= prepared.get(i).getDifficulty());
            }
        }
    }
}
