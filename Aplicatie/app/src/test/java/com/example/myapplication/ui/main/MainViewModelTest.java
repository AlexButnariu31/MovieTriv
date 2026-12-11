package com.example.myapplication.ui.main;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.model.Category;
import com.example.myapplication.model.PlayerStats;

import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Grila ecranului principal: cardul „Statistici”, titlurile de grup, numărul de quiz-uri și câte
 * sunt jucate.
 */
public class MainViewModelTest {

    @Test
    public void gridStartsWithStatsThenHasTwoGroupsWithTheirCategories() {
        List<HomeItem> items = MainViewModel.buildItems(PlayerStats.EMPTY, null,
                Collections.emptyMap());

        assertEquals(Category.ALL.size() + 3, items.size());
        assertTrue(items.get(0) instanceof HomeItem.Stats);
        assertSame(Category.Group.GENRE, ((HomeItem.Header) items.get(1)).getGroup());
        int collectionsHeader = Category.GENRES.size() + 2;
        assertSame(Category.Group.COLLECTION,
                ((HomeItem.Header) items.get(collectionsHeader)).getGroup());
        assertSame(Category.GENERAL,
                ((HomeItem.CategoryCard) items.get(collectionsHeader + 1)).getCategory());
    }

    @Test
    public void countsAreUnknownUntilTheyAreRead() {
        for (HomeItem item : MainViewModel.buildItems(PlayerStats.EMPTY, null,
                Collections.emptyMap())) {
            if (item instanceof HomeItem.CategoryCard) {
                assertFalse(((HomeItem.CategoryCard) item).isCountKnown());
            }
        }
    }

    @Test
    public void generalCountsEveryQuizAndCategoriesTheirOwn() {
        Map<String, Integer> counts = new HashMap<>();
        counts.put("drama", 21);
        counts.put("decades", 39);
        Map<String, Integer> played = Collections.singletonMap("drama", 3);
        PlayerStats stats = PlayerStats.EMPTY.withTotalQuizzes(98).withQuizzesPlayed(5);

        List<HomeItem> items = MainViewModel.buildItems(stats, counts, played);

        HomeItem.CategoryCard drama = find(items, Category.DRAMA);
        assertEquals(21, drama.getQuizCount());
        assertEquals(3, drama.getPlayedCount());
        HomeItem.CategoryCard general = find(items, Category.GENERAL);
        assertEquals(98, general.getQuizCount());
        assertEquals(5, general.getPlayedCount());
        // o categorie fără quiz-uri are 0, nu „necunoscut”
        HomeItem.CategoryCard disney = find(items, Category.DISNEY);
        assertTrue(disney.isCountKnown());
        assertEquals(0, disney.getQuizCount());
    }

    @Test
    public void statsCardCarriesThePlayerStats() {
        PlayerStats stats = PlayerStats.EMPTY.withTotalQuizzes(98).withQuizzesPlayed(5)
                .withAverage(7.25);

        HomeItem first = MainViewModel.buildItems(stats, null, Collections.emptyMap()).get(0);

        assertEquals(stats, ((HomeItem.Stats) first).getStats());
        // același rând chiar dacă valorile se schimbă, ca DiffUtil să-l actualizeze pe loc
        assertTrue(first.isSameAs(new HomeItem.Stats(PlayerStats.EMPTY)));
        assertFalse(first.equals(new HomeItem.Stats(PlayerStats.EMPTY)));
    }

    private static HomeItem.CategoryCard find(List<HomeItem> items, Category category) {
        for (HomeItem item : items) {
            if (item instanceof HomeItem.CategoryCard
                    && ((HomeItem.CategoryCard) item).getCategory() == category) {
                return (HomeItem.CategoryCard) item;
            }
        }
        throw new AssertionError("lipsește " + category.getId());
    }
}
