package com.example.myapplication.data.repository;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ScoreRepositoryTest {

    @Test
    public void firstGameInACategoryIsARecord() {
        assertTrue(ScoreRepository.isNewRecord(null, 101.5));
    }

    @Test
    public void onlyAHigherAverageIsANewRecord() {
        assertTrue(ScoreRepository.isNewRecord(150.0, 150.1));
        assertFalse(ScoreRepository.isNewRecord(150.0, 150.0));
        assertFalse(ScoreRepository.isNewRecord(150.0, 120.0));
    }
}
