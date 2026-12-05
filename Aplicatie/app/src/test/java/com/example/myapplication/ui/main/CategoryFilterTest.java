package com.example.myapplication.ui.main;

import static org.junit.Assert.assertEquals;

import com.example.myapplication.model.Category;

import org.junit.Test;

public class CategoryFilterTest {

    private static int count(CategoryFilter filter) {
        int matches = 0;
        for (Category category : Category.ALL) {
            if (filter.matches(category)) {
                matches++;
            }
        }
        return matches;
    }

    @Test
    public void filtersSplitTheTenCategories() {
        assertEquals(10, count(CategoryFilter.ALL));
        assertEquals(5, count(CategoryFilter.GENRE));
        assertEquals(4, count(CategoryFilter.DECADE));
        assertEquals(1, count(CategoryFilter.ACTORS));
    }
}
