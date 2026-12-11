package com.example.myapplication.ui.profile;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ItemHistoryBinding;
import com.example.myapplication.data.local.GameHistoryDao;
import com.example.myapplication.model.GameHistory;
import com.example.myapplication.ui.common.CategoryStyle;

import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

/**
 * Ultimele partide din profil (taskul 40): quiz-ul, data, răspunsurile corecte, punctajul
 * mediu și scorul. Rândurile vin din Room, deja filtrate după contul curent.
 */
public class HistoryAdapter extends ListAdapter<GameHistoryDao.GameWithQuiz, HistoryAdapter.ViewHolder> {

    private static final DiffUtil.ItemCallback<GameHistoryDao.GameWithQuiz> DIFF =
            new DiffUtil.ItemCallback<GameHistoryDao.GameWithQuiz>() {
                @Override
                public boolean areItemsTheSame(@NonNull GameHistoryDao.GameWithQuiz oldItem,
                                               @NonNull GameHistoryDao.GameWithQuiz newItem) {
                    return oldItem.game.getId() == newItem.game.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull GameHistoryDao.GameWithQuiz oldItem,
                                                  @NonNull GameHistoryDao.GameWithQuiz newItem) {
                    // o partidă salvată nu se mai modifică; titlul quiz-ului poate lipsi
                    return oldItem.game.getId() == newItem.game.getId()
                            && Objects.equals(oldItem.quizTitle, newItem.quizTitle)
                            && Objects.equals(oldItem.categoryIds, newItem.categoryIds);
                }
            };

    public HistoryAdapter() {
        super(DIFF);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemHistoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        private final ItemHistoryBinding binding;

        ViewHolder(@NonNull ItemHistoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull GameHistoryDao.GameWithQuiz row) {
            GameHistory game = row.game;
            Context context = binding.getRoot().getContext();
            Locale locale = context.getResources().getConfiguration().getLocales().get(0);
            CategoryStyle.bindEmoji(binding.textEmoji, row.getMainCategory());
            // quiz-ul a dispărut din fișier: rămâne măcar ID-ul lui
            binding.textQuiz.setText(row.quizTitle == null ? game.getQuizId() : row.quizTitle);
            binding.textDate.setText(DateFormat.getDateTimeInstance(DateFormat.MEDIUM,
                    DateFormat.SHORT, locale).format(new Date(game.getPlayedAt())));
            binding.textDetail.setText(context.getString(R.string.history_detail,
                    context.getString(R.string.history_correct, game.getCorrectCount(),
                            game.getQuestionCount()),
                    context.getString(R.string.history_average, game.getAverage())));
            binding.textScore.setText(NumberFormat.getIntegerInstance(locale).format(game.getScore()));
        }
    }
}
