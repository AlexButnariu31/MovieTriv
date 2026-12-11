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
    public void keyJoinsUidAndQuiz() {
        assertEquals("abc123/action-mix-1", PendingRecords.key("abc123", "action-mix-1"));
    }

    @Test
    public void eachAccountSeesOnlyItsOwnQuizzes() {
        Set<String> entries = new HashSet<>(Arrays.asList(
                PendingRecords.key("ana", "horror-mix-1"),
                PendingRecords.key("ana", "action-cast-1"),
                PendingRecords.key("bogdan", "comedy-90s-1")));

        assertEquals(Arrays.asList("action-cast-1", "horror-mix-1"), PendingRecords.quizzesFor(entries, "ana"));
        assertEquals(Collections.singletonList("comedy-90s-1"),
                PendingRecords.quizzesFor(entries, "bogdan"));
    }

    @Test
    public void aUidThatIsAPrefixOfAnotherDoesNotMatchIt() {
        Set<String> entries = Collections.singleton(PendingRecords.key("ana2", "drama-mix-1"));

        assertTrue(PendingRecords.quizzesFor(entries, "ana").isEmpty());
    }
}
