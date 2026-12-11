package com.example.myapplication.ui.quizlist;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.Category;

import java.util.List;

/**
 * Starea listei de quiz-uri a unei categorii: quiz-urile (din Room) cu recordul personal al
 * fiecăruia (vezi {@link QuizCollectionViewModel}). Pentru General, lista are toate quiz-urile,
 * fiecare cu categoriile lui.
 */
public class QuizListViewModel extends QuizCollectionViewModel {

    @Nullable
    private Category category;

    public QuizListViewModel(@NonNull Application application) {
        super(application);
    }

    /** Se apelează din fiecare {@code onCreate()}; doar primul apel pornește încărcarea. */
    public void init(@NonNull Category newCategory) {
        if (category != null) {
            return;
        }
        category = newCategory;
        showQuizzes(quizRepository.observeQuizzes(newCategory), newCategory.isAll());
    }

    /** Câte quiz-uri din listă au fost jucate (au un record), pentru antetul „· 3 jucate”. */
    public static int countPlayed(@NonNull List<QuizItem> items) {
        int played = 0;
        for (QuizItem item : items) {
            if (item.getBestAverage() != null) {
                played++;
            }
        }
        return played;
    }
}
