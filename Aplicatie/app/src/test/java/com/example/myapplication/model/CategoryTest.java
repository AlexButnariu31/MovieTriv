package com.example.myapplication.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class CategoryTest {

    private static Question question(String genre, int year, String actor) {
        return Question.of("Întrebare de test?", Arrays.asList("A", "B", "C", "D"), 0,
                genre, year, actor, Question.DIFFICULTY_EASY, Question.SOURCE_ORIGINAL);
    }

    @Test
    public void thereAreTenCategoriesWithUniqueIds() {
        assertEquals(10, Category.ALL.size());
        Set<String> ids = new HashSet<>();
        for (Category category : Category.ALL) {
            assertTrue("ID duplicat: " + category.getId(), ids.add(category.getId()));
        }
    }

    @Test
    public void findByIdReturnsTheCategoryOrNull() {
        assertSame(Category.HORROR, Category.findById("horror"));
        assertNull(Category.findById("western"));
        assertNull(Category.findById(null));
    }

    @Test
    public void genreCategoryMatchesOnlyItsGenre() {
        Question horror = question(Category.GENRE_HORROR, 1980, null);
        assertTrue(Category.HORROR.matches(horror));
        assertFalse(Category.DRAMA.matches(horror));
    }

    @Test
    public void decadeBoundariesAreInclusive() {
        assertTrue(Category.EIGHTIES.matches(question(Category.GENRE_SCIFI, 1980, null)));
        assertTrue(Category.EIGHTIES.matches(question(Category.GENRE_SCIFI, 1989, null)));
        assertFalse(Category.EIGHTIES.matches(question(Category.GENRE_SCIFI, 1990, null)));
        assertTrue(Category.TWENTY_TENS_PLUS.matches(question(Category.GENRE_SCIFI, 2024, null)));
        assertFalse(Category.NINETIES.matches(question(Category.GENRE_SCIFI, 1977, null)));
    }

    @Test
    public void actorsCategoryNeedsAnActor() {
        assertTrue(Category.ACTORS.matches(question(Category.GENRE_ACTION, 1988, "Bruce Willis")));
        assertFalse(Category.ACTORS.matches(question(Category.GENRE_ACTION, 1988, null)));
        assertFalse(Category.ACTORS.matches(question(Category.GENRE_ACTION, 1988, "")));
    }

    @Test(expected = IllegalArgumentException.class)
    public void questionNeedsExactlyFourOptions() {
        Question.of("?", Arrays.asList("A", "B", "C"), 0, Category.GENRE_DRAMA, 2000, null,
                Question.DIFFICULTY_EASY, Question.SOURCE_ORIGINAL);
    }
}
