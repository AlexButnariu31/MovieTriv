package com.example.myapplication.ui.leaderboard;

import androidx.annotation.NonNull;

import java.util.List;
import java.util.function.BiPredicate;

/** Locurile din clasament, cu egalități: două scoruri egale ocupă același loc. */
public final class LeaderboardRanking {

    private LeaderboardRanking() {
    }

    /**
     * Locul fiecărui rând dintr-o listă deja ordonată (de la cel mai bun la cel mai slab).
     * Rândurile la egalitate primesc același loc, iar următorul loc sare peste ele: 1, 2, 2, 4.
     *
     * @param tied spune dacă un rând este la egalitate cu cel de dinaintea lui
     */
    @NonNull
    public static <T> int[] positions(@NonNull List<T> sorted, @NonNull BiPredicate<T, T> tied) {
        int[] positions = new int[sorted.size()];
        for (int i = 0; i < sorted.size(); i++) {
            positions[i] = i > 0 && tied.test(sorted.get(i - 1), sorted.get(i))
                    ? positions[i - 1]
                    : i + 1;
        }
        return positions;
    }
}
