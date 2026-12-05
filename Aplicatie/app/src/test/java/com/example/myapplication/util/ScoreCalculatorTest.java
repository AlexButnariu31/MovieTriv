package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ScoreCalculatorTest {

    private static final long TOTAL = 15_000;

    @Test
    public void correctAnswerGivesBetween100And175Points() {
        assertEquals(175, ScoreCalculator.pointsFor(true, TOTAL, TOTAL));
        assertEquals(100, ScoreCalculator.pointsFor(true, 0, TOTAL));
        // 75 × 0,5 = 37,5 → se rotunjește la 38
        assertEquals(138, ScoreCalculator.pointsFor(true, TOTAL / 2, TOTAL));
        // 75 × 10 / 15 = 50
        assertEquals(150, ScoreCalculator.pointsFor(true, 10_000, TOTAL));
    }

    @Test
    public void wrongAnswerGivesNoPoints() {
        assertEquals(0, ScoreCalculator.pointsFor(false, TOTAL, TOTAL));
        assertEquals(0, ScoreCalculator.pointsFor(false, 0, TOTAL));
    }

    @Test
    public void timeOutsideTheIntervalIsClamped() {
        assertEquals(100, ScoreCalculator.pointsFor(true, -500, TOTAL));
        assertEquals(175, ScoreCalculator.pointsFor(true, TOTAL + 500, TOTAL));
    }

    @Test(expected = IllegalArgumentException.class)
    public void totalTimeMustBePositive() {
        ScoreCalculator.pointsFor(true, 0, 0);
    }

    @Test
    public void maxScoreIs175PerQuestion() {
        assertEquals(1750, ScoreCalculator.maxScore(10));
        assertEquals(5250, ScoreCalculator.maxScore(30));
        assertEquals(0, ScoreCalculator.maxScore(0));
    }

    @Test
    public void averageIsScoreDividedByQuestionCount() {
        assertEquals(120.5, ScoreCalculator.average(2410, 20), 1e-9);
        assertEquals(0, ScoreCalculator.average(500, 0), 1e-9);
    }
}
