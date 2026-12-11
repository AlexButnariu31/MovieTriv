package com.example.myapplication.ui.quizlist;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.example.myapplication.model.Category;
import com.example.myapplication.model.Quiz;
import com.example.myapplication.model.QuizWithCategories;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Rândurile listei de quiz-uri: ordinea, recordurile și etichetele de categorie. */
public class QuizListViewModelTest {

    private static QuizWithCategories quiz(String id, int sortOrder, String... categories) {
        QuizWithCategories row = new QuizWithCategories();
        row.quiz = Quiz.of(id, "Quiz " + id, "Descriere " + id, 2, sortOrder);
        row.categoryIds = Arrays.asList(categories);
        return row;
    }

    @Test
    public void rowsKeepTheRoomOrderAndGetTheirRecords() {
        Map<String, Double> bests = new HashMap<>();
        bests.put("comedy-90s-1", 141.2);
        bests.put("altul", 99.0);

        List<QuizItem> items = QuizCollectionViewModel.buildItems(Arrays.asList(
                quiz("comedy-mix-1", 0, "comedy"),
                quiz("comedy-90s-1", 1, "decades", "comedy")), bests, false);

        assertEquals(2, items.size());
        assertEquals("comedy-mix-1", items.get(0).getId());
        assertNull(items.get(0).getBestAverage());
        assertEquals(141.2, items.get(1).getBestAverage(), 1e-9);
        assertFalse(items.get(1).isShowCategories());
    }

    @Test
    public void categoriesAndIconFollowTheScreenOrder() {
        List<QuizItem> items = QuizCollectionViewModel.buildItems(Collections.singletonList(
                quiz("comedy-90s-1", 0, "decades", "comedy")), Collections.emptyMap(), true);

        QuizItem item = items.get(0);
        assertTrue(item.isShowCategories());
        assertEquals(Arrays.asList(Category.COMEDY, Category.DECADES), item.getCategories());
        assertSame(Category.COMEDY, item.getMainCategory());
    }

    @Test
    public void playedQuizzesAreTheOnesWithARecord() {
        List<QuizItem> items = QuizCollectionViewModel.buildItems(Arrays.asList(
                quiz("drama-mix-1", 0, "drama"),
                quiz("drama-mix-2", 1, "drama"),
                quiz("drama-war-1", 2, "drama")),
                Collections.singletonMap("drama-mix-2", 87.5), false);

        assertEquals(1, QuizListViewModel.countPlayed(items));
        assertEquals(0, QuizListViewModel.countPlayed(Collections.emptyList()));
    }

    @Test
    public void aNewRecordChangesTheRow() {
        QuizWithCategories row = quiz("horror-mix-1", 0, "horror");
        QuizItem before = QuizCollectionViewModel.buildItems(Collections.singletonList(row),
                Collections.emptyMap(), false).get(0);
        QuizItem after = QuizCollectionViewModel.buildItems(Collections.singletonList(row),
                Collections.singletonMap("horror-mix-1", 120.0), false).get(0);

        // DiffUtil vede același quiz, dar cu alt conținut, deci reafișează doar insigna lui
        assertEquals(before.getId(), after.getId());
        assertFalse(before.equals(after));
    }
}
