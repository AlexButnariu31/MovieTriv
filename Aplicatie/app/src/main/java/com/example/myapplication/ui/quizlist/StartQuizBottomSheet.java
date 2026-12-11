package com.example.myapplication.ui.quizlist;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.FragmentManager;

import com.example.myapplication.MovieTriviaApp;
import com.example.myapplication.R;
import com.example.myapplication.databinding.BottomSheetStartQuizBinding;
import com.example.myapplication.model.QuizWithCategories;
import com.example.myapplication.ui.common.CategoryStyle;
import com.example.myapplication.ui.quiz.QuizActivity;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.firebase.auth.FirebaseUser;

/**
 * BottomSheet-ul de start al unui quiz (taskul 22): titlul și descrierea quiz-ului, categoriile
 * lui, „10 întrebări · Mediu”, timpul pe întrebare (din Setări), recordul personal și butonul
 * „Începe”, care deschide {@link QuizActivity} cu ID-ul quiz-ului în Intent extras.
 *
 * <p>Quiz-ul și recordul vin ca LiveData din Room. Fiind un DialogFragment, BottomSheet-ul
 * rămâne deschis după rotirea ecranului.</p>
 */
public class StartQuizBottomSheet extends BottomSheetDialogFragment {

    public static final String TAG = "StartQuizBottomSheet";

    private static final String ARG_QUIZ_ID = "quiz_id";

    private BottomSheetStartQuizBinding binding;

    /** Afișează BottomSheet-ul, dacă nu este deja deschis (de exemplu, la două click-uri rapide). */
    public static void showFor(@NonNull FragmentManager fragmentManager, @NonNull String quizId) {
        if (fragmentManager.findFragmentByTag(TAG) != null || fragmentManager.isStateSaved()) {
            return;
        }
        Bundle args = new Bundle();
        args.putString(ARG_QUIZ_ID, quizId);
        StartQuizBottomSheet sheet = new StartQuizBottomSheet();
        sheet.setArguments(args);
        sheet.show(fragmentManager, TAG);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        BottomSheetDialog dialog = (BottomSheetDialog) super.onCreateDialog(savedInstanceState);
        // deschis complet din prima, ca butonul „Începe” să fie vizibil și în peisaj
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        dialog.getBehavior().setSkipCollapsed(true);
        return dialog;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetStartQuizBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        String quizId = requireArguments().getString(ARG_QUIZ_ID);
        if (quizId == null) {
            dismiss();
            return;
        }
        MovieTriviaApp app = MovieTriviaApp.from(requireContext());

        int seconds = app.getGamePreferences().getSecondsPerQuestion();
        binding.textTime.setText(getResources().getQuantityString(
                R.plurals.start_time_per_question, seconds, seconds));
        binding.buttonStart.setEnabled(false);
        binding.buttonStart.setOnClickListener(v -> {
            QuizActivity.start(requireContext(), quizId);
            dismiss();
        });

        app.getQuizRepository().observeQuiz(quizId).observe(getViewLifecycleOwner(), this::showQuiz);
        FirebaseUser user = app.getAuthRepository().getCurrentUser();
        if (user == null) {
            showRecord(null);
        } else {
            app.getScoreRepository().observeBestAverage(user.getUid(), quizId)
                    .observe(getViewLifecycleOwner(), this::showRecord);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private void showQuiz(@Nullable QuizWithCategories quiz) {
        if (quiz == null) {
            // quiz-ul nu (mai) există, de exemplu după o actualizare a fișierului de quiz-uri
            dismiss();
            return;
        }
        CategoryStyle.bindEmoji(binding.textEmoji, quiz.getMainCategory());
        binding.textTitle.setText(quiz.quiz.getTitle());
        binding.textDescription.setText(quiz.quiz.getDescription());
        binding.textCategories.setText(QuizAdapter.categoriesLine(requireContext(),
                quiz.getCategories()));
        binding.textInfo.setText(QuizAdapter.infoLine(requireContext(), quiz.quiz));
        binding.buttonStart.setEnabled(true);
    }

    private void showRecord(@Nullable Double best) {
        binding.textRecord.setText(best == null
                ? getString(R.string.start_record_none)
                : getString(R.string.start_record, best));
    }
}
