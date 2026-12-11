package com.example.myapplication.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class PendingRecordsTest {

    @Test
    public void keyJoinsUidAndCategory() {
        assertEquals("abc123/action", PendingRecords.key("abc123", "action"));
    }

    @Test
    public void eachAccountSeesOnlyItsOwnCategories() {
        Set<String> entries = new HashSet<>(Arrays.asList(
                PendingRecords.key("ana", "horror"),
                PendingRecords.key("ana", "action"),
                PendingRecords.key("bogdan", "comedy")));

        assertEquals(Arrays.asList("action", "horror"), PendingRecords.categoriesFor(entries, "ana"));
        assertEquals(Collections.singletonList("comedy"),
                PendingRecords.categoriesFor(entries, "bogdan"));
    }

    @Test
    public void aUidThatIsAPrefixOfAnotherDoesNotMatchIt() {
        Set<String> entries = Collections.singleton(PendingRecords.key("ana2", "drama"));

        assertTrue(PendingRecords.categoriesFor(entries, "ana").isEmpty());
    }
}
