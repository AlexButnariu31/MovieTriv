package com.example.myapplication.ui.leaderboard;

import android.content.Context;
import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ItemPopularQuizBinding;
import com.example.myapplication.ui.common.CategoryStyle;

import java.text.NumberFormat;

/** Cele mai populare quiz-uri din Statistici; click pe unul îi deschide clasamentul. */
public class PopularQuizAdapter
        extends ListAdapter<PopularQuiz, PopularQuizAdapter.ViewHolder> {

    public interface Listener {
        void onPopularQuizClick(@NonNull PopularQuiz quiz);
    }

    private static final DiffUtil.ItemCallback<PopularQuiz> DIFF =
            new DiffUtil.ItemCallback<PopularQuiz>() {
                @Override
                public boolean areItemsTheSame(@NonNull PopularQuiz oldItem,
                                               @NonNull PopularQuiz newItem) {
                    return oldItem.getQuizId().equals(newItem.getQuizId());
                }

                @Override
                public boolean areContentsTheSame(@NonNull PopularQuiz oldItem,
                                                  @NonNull PopularQuiz newItem) {
                    return oldItem.equals(newItem);
                }
            };

    private final Listener listener;

    public PopularQuizAdapter(@NonNull Listener listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemPopularQuizBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PopularQuiz quiz = getItem(position);
        holder.bind(quiz);
        holder.itemView.setOnClickListener(v -> listener.onPopularQuizClick(quiz));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        private final ItemPopularQuizBinding binding;

        ViewHolder(@NonNull ItemPopularQuizBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull PopularQuiz quiz) {
            Context context = binding.getRoot().getContext();
            Resources res = context.getResources();

            String name = quiz.isBestCurrentUser()
                    ? context.getString(R.string.leaderboard_you, quiz.getBestName())
                    : quiz.getBestName();
            String score = NumberFormat.getIntegerInstance(
                    res.getConfiguration().getLocales().get(0)).format(quiz.getBestScore());
            String players = res.getQuantityString(R.plurals.stats_popular_players,
                    quiz.getPlayerCount(), quiz.getPlayerCount());

            CategoryStyle.bindEmoji(binding.textEmoji, quiz.getMainCategory());
            binding.textTitle.setText(quiz.getTitle());
            binding.textPlayers.setText(players);
            binding.textBestName.setText(context.getString(R.string.stats_popular_best, name));
            binding.textBestScore.setText(score);
            // TalkBack citește cardul ca o singură propoziție
            binding.getRoot().setContentDescription(context.getString(
                    R.string.stats_popular_row_description, quiz.getTitle(), players, score, name));
        }
    }
}
