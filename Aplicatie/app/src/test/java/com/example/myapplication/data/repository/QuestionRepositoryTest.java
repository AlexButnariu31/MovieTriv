package com.example.myapplication.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class QuestionRepositoryTest {

    @Test
    public void quizHasBetweenTenAndThirtyQuestions() {
        assertFalse(QuestionRepository.isValidQuestionCount(9));
        assertTrue(QuestionRepository.isValidQuestionCount(10));
        assertTrue(QuestionRepository.isValidQuestionCount(25));
        assertTrue(QuestionRepository.isValidQuestionCount(30));
        assertFalse(QuestionRepository.isValidQuestionCount(31));
    }

    @Test
    public void sliderMaximumIsAMultipleOfFiveUpToThirty() {
        assertEquals(30, QuestionRepository.maxQuestionCount(90));
        assertEquals(30, QuestionRepository.maxQuestionCount(30));
        assertEquals(25, QuestionRepository.maxQuestionCount(29));
        assertEquals(10, QuestionRepository.maxQuestionCount(14));
        assertEquals(10, QuestionRepository.maxQuestionCount(10));
        assertEquals(0, QuestionRepository.maxQuestionCount(9));
        assertEquals(0, QuestionRepository.maxQuestionCount(0));
    }

    @Test
    public void lastUsedCountIsMovedToAValidSliderPosition() {
        assertEquals(20, QuestionRepository.clampQuestionCount(20, 90));
        assertEquals(10, QuestionRepository.clampQuestionCount(3, 90));
        assertEquals(30, QuestionRepository.clampQuestionCount(50, 90));
        assertEquals(15, QuestionRepository.clampQuestionCount(17, 90));
        assertEquals(20, QuestionRepository.clampQuestionCount(30, 24));
        assertEquals(0, QuestionRepository.clampQuestionCount(20, 5));
    }
}
