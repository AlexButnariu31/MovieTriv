package com.example.myapplication.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

public class SearchTextTest {

    @Test
    public void normalizeRemovesDiacriticsAndCase() {
        assertEquals("actiune", SearchText.normalize("Acțiune"));
        assertEquals("drama", SearchText.normalize("DRAMĂ"));
        assertEquals("sfarsit si inceput", SearchText.normalize("Sfârșit și început"));
    }

    @Test
    public void normalizeUnifiesApostrophesAndSpaces() {
        assertEquals("anii '90 in comedie", SearchText.normalize("  Anii ’90   în\tcomedie "));
        assertEquals("", SearchText.normalize(null));
        assertEquals("", SearchText.normalize("   "));
    }

    @Test
    public void searchKeyContainsTitleAndCategoryNames() {
        String key = SearchText.searchKey("Anii ’90 în comedie", Arrays.asList("Comedie", "Decenii"));
        assertEquals("anii '90 in comedie comedie decenii", key);
        assertTrue(key.contains(SearchText.normalize("ANII ’90")));
        assertEquals("lumea pixar", SearchText.searchKey("Lumea Pixar", Collections.emptyList()));
    }

    @Test
    public void escapeLikeProtectsTheSpecialCharacters() {
        assertEquals("100\\% sf", SearchText.escapeLike("100% sf"));
        assertEquals("a\\_b", SearchText.escapeLike("a_b"));
        assertEquals("c\\\\d", SearchText.escapeLike("c\\d"));
        assertEquals("titanic", SearchText.escapeLike("titanic"));
    }
}
