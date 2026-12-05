package com.example.myapplication.data.repository;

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
}
