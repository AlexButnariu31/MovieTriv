package com.example.myapplication.ui.quiz;

import androidx.annotation.NonNull;

import com.example.myapplication.model.Question;

/**
 * Ce afișează ecranul de joc la un moment dat (fără temporizator, care are LiveData-ul lui,
 * actualizat de 10 ori pe secundă). Obiect imutabil: fiecare schimbare produce o stare nouă.
 */
public final class QuizState {

    /** Nicio variantă aleasă (întrebare activă sau timp expirat). */
    public static final int NO_SELECTION = -1;

    @NonNull
    private final Question question;
    private final int index;
    private final int total;
    private final int score;
    private final int correctCount;
    private final int selectedIndex;
    private final boolean revealed;
    private final boolean timedOut;
    private final int lastPoints;
    private final boolean skipped;
    private final boolean skipAvailable;

    QuizState(@NonNull Question question, int index, int total, int score, int correctCount,
              int selectedIndex, boolean revealed, boolean timedOut, int lastPoints,
              boolean skipped, boolean skipAvailable) {
        this.question = question;
        this.index = index;
        this.total = total;
        this.score = score;
        this.correctCount = correctCount;
        this.selectedIndex = selectedIndex;
        this.revealed = revealed;
        this.timedOut = timedOut;
        this.lastPoints = lastPoints;
        this.skipped = skipped;
        this.skipAvailable = skipAvailable;
    }

    @NonNull
    public Question getQuestion() {
        return question;
    }

    /** Poziția întrebării curente, de la 0. */
    public int getIndex() {
        return index;
    }

    public int getTotal() {
        return total;
    }

    public int getScore() {
        return score;
    }

    public int getCorrectCount() {
        return correctCount;
    }

    /** Varianta aleasă sau {@link #NO_SELECTION}. */
    public int getSelectedIndex() {
        return selectedIndex;
    }

    /** Răspunsul a fost dat (sau timpul a expirat) și se arată varianta corectă. */
    public boolean isRevealed() {
        return revealed;
    }

    public boolean isTimedOut() {
        return timedOut;
    }

    /** Punctele primite la ultima întrebare (după afișarea răspunsului). */
    public int getLastPoints() {
        return lastPoints;
    }

    /** Jucătorul a sărit peste întrebare (scuturând telefonul). */
    public boolean isSkipped() {
        return skipped;
    }

    /** Jucătorul mai poate sări peste o întrebare în partida aceasta. */
    public boolean isSkipAvailable() {
        return skipAvailable;
    }

    public boolean isAnsweredCorrectly() {
        return revealed && question.isCorrect(selectedIndex);
    }
}
