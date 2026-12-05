package com.example.myapplication.ui.main;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.fragment.app.FragmentManager;

import com.example.myapplication.MovieTriviaApp;
import com.example.myapplication.R;
import com.example.myapplication.data.local.GamePreferences;
import com.example.myapplication.data.repository.QuestionRepository;
import com.example.myapplication.databinding.BottomSheetStartQuizBinding;
import com.example.myapplication.model.Category;
import com.example.myapplication.ui.quiz.QuizActivity;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

/**
 * BottomSheet-ul de start al unui quiz (taskul 22): descrierea categoriei, câte întrebări are,
 * Slider-ul „Număr de întrebări” (10–30, din 5 în 5) și butonul „Începe”.
 *
 * <p>Slider-ul pornește de la ultima valoare folosită (SharedPreferences, prin
 * {@link GamePreferences}); „Începe” o salvează și deschide {@link QuizActivity} cu ID-ul
 * categoriei și numărul de întrebări în Intent extras. Fiind un DialogFragment, BottomSheet-ul
 * rămâne deschis după rotirea ecranului.</p>
 */
public class StartQuizBottomSheet extends BottomSheetDialogFragment {

    public static final String TAG = "StartQuizBottomSheet";

    private static final String ARG_CATEGORY_ID = "category_id";
    private static final String ARG_AVAILABLE = "available";

    private BottomSheetStartQuizBinding binding;
    private GamePreferences preferences;

    /** Afișează BottomSheet-ul, dacă nu este deja deschis (de exemplu, la două click-uri rapide). */
    public static void show(@NonNull FragmentManager fragmentManager, @NonNull Category category,
                            int availableQuestions) {
        if (fragmentManager.findFragmentByTag(TAG) != null || fragmentManager.isStateSaved()) {
            return;
        }
        Bundle args = new Bundle();
        args.putString(ARG_CATEGORY_ID, category.getId());
        args.putInt(ARG_AVAILABLE, availableQuestions);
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
        Bundle args = requireArguments();
        Category category = Category.findById(args.getString(ARG_CATEGORY_ID));
        if (category == null) {
            dismiss();
            return;
        }
        int available = args.getInt(ARG_AVAILABLE);
        preferences = MovieTriviaApp.from(requireContext()).getGamePreferences();

        binding.textIcon.setText(category.getIcon());
        binding.textTitle.setText(category.getTitleRes());
        binding.textDescription.setText(category.getDescriptionRes());
        binding.textAvailable.setText(getString(R.string.start_available, available));
        int seconds = preferences.getSecondsPerQuestion();
        binding.textTime.setText(getResources().getQuantityString(R.plurals.start_time_per_question,
                seconds, seconds, getString(difficultyLabel(preferences.getDifficulty()))));

        int max = QuestionRepository.maxQuestionCount(available);
        if (max == 0) {
            // prea puține întrebări: nu se poate juca (nu se întâmplă cu baza actuală)
            binding.slider.setVisibility(View.GONE);
            binding.textQuestionCount.setText(getString(R.string.not_enough_questions,
                    QuestionRepository.MIN_QUESTIONS));
            binding.buttonStart.setEnabled(false);
            return;
        }
        if (max == QuestionRepository.MIN_QUESTIONS) {
            // un Slider are nevoie de valueTo > valueFrom; cu o singură valoare posibilă îl ascundem
            binding.slider.setVisibility(View.GONE);
        } else {
            binding.slider.setValueFrom(QuestionRepository.MIN_QUESTIONS);
            binding.slider.setValueTo(max);
            binding.slider.setStepSize(QuestionRepository.QUESTIONS_STEP);
            binding.slider.setValue(QuestionRepository.clampQuestionCount(
                    preferences.getQuestionCount(), available));
            binding.slider.setLabelFormatter(value -> String.valueOf(Math.round(value)));
            binding.slider.addOnChangeListener((slider, value, fromUser) -> updateCountLabel());
        }
        updateCountLabel();
        binding.buttonStart.setOnClickListener(v -> {
            int count = selectedCount();
            preferences.setQuestionCount(count);
            QuizActivity.start(requireContext(), category.getId(), count);
            dismiss();
        });
    }

    @Override
    public void onViewStateRestored(@Nullable Bundle savedInstanceState) {
        super.onViewStateRestored(savedInstanceState);
        // după rotire, Slider-ul își recapătă singur valoarea; eticheta trebuie actualizată
        if (binding != null && binding.buttonStart.isEnabled()) {
            updateCountLabel();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    private int selectedCount() {
        if (binding.slider.getVisibility() != View.VISIBLE) {
            return QuestionRepository.MIN_QUESTIONS;
        }
        return Math.round(binding.slider.getValue());
    }

    private void updateCountLabel() {
        binding.textQuestionCount.setText(getString(R.string.start_question_count, selectedCount()));
    }

    @StringRes
    static int difficultyLabel(@NonNull String difficulty) {
        switch (difficulty) {
            case GamePreferences.DIFFICULTY_EASY:
                return R.string.difficulty_easy;
            case GamePreferences.DIFFICULTY_HARD:
                return R.string.difficulty_hard;
            case GamePreferences.DIFFICULTY_MEDIUM:
            default:
                return R.string.difficulty_medium;
        }
    }
}
