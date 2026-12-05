package com.example.myapplication.ui.main;

import androidx.annotation.NonNull;

import com.example.myapplication.model.Category;

/** Filtrul din ChipGroup-ul ecranului principal: Toate / Gen / Decenii / Actori. */
public enum CategoryFilter {
    ALL,
    GENRE,
    DECADE,
    ACTORS;

    public boolean matches(@NonNull Category category) {
        switch (this) {
            case GENRE:
                return category.getType() == Category.Type.GENRE;
            case DECADE:
                return category.getType() == Category.Type.DECADE;
            case ACTORS:
                return category.getType() == Category.Type.ACTORS;
            case ALL:
            default:
                return true;
        }
    }
}
