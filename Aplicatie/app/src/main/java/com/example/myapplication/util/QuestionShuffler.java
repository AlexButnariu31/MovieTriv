package com.example.myapplication.util;

import androidx.annotation.NonNull;

import com.example.myapplication.model.Question;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * Pregătește întrebările unei partide: amestecă variantele fiecărei întrebări (ca răspunsul
 * corect să nu fie mereu pe aceeași poziție) și le ordonează de la ușor la greu.
 *
 * <p>Primește un {@link Random}, ca testele să poată folosi o sămânță fixă.</p>
 */
public final class QuestionShuffler {

    private QuestionShuffler() {
    }

    /**
     * Întrebările partidei, cu variantele amestecate, ordonate după dificultate. În cadrul
     * aceleiași dificultăți ordinea rămâne aleatorie (sortarea este stabilă).
     */
    @NonNull
    public static List<Question> prepare(@NonNull List<Question> questions, @NonNull Random random) {
        List<Question> result = new ArrayList<>(questions.size());
        for (Question question : questions) {
            result.add(shuffleOptions(question, random));
        }
        Collections.shuffle(result, random);
        result.sort(Comparator.comparingInt(Question::getDifficulty));
        return result;
    }

    /**
     * O copie a întrebării cu variantele în altă ordine; indexul răspunsului corect se
     * recalculează, iar ID-ul rămâne același. Întrebarea primită nu se modifică.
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
        Question copy = Question.of(question.getText(), options, correctIndex, question.getGenre(),
                question.getYear(), question.getActor(), question.getDifficulty(),
                question.getSource());
        copy.setId(question.getId());
        return copy;
    }
}
