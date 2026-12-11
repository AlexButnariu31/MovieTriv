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
import com.example.myapplication.databinding.ItemCategoryHeaderBinding;
import com.example.myapplication.model.Category;

/**
 * Grila ecranului principal (taskul 20): titlurile de grup („Genuri”, „Colecții”), întinse pe
 * toată lățimea, și cardurile categoriilor. Click pe un card → {@link Listener#onCategoryClick},
 * care deschide lista de quiz-uri a categoriei.
 */
public class CategoryAdapter extends ListAdapter<CategoryItem, RecyclerView.ViewHolder> {

    public interface Listener {
        void onCategoryClick(@NonNull Category category);
    }

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_CATEGORY = 1;

    private static final DiffUtil.ItemCallback<CategoryItem> DIFF =
            new DiffUtil.ItemCallback<CategoryItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull CategoryItem oldItem,
                                               @NonNull CategoryItem newItem) {
                    return oldItem.isSameAs(newItem);
                }

                @Override
                public boolean areContentsTheSame(@NonNull CategoryItem oldItem,
                                                  @NonNull CategoryItem newItem) {
                    return oldItem.equals(newItem);
                }
            };

    private final Listener listener;

    public CategoryAdapter(@NonNull Listener listener) {
        super(DIFF);
        this.listener = listener;
    }

    /** Titlurile de grup ocupă un rând întreg al grilei. */
    public boolean isHeader(int position) {
        return position >= 0 && position < getItemCount() && getItem(position).isHeader();
    }

    @Override
    public int getItemViewType(int position) {
        return isHeader(position) ? TYPE_HEADER : TYPE_CATEGORY;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_HEADER) {
            return new HeaderHolder(ItemCategoryHeaderBinding.inflate(inflater, parent, false));
        }
        return new CategoryHolder(ItemCategoryBinding.inflate(inflater, parent, false), listener);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        CategoryItem item = getItem(position);
        if (holder instanceof HeaderHolder) {
            ((HeaderHolder) holder).bind(item);
        } else {
            ((CategoryHolder) holder).bind(item);
        }
    }

    static class HeaderHolder extends RecyclerView.ViewHolder {

        private final ItemCategoryHeaderBinding binding;

        HeaderHolder(@NonNull ItemCategoryHeaderBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(@NonNull CategoryItem item) {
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

        void bind(@NonNull CategoryItem item) {
            category = item.getCategory();
            if (category == null) {
                return;
            }
            Context context = binding.getRoot().getContext();
            Resources res = context.getResources();
            binding.textIcon.setText(category.getIcon());
            binding.textTitle.setText(category.getTitleRes());
            binding.textDescription.setText(category.getDescriptionRes());
            if (!item.isCountKnown()) {
                binding.textQuizCount.setText(R.string.loading);
            } else {
                String quizzes = res.getQuantityString(R.plurals.quiz_count, item.getQuizCount(),
                        item.getQuizCount());
                binding.textQuizCount.setText(context.getString(R.string.category_quiz_progress,
                        quizzes, res.getQuantityString(R.plurals.quiz_played_count,
                                item.getPlayedCount(), item.getPlayedCount())));
            }
        }
    }
}
