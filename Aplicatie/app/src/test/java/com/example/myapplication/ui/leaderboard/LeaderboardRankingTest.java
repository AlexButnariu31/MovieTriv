package com.example.myapplication.ui.leaderboard;

import static org.junit.Assert.assertArrayEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Objects;

public class LeaderboardRankingTest {

    @Test
    public void positionsWithoutTiesAreConsecutive() {
        assertArrayEquals(new int[]{1, 2, 3},
                LeaderboardRanking.positions(Arrays.asList(300, 200, 100), Objects::equals));
    }

    @Test
    public void tiedRowsShareThePositionAndTheNextOneSkips() {
        assertArrayEquals(new int[]{1, 2, 2, 4, 5, 5, 5},
                LeaderboardRanking.positions(Arrays.asList(900, 500, 500, 400, 100, 100, 100),
                        Objects::equals));
    }

    @Test
    public void firstPlaceCanBeShared() {
        assertArrayEquals(new int[]{1, 1, 3},
                LeaderboardRanking.positions(Arrays.asList(7, 7, 1), Objects::equals));
    }

    @Test
    public void emptyLeaderboardHasNoPositions() {
        assertArrayEquals(new int[0],
                LeaderboardRanking.positions(Collections.<Integer>emptyList(), Objects::equals));
    }
}
