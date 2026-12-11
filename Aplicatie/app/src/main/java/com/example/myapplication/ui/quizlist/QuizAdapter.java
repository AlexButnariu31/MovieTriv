package com.example.myapplication.ui.quizlist;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ItemQuizBinding;
import com.example.myapplication.model.Category;
import com.example.myapplication.model.Question;
import com.example.myapplication.model.Quiz;
import com.example.myapplication.ui.common.CategoryStyle;

import java.util.ArrayList;
import java.util.List;

/**
 * Rândurile listei de quiz-uri: titlul, descrierea, „10 întrebări · Mediu” și insigna cu
 * recordul personal („Nejucat” dacă nu există).
 *
 * <p>Click pe rând → {@link Listener#onQuizClick}. Long click → meniul contextual
 * res/menu/menu_quiz.xml (Detalii / Joacă / Clasamentul quiz-ului / Resetează istoricul local),
 * iar opțiunea aleasă ajunge la {@link Listener#onQuizMenuItem}.</p>
 */
public class QuizAdapter extends ListAdapter<QuizItem, QuizAdapter.ViewHolder> {

    public interface Listener {
        void onQuizClick(@NonNull QuizItem item);

        /** {@code menuItemId} este unul dintre ID-urile din menu_quiz.xml. */
        void onQuizMenuItem(@NonNull QuizItem item, @IdRes int menuItemId);
    }

    private static final DiffUtil.ItemCallback<QuizItem> DIFF =
            new DiffUtil.ItemCallback<QuizItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull QuizItem oldItem, @NonNull QuizItem newItem) {
                    return oldItem.getId().equals(newItem.getId());
                }

                @Override
                public boolean areContentsTheSame(@NonNull QuizItem oldItem,
                                                  @NonNull QuizItem newItem) {
                    return oldItem.equals(newItem);
                }
            };

    private final Listener listener;

    public QuizAdapter(@NonNull Listener listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemQuizBinding.inflate(LayoutInflater.from(parent.getContext()),
                parent, false), listener);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    /** Eticheta unei dificultăți de quiz (1 ușor, 2 mediu, 3 greu). */
    @StringRes
    public static int difficultyLabel(int difficulty) {
        switch (difficulty) {
            case Question.DIFFICULTY_EASY:
                return R.string.difficulty_easy;
            case Question.DIFFICULTY_HARD:
                return R.string.difficulty_hard;
            case Question.DIFFICULTY_MEDIUM:
            default:
                return R.string.difficulty_medium;
        }
    }

    /** „10 întrebări · Mediu”. */
    @NonNull
    public static String infoLine(@NonNull Context context, @NonNull Quiz quiz) {
        return context.getString(R.string.quiz_info,
                context.getResources().getQuantityString(R.plurals.question_count,
                        Quiz.QUESTION_COUNT, Quiz.QUESTION_COUNT),
                context.getString(difficultyLabel(quiz.getDifficulty())));
    }

    /** „Acțiune · Decenii”. */
    @NonNull
    public static String categoriesLine(@NonNull Context context, @NonNull List<Category> categories) {
        List<String> names = new ArrayList<>(categories.size());
        for (Category category : categories) {
            names.add(context.getString(category.getTitleRes()));
        }
        return String.join(context.getString(R.string.list_separator), names);
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        private final ItemQuizBinding binding;
        @Nullable
        private QuizItem item;

        ViewHolder(@NonNull ItemQuizBinding binding, @NonNull Listener listener) {
            super(binding.getRoot());
            this.binding = binding;
            binding.getRoot().setOnClickListener(v -> {
                if (item != null) {
                    listener.onQuizClick(item);
                }
            });
            // un view cu OnCreateContextMenuListener deschide meniul contextual la long click
            binding.getRoot().setOnCreateContextMenuListener((menu, view, menuInfo) -> {
                if (item == null) {
                    return;
                }
                new MenuInflater(view.getContext()).inflate(R.menu.menu_quiz, menu);
                menu.setHeaderTitle(item.getQuiz().getTitle());
                QuizItem clicked = item;
                for (int i = 0; i < menu.size(); i++) {
                    menu.getItem(i).setOnMenuItemClickListener(menuItem -> {
                        listener.onQuizMenuItem(clicked, menuItem.getItemId());
                        return true;
                    });
                }
            });
        }

        void bind(@NonNull QuizItem item) {
            this.item = item;
            Context context = binding.getRoot().getContext();
            Quiz quiz = item.getQuiz();
            CategoryStyle.bindEmoji(binding.textEmoji, item.getMainCategory());
            binding.textTitle.setText(quiz.getTitle());
            binding.textDescription.setText(quiz.getDescription());
            binding.textInfo.setText(infoLine(context, quiz));
            binding.textCategories.setVisibility(item.isShowCategories() ? View.VISIBLE : View.GONE);
            if (item.isShowCategories()) {
                binding.textCategories.setText(categoriesLine(context, item.getCategories()));
            }
            // insigna: recordul pe fundal colorat sau „Nejucat” pe fundal neutru
            Double best = item.getBestAverage();
            binding.textBadge.setText(best == null
                    ? context.getString(R.string.quiz_not_played)
                    : context.getString(R.string.quiz_record_badge, best));
            binding.textBadge.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(
                    context, best == null
                            ? R.color.md_theme_surfaceContainerHigh
                            : R.color.md_theme_secondaryContainer)));
            binding.textBadge.setTextColor(ContextCompat.getColor(context, best == null
                    ? R.color.md_theme_onSurfaceVariant
                    : R.color.md_theme_onSecondaryContainer));
        }
    }
}
