package com.example.myapplication.data.local;

import androidx.annotation.NonNull;
import androidx.room.Dao;
import androidx.room.Query;

import com.example.myapplication.model.Question;

import java.util.List;

/**
 * Întrebările unui quiz, în ordinea din joc. Întrebările se încarcă împreună cu quiz-urile, prin
 * {@link QuizDao#replaceAll}. Metodele se apelează doar de pe un fir secundar (Room interzice
 * firul principal).
 */
@Dao
public interface QuestionDao {

    /** Cele 10 întrebări ale quiz-ului, în ordinea pozițiilor (0–9). */
    @NonNull
    @Query("SELECT * FROM questions WHERE quizId = :quizId ORDER BY position")
    List<Question> getForQuiz(@NonNull String quizId);

    @Query("SELECT COUNT(*) FROM questions")
    int count();
}
