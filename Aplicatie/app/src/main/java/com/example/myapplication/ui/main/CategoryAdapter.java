package com.example.myapplication.ui.main;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.MenuInflater;
import android.view.ViewGroup;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ItemCategoryBinding;

/**
 * Cardurile din grila de categorii (taskul 20).
 *
 * <p>Click pe card → {@link Listener#onCategoryClick}. Long click → meniul contextual
 * res/menu/menu_category.xml (Detalii / Joacă / Resetează istoricul local), iar opțiunea aleasă
 * ajunge la {@link Listener#onCategoryMenuItem}.</p>
 */
public class CategoryAdapter extends ListAdapter<CategoryItem, CategoryAdapter.ViewHolder> {

    public interface Listener {
        void onCategoryClick(@NonNull CategoryItem item);

        /** {@code menuItemId} este unul dintre ID-urile din menu_category.xml. */
        void onCategoryMenuItem(@NonNull CategoryItem item, @IdRes int menuItemId);
    }

    private static final DiffUtil.ItemCallback<CategoryItem> DIFF =
            new DiffUtil.ItemCallback<CategoryItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull CategoryItem oldItem,
                                               @NonNull CategoryItem newItem) {
                    return oldItem.getCategory().equals(newItem.getCategory());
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

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemCategoryBinding binding = ItemCategoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new ViewHolder(binding, listener);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        holder.bind(getItem(position));
    }

    static class ViewHolder extends RecyclerView.ViewHolder {

        private final ItemCategoryBinding binding;
        @Nullable
        private CategoryItem item;

        ViewHolder(@NonNull ItemCategoryBinding binding, @NonNull Listener listener) {
            super(binding.getRoot());
            this.binding = binding;
            binding.getRoot().setOnClickListener(v -> {
                if (item != null) {
                    listener.onCategoryClick(item);
                }
            });
            // un view cu OnCreateContextMenuListener deschide meniul contextual la long click
            binding.getRoot().setOnCreateContextMenuListener((menu, view, menuInfo) -> {
                if (item == null) {
                    return;
                }
                new MenuInflater(view.getContext()).inflate(R.menu.menu_category, menu);
                menu.setHeaderTitle(item.getCategory().getTitleRes());
                CategoryItem clicked = item;
                for (int i = 0; i < menu.size(); i++) {
                    menu.getItem(i).setOnMenuItemClickListener(menuItem -> {
                        listener.onCategoryMenuItem(clicked, menuItem.getItemId());
                        return true;
                    });
                }
            });
        }

        void bind(@NonNull CategoryItem item) {
            this.item = item;
            Context context = binding.getRoot().getContext();
            binding.textIcon.setText(item.getCategory().getIcon());
            binding.textTitle.setText(item.getCategory().getTitleRes());
            binding.textQuestionCount.setText(item.isCountKnown()
                    ? context.getResources().getQuantityString(R.plurals.question_count,
                    item.getQuestionCount(), item.getQuestionCount())
                    : context.getString(R.string.loading));
            Double best = item.getBestAverage();
            binding.textBest.setText(best == null
                    ? context.getString(R.string.category_not_played)
                    : context.getString(R.string.category_best_average, best));
        }
    }
}
