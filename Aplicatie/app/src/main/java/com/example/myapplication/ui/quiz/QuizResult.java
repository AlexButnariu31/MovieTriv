package com.example.myapplication.ui.quiz;

import androidx.annotation.NonNull;

/** Rezultatul unei partide terminate, trimis către ResultActivity. */
public final class QuizResult {

    @NonNull
    private final String quizId;
    private final int questionCount;
    private final int correctCount;
    private final int score;

    public QuizResult(@NonNull String quizId, int questionCount, int correctCount, int score) {
        this.quizId = quizId;
        this.questionCount = questionCount;
        this.correctCount = correctCount;
        this.score = score;
    }

    @NonNull
    public String getQuizId() {
        return quizId;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    public int getScore() {
        return score;
    }
}
