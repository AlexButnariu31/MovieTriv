package com.example.myapplication.util;

/**
 * Formula de scor (secțiunea 6.5 din plan), separată de interfață ca să poată fi testată unitar.
 *
 * <ul>
 *   <li>răspuns corect: {@code 100 + round(75 × timpRămas / timpTotal)}, adică între 100 și 175;</li>
 *   <li>răspuns greșit sau timp expirat: 0 puncte;</li>
 *   <li>scorul partidei este suma punctelor, deci cel mult {@code 175 × N}.</li>
 * </ul>
 */
public final class ScoreCalculator {

    public static final int BASE_POINTS = 100;
    public static final int MAX_TIME_BONUS = 75;
    public static final int MAX_POINTS_PER_QUESTION = BASE_POINTS + MAX_TIME_BONUS;

    private ScoreCalculator() {
    }

    /**
     * Punctele pentru o întrebare.
     *
     * @param correct    dacă răspunsul ales este cel corect
     * @param timeLeftMs timpul rămas în momentul răspunsului (valorile din afara intervalului
     *                   [0, totalMs] sunt aduse la capete)
     * @param totalMs    timpul total pe întrebare, pozitiv
     */
    public static int pointsFor(boolean correct, long timeLeftMs, long totalMs) {
        if (totalMs <= 0) {
            throw new IllegalArgumentException("Timpul pe întrebare trebuie să fie pozitiv: " + totalMs);
        }
        if (!correct) {
            return 0;
        }
        long left = Math.max(0, Math.min(timeLeftMs, totalMs));
        return BASE_POINTS + (int) Math.round(MAX_TIME_BONUS * (double) left / totalMs);
    }

    /** Scorul maxim posibil pentru o partidă cu {@code questionCount} întrebări. */
    public static int maxScore(int questionCount) {
        return MAX_POINTS_PER_QUESTION * Math.max(0, questionCount);
    }

    /** Punctajul mediu pe întrebare (scor ÷ N), după care se compară recordurile pe categorie. */
    public static double average(int score, int questionCount) {
        return questionCount <= 0 ? 0 : (double) score / questionCount;
    }
}
