package com.example.myapplication.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class CategoryTest {

    @Test
    public void thereAreElevenCategoriesWithUniqueIds() {
        assertEquals(11, Category.ALL.size());
        Set<String> ids = new HashSet<>();
        for (Category category : Category.ALL) {
            assertTrue("ID duplicat: " + category.getId(), ids.add(category.getId()));
        }
    }

    @Test
    public void sixGenresComeBeforeFiveCollections() {
        assertEquals(6, Category.GENRES.size());
        assertEquals(5, Category.COLLECTIONS.size());
        for (int i = 0; i < Category.ALL.size(); i++) {
            Category.Group expected = i < Category.GENRES.size()
                    ? Category.Group.GENRE
                    : Category.Group.COLLECTION;
            assertSame(expected, Category.ALL.get(i).getGroup());
        }
    }

    @Test
    public void existingIdsStayTheSame() {
        // ID-urile apar în istoricul local și în quizzes.json, deci nu se schimbă
        for (String id : Arrays.asList("action", "comedy", "drama", "horror", "scifi", "actors")) {
            assertTrue(id, Category.findById(id) != null);
        }
    }

    @Test
    public void findByIdReturnsTheCategoryOrNull() {
        assertSame(Category.HORROR, Category.findById("horror"));
        assertSame(Category.DISNEY, Category.findById("disney"));
        assertNull(Category.findById("western"));
        assertNull(Category.findById("80s"));
        assertNull(Category.findById(null));
    }

    @Test
    public void onlyGeneralListsAllQuizzesAndCannotBeAssigned() {
        for (Category category : Category.ALL) {
            assertEquals(category == Category.GENERAL, category.isAll());
            assertEquals(category != Category.GENERAL, Category.isAssignable(category.getId()));
        }
        assertFalse(Category.isAssignable("western"));
        assertFalse(Category.isAssignable(null));
    }

    @Test
    public void mainOfUsesTheFirstCategoryInScreenOrder() {
        assertSame(Category.COMEDY, Category.mainOf(Arrays.asList("decades", "comedy")));
        assertSame(Category.GENERAL, Category.mainOf(Collections.emptyList()));
        assertSame(Category.GENERAL, Category.mainOf(Collections.singletonList("western")));
    }

    @Test
    public void everyCategoryHasItsOwnEmojiAndColor() {
        Set<String> emojis = new HashSet<>();
        Set<Integer> colors = new HashSet<>();
        for (Category category : Category.ALL) {
            assertFalse(category.getEmoji().isEmpty());
            assertTrue(emojis.add(category.getEmoji()));
            assertTrue(colors.add(category.getColorRes()));
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void questionNeedsExactlyFourOptions() {
        Question.of("drama-mix-1", 0, "?", Arrays.asList("A", "B", "C"), 0,
                Question.DIFFICULTY_EASY, Question.SOURCE_ORIGINAL);
    }

    @Test(expected = IllegalArgumentException.class)
    public void questionNeedsAValidCorrectIndex() {
        Question.of("drama-mix-1", 0, "?", Arrays.asList("A", "B", "C", "D"), 4,
                Question.DIFFICULTY_EASY, Question.SOURCE_ORIGINAL);
    }
}
