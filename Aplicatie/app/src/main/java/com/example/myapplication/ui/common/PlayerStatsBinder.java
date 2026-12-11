package com.example.myapplication.ui.common;

import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;

import com.example.myapplication.R;
import com.example.myapplication.databinding.ViewPlayerStatsBinding;
import com.example.myapplication.model.PlayerStats;

import java.text.NumberFormat;

/**
 * Scrie {@link PlayerStats} în coloanele din view_player_stats.xml: cardul „Statistici” de pe
 * ecranul principal și „Statisticile mele” din ecranul Statistici. O valoare încă necitită (de
 * exemplu, profilul fără internet la prima pornire) apare ca „—”.
 */
public final class PlayerStatsBinder {

    private PlayerStatsBinder() {
    }

    /**
     * @param showAverage media pe întrebare apare doar în ecranul Statistici; pe cardul de pe
     *                    ecranul principal ar înghesui rândul
     */
    public static void bind(@NonNull ViewPlayerStatsBinding binding, @NonNull PlayerStats stats,
                            boolean showAverage) {
        Context context = binding.getRoot().getContext();
        String unknown = context.getString(R.string.stats_unknown);
        NumberFormat numbers = NumberFormat.getIntegerInstance();

        binding.textTotalScore.setText(stats.isProfileKnown()
                ? numbers.format(stats.getTotalScore()) : unknown);
        binding.textGamesPlayed.setText(stats.isProfileKnown()
                ? numbers.format(stats.getGamesPlayed()) : unknown);
        binding.textQuizzes.setText(stats.isQuizCountKnown()
                ? context.getString(R.string.stats_quiz_progress, stats.getQuizzesPlayed(),
                stats.getTotalQuizzes())
                : unknown);

        binding.columnAverage.setVisibility(showAverage ? View.VISIBLE : View.GONE);
        Double average = stats.getAveragePerQuestion();
        binding.textAverage.setText(average == null
                ? unknown : context.getString(R.string.stats_average_value, average));
    }
}
