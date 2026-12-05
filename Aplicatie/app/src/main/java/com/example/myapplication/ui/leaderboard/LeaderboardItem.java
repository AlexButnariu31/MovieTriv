package com.example.myapplication.ui.leaderboard;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.myapplication.model.LeaderboardEntry;
import com.example.myapplication.model.UserProfile;
import com.example.myapplication.util.Validators;

import java.util.Objects;

/**
 * Un rând din clasament, gata de afișat: locul, numele și valorile clasamentului ales.
 *
 * <p>În clasamentul global contează {@link #getTotalScore()} și {@link #getGamesPlayed()}; în
 * cel pe categorie, {@link #getAverage()}, {@link #getScore()} și {@link #getQuestionCount()}.</p>
 */
public final class LeaderboardItem {

    private final int position;
    private final String uid;
    private final String displayName;
    private final boolean currentUser;
    private final boolean category;
    private final long totalScore;
    private final int gamesPlayed;
    private final double average;
    private final int score;
    private final int questionCount;

    private LeaderboardItem(int position, @Nullable String uid, @Nullable String displayName,
                            boolean currentUser, boolean category, long totalScore,
                            int gamesPlayed, double average, int score, int questionCount) {
        this.position = position;
        this.uid = uid == null ? "" : uid;
        this.displayName = displayName == null || displayName.trim().isEmpty()
                ? Validators.FALLBACK_NAME
                : displayName;
        this.currentUser = currentUser;
        this.category = category;
        this.totalScore = totalScore;
        this.gamesPlayed = gamesPlayed;
        this.average = average;
        this.score = score;
        this.questionCount = questionCount;
    }

    /** Rând din clasamentul global ({@code users}). */
    @NonNull
    public static LeaderboardItem global(int position, @NonNull UserProfile profile,
                                         @NonNull String currentUid) {
        return new LeaderboardItem(position, profile.getUid(), profile.getDisplayName(),
                currentUid.equals(profile.getUid()), false, profile.getTotalScore(),
                profile.getGamesPlayed(), 0, 0, 0);
    }

    /** Rând din clasamentul unei categorii ({@code bestScores}). */
    @NonNull
    public static LeaderboardItem category(int position, @NonNull LeaderboardEntry entry,
                                           @NonNull String currentUid) {
        return new LeaderboardItem(position, entry.getUid(), entry.getDisplayName(),
                currentUid.equals(entry.getUid()), true, 0, 0, entry.getAverage(),
                entry.getScore(), entry.getQuestionCount());
    }

    public int getPosition() {
        return position;
    }

    @NonNull
    public String getUid() {
        return uid;
    }

    @NonNull
    public String getDisplayName() {
        return displayName;
    }

    /** Rândul utilizatorului autentificat, evidențiat în listă. */
    public boolean isCurrentUser() {
        return currentUser;
    }

    /** {@code true} pentru clasamentul pe categorie, {@code false} pentru cel global. */
    public boolean isCategory() {
        return category;
    }

    public long getTotalScore() {
        return totalScore;
    }

    public int getGamesPlayed() {
        return gamesPlayed;
    }

    public double getAverage() {
        return average;
    }

    public int getScore() {
        return score;
    }

    public int getQuestionCount() {
        return questionCount;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof LeaderboardItem)) {
            return false;
        }
        LeaderboardItem that = (LeaderboardItem) o;
        return position == that.position && currentUser == that.currentUser
                && category == that.category && totalScore == that.totalScore
                && gamesPlayed == that.gamesPlayed && Double.compare(average, that.average) == 0
                && score == that.score && questionCount == that.questionCount
                && uid.equals(that.uid) && displayName.equals(that.displayName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(position, uid, displayName, currentUser, category, totalScore,
                gamesPlayed, average, score, questionCount);
    }
}
