package com.example.myapplication.util;

import androidx.annotation.NonNull;

import com.example.myapplication.model.Question;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Pregătește întrebările unei partide. Ordinea întrebărilor este cea fixă a quiz-ului și nu se
 * schimbă; se amestecă doar variantele fiecărei întrebări, ca un record să vină din cunoașterea
 * răspunsurilor, nu din memorarea literelor.
 *
 * <p>Primește un {@link Random}, ca testele să poată folosi o sămânță fixă.</p>
 */
public final class QuestionShuffler {

    private QuestionShuffler() {
    }

    /** Întrebările partidei, în aceeași ordine, fiecare cu variantele amestecate. */
    @NonNull
    public static List<Question> prepare(@NonNull List<Question> questions, @NonNull Random random) {
        List<Question> result = new ArrayList<>(questions.size());
        for (Question question : questions) {
            result.add(shuffleOptions(question, random));
        }
        return result;
    }

    /**
     * O copie a întrebării cu variantele în altă ordine; indexul răspunsului corect se
     * recalculează, iar ID-ul, quiz-ul și poziția rămân aceleași. Întrebarea primită nu se
     * modifică.
     */
    @NonNull
    public static Question shuffleOptions(@NonNull Question question, @NonNull Random random) {
        List<Integer> order = new ArrayList<>(Arrays.asList(0, 1, 2, 3));
        Collections.shuffle(order, random);
        List<String> original = question.getOptions();
        List<String> options = new ArrayList<>(Question.OPTION_COUNT);
        int correctIndex = -1;
        for (int position = 0; position < Question.OPTION_COUNT; position++) {
            int from = order.get(position);
            options.add(original.get(from));
            if (from == question.getCorrectIndex()) {
                correctIndex = position;
            }
        }
        Question copy = Question.of(question.getQuizId(), question.getPosition(), question.getText(),
                options, correctIndex, question.getDifficulty(), question.getSource());
        copy.setId(question.getId());
        return copy;
    }
}
