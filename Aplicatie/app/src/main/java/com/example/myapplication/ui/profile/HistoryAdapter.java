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
import com.example.myapplication.model.Category;
import com.example.myapplication.model.GameHistory;

import java.text.DateFormat;
import java.text.NumberFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Ultimele partide din profil (taskul 40): categoria, data, răspunsurile corecte, punctajul
 * mediu și scorul. Rândurile vin din Room, deja filtrate după contul curent.
 */
public class HistoryAdapter extends ListAdapter<GameHistory, HistoryAdapter.ViewHolder> {

    private static final DiffUtil.ItemCallback<GameHistory> DIFF =
            new DiffUtil.ItemCallback<GameHistory>() {
                @Override
                public boolean areItemsTheSame(@NonNull GameHistory oldItem,
                                               @NonNull GameHistory newItem) {
                    return oldItem.getId() == newItem.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull GameHistory oldItem,
                                                  @NonNull GameHistory newItem) {
                    // o partidă salvată nu se mai modifică
                    return oldItem.getId() == newItem.getId();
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

        void bind(@NonNull GameHistory game) {
            Context context = binding.getRoot().getContext();
            Locale locale = context.getResources().getConfiguration().getLocales().get(0);
            Category category = Category.findById(game.getCategoryId());
            binding.textIcon.setText(category == null ? "🎬" : category.getIcon());
            binding.textCategory.setText(category == null
                    ? game.getCategoryId()
                    : context.getString(category.getTitleRes()));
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
