package com.example.myapplication.ui.common;

import android.content.res.ColorStateList;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.ViewCompat;

import com.example.myapplication.model.Category;

/**
 * Aspectul unei categorii în liste și carduri: emoji-ul ei pe un cerc în culoarea de accent.
 * Cercul este aproape transparent, ca emoji-ul, care are culorile lui, să se vadă bine.
 *
 * <p>TextView-ul primește cercul și mărimea din stilul {@code Widget.MovieTrivia.CategoryEmoji};
 * aici se pun doar emoji-ul și culoarea.</p>
 */
public final class CategoryStyle {

    /** Opacitatea cercului, din 255. */
    private static final int CIRCLE_ALPHA = 64;

    private CategoryStyle() {
    }

    /** Pune emoji-ul categoriei pe cercul colorat al TextView-ului. */
    public static void bindEmoji(@NonNull TextView view, @NonNull Category category) {
        view.setText(category.getEmoji());
        int accent = ContextCompat.getColor(view.getContext(), category.getColorRes());
        ViewCompat.setBackgroundTintList(view, ColorStateList.valueOf(
                ColorUtils.setAlphaComponent(accent, CIRCLE_ALPHA)));
    }
}
