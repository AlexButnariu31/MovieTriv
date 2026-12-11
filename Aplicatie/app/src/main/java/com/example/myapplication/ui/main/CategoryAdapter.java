package com.example.myapplication.ui.main;

import android.content.Context;
import android.content.res.Resources;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ItemCategoryBinding;
import com.example.myapplication.databinding.ItemHomeHeaderBinding;
import com.example.myapplication.databinding.ItemHomeStatsBinding;
import com.example.myapplication.model.Category;
import com.example.myapplication.ui.common.CategoryStyle;
import com.example.myapplication.ui.common.PlayerStatsBinder;

/**
 * Grila ecranului principal, cu trei tipuri de rânduri ({@link HomeItem}): cardul „Statistici”
 * și titlurile de grup („Genuri”, „Colecții”), întinse pe toată lățimea, și cardurile
 * categoriilor, câte două pe rând.
 *
 * <p>Click pe un card de categorie → {@link Listener#onCategoryClick}, care deschide lista ei
 * de quiz-uri; „Vezi statisticile” → {@link Listener#onStatsClick}.</p>
 */
public class CategoryAdapter extends ListAdapter<HomeItem, RecyclerView.ViewHolder> {

    public interface Listener {
        void onCategoryClick(@NonNull Category category);

        void onStatsClick();
    }

    private static final int TYPE_STATS = 0;
    private static final int TYPE_HEADER = 1;
    private static final int TYPE_CATEGORY = 2;

    private static final DiffUtil.ItemCallback<HomeItem> DIFF =
            new DiffUtil.ItemCallback<HomeItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull HomeItem oldItem, @NonNull HomeItem newItem) {
                    return oldItem.isSameAs(newItem);
                }

                @Override
                public boolean areContentsTheSame(@NonNull HomeItem oldItem,
                                                  @NonNull HomeItem newItem) {
                    return oldItem.equals(newItem);
                }
            };

    private final Listener listener;

    public CategoryAdapter(@NonNull Listener listener) {
        super(DIFF);
        this.listener = listener;
    }

    /** Cardul „Statistici” și titlurile de grup ocupă un rând întreg al grilei. */
    public boolean isFullWidth(int position) {
        return position >= 0 && position < getItemCount()
                && !(getItem(position) instanceof HomeItem.CategoryCard);
    }

    @Override
    public int getItemViewType(int position) {
        HomeItem item = getItem(position);
        if (item instanceof HomeItem.Stats) {
            return TYPE_STATS;
        }
        return item instanceof HomeItem.Header ? TYPE_HEADER : TYPE_CATEGORY;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_STATS) {
            return new StatsHolder(ItemHomeStatsBinding.inflate(inflater, parent, false), listener);
        }
        if (viewType == TYPE_HEADER) {
            return new HeaderHolder(ItemHomeHeaderBinding.inflate(inflater, parent, false));
        }
        return new CategoryHolder(ItemCategoryBinding.inflate(inflater, parent, false), listener);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        HomeItem item = getItem(position);
        if (holder instanceof StatsHolder) {
            ((StatsHolder) holder).bind((HomeItem.Stats) item);
        } else if (holder instanceof HeaderHolder) {
            ((HeaderHolder) holder).bind((HomeItem.Header) item);
        } else {
            ((CategoryHolder) holder).bind((HomeItem.CategoryCard) item);
        }
    }

    static class StatsHolder extends RecyclerView.ViewHolder {

        private final ItemHomeStatsBinding binding;

        StatsHolder(@NonNull ItemHomeStatsBinding binding, @NonNull Listener listener) {
            super(binding.getRoot());
            this.binding = binding;
            binding.buttonViewStats.setOnClickListener(v -> listener.onStatsClick());
        }

        void bind(@NonNull HomeItem.Stats item) {
            PlayerStatsBinder.bind(binding.stats, item.getStats(), false);
        }
    }

    static class HeaderHolder extends RecyclerView.ViewHolder {

        private final ItemHomeHeaderBinding binding;

        HeaderHolder(@NonNull ItemHomeHeaderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull HomeItem.Header item) {
            binding.textHeader.setText(item.getGroup() == Category.Group.GENRE
                    ? R.string.category_group_genres
                    : R.string.category_group_collections);
        }
    }

    static class CategoryHolder extends RecyclerView.ViewHolder {

        private final ItemCategoryBinding binding;
        @Nullable
        private Category category;

        CategoryHolder(@NonNull ItemCategoryBinding binding, @NonNull Listener listener) {
            super(binding.getRoot());
            this.binding = binding;
            binding.getRoot().setOnClickListener(v -> {
                if (category != null) {
                    listener.onCategoryClick(category);
                }
            });
        }

        void bind(@NonNull HomeItem.CategoryCard item) {
            category = item.getCategory();
            Context context = binding.getRoot().getContext();
            Resources res = context.getResources();
            CategoryStyle.bindEmoji(binding.textEmoji, category);
            binding.textTitle.setText(category.getTitleRes());
            binding.textDescription.setText(category.getDescriptionRes());
            binding.textQuizCount.setText(item.isCountKnown()
                    ? res.getQuantityString(R.plurals.quiz_count, item.getQuizCount(),
                    item.getQuizCount())
                    : context.getString(R.string.loading));
            binding.textPlayedCount.setText(res.getQuantityString(R.plurals.quiz_played_count,
                    item.getPlayedCount(), item.getPlayedCount()));
        }
    }
}
