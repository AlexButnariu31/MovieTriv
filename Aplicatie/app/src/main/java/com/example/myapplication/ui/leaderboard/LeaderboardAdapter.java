package com.example.myapplication.ui.leaderboard;

import android.content.Context;
import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ItemLeaderboardBinding;

import java.text.NumberFormat;
import java.util.Locale;

/**
 * Rândurile clasamentului: locul (primele trei cu medalii), numele, valoarea clasamentului și
 * un detaliu. Rândul utilizatorului curent are altă culoare și eticheta „(tu)”.
 */
public class LeaderboardAdapter extends ListAdapter<LeaderboardItem, LeaderboardAdapter.ViewHolder> {

    private static final String[] MEDALS = {"🥇", "🥈", "🥉"};

    private static final DiffUtil.ItemCallback<LeaderboardItem> DIFF =
            new DiffUtil.ItemCallback<LeaderboardItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull LeaderboardItem oldItem,
                                               @NonNull LeaderboardItem newItem) {
                    return oldItem.getUid().equals(newItem.getUid())
                            && oldItem.isCategory() == newItem.isCategory();
                }

                @Override
                public boolean areContentsTheSame(@NonNull LeaderboardItem oldItem,
                                                  @NonNull LeaderboardItem newItem) {
                    return oldItem.equals(newItem);
                }
            };

    public LeaderboardAdapter() {
        super(DIFF);
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemLeaderboardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        private final ItemLeaderboardBinding binding;

        ViewHolder(@NonNull ItemLeaderboardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull LeaderboardItem item) {
            Context context = binding.getRoot().getContext();
            Resources res = context.getResources();
            Locale locale = res.getConfiguration().getLocales().get(0);

            int position = item.getPosition();
            binding.textPosition.setText(position <= MEDALS.length
                    ? MEDALS[position - 1]
                    : String.valueOf(position));
            String name = item.isCurrentUser()
                    ? context.getString(R.string.leaderboard_you, item.getDisplayName())
                    : item.getDisplayName();
            binding.textName.setText(name);

            String value;
            String valueLabel;
            String detail;
            if (item.isCategory()) {
                value = String.format(locale, "%.1f", item.getAverage());
                valueLabel = context.getString(R.string.leaderboard_value_average);
                detail = res.getQuantityString(R.plurals.leaderboard_category_detail,
                        item.getQuestionCount(),
                        NumberFormat.getIntegerInstance(locale).format(item.getScore()),
                        item.getQuestionCount());
            } else {
                value = NumberFormat.getIntegerInstance(locale).format(item.getTotalScore());
                valueLabel = context.getString(R.string.leaderboard_value_total);
                detail = res.getQuantityString(R.plurals.leaderboard_games,
                        item.getGamesPlayed(), item.getGamesPlayed());
            }
            binding.textValue.setText(value);
            binding.textValueLabel.setText(valueLabel);
            binding.textDetail.setText(detail);

            binding.getRoot().setCardBackgroundColor(ContextCompat.getColor(context,
                    item.isCurrentUser()
                            ? R.color.md_theme_secondaryContainer
                            : R.color.md_theme_surfaceContainerHighest));
            // TalkBack citește rândul ca o singură propoziție
            binding.getRoot().setContentDescription(context.getString(
                    R.string.leaderboard_row_description, position, name, value, valueLabel, detail));
        }
    }
}
