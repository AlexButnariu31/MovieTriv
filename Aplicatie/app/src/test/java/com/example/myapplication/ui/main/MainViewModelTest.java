package com.example.myapplication.ui.main;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.model.Category;

import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Grila ecranului principal: titlurile de grup, numărul de quiz-uri și câte sunt jucate. */
public class MainViewModelTest {

    @Test
    public void gridHasTwoGroupsWithTheirCategories() {
        List<CategoryItem> items = MainViewModel.buildItems(null, null,
                Collections.emptyMap(), 0);

        assertEquals(Category.ALL.size() + 2, items.size());
        assertTrue(items.get(0).isHeader());
        assertSame(Category.Group.GENRE, items.get(0).getGroup());
        int collectionsHeader = Category.GENRES.size() + 1;
        assertTrue(items.get(collectionsHeader).isHeader());
        assertSame(Category.Group.COLLECTION, items.get(collectionsHeader).getGroup());
        assertSame(Category.GENERAL, items.get(collectionsHeader + 1).getCategory());
    }

    @Test
    public void countsAreUnknownUntilTheyAreRead() {
        for (CategoryItem item : MainViewModel.buildItems(null, null, Collections.emptyMap(), 0)) {
            if (!item.isHeader()) {
                assertFalse(item.isCountKnown());
            }
        }
    }

    @Test
    public void generalCountsEveryQuizAndCategoriesTheirOwn() {
        Map<String, Integer> counts = new HashMap<>();
        counts.put("drama", 21);
        counts.put("decades", 39);
        Map<String, Integer> played = Collections.singletonMap("drama", 3);

        List<CategoryItem> items = MainViewModel.buildItems(counts, 98, played, 5);

        CategoryItem drama = find(items, Category.DRAMA);
        assertEquals(21, drama.getQuizCount());
        assertEquals(3, drama.getPlayedCount());
        CategoryItem general = find(items, Category.GENERAL);
        assertEquals(98, general.getQuizCount());
        assertEquals(5, general.getPlayedCount());
        // o categorie fără quiz-uri are 0, nu „necunoscut”
        CategoryItem disney = find(items, Category.DISNEY);
        assertTrue(disney.isCountKnown());
        assertEquals(0, disney.getQuizCount());
    }

    private static CategoryItem find(List<CategoryItem> items, Category category) {
        for (CategoryItem item : items) {
            if (item.getCategory() == category) {
                return item;
            }
        }
        throw new AssertionError("lipsește " + category.getId());
    }
}
