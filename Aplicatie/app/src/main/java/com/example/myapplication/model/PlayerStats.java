package com.example.myapplication.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Objects;

/**
 * Statisticile jucătorului, afișate în cardul „Statistici” de pe ecranul principal și sus, în
 * ecranul Statistici: scorul total și partidele jucate (din profilul public, users/{uid}),
 * quiz-urile terminate din totalul lor și media pe întrebare (din istoricul local).
 *
 * <p>Obiect imutabil: fiecare sursă care se schimbă produce o copie nouă prin metodele
 * {@code with…}. Valorile încă necitite sunt marcate separat, ca ecranul să arate „—” în locul
 * unui 0 înșelător.</p>
 */
public final class PlayerStats {

    /** Numărul total de quiz-uri nu a fost încă citit din baza de date. */
    public static final int UNKNOWN = -1;

    /** Nimic citit încă. */
    public static final PlayerStats EMPTY = new PlayerStats(false, 0, 0, 0, UNKNOWN, null);

    private final boolean profileKnown;
    private final long totalScore;
    private final int gamesPlayed;
    private final int quizzesPlayed;
    private final int totalQuizzes;
    @Nullable
    private final Double averagePerQuestion;

    private PlayerStats(boolean profileKnown, long totalScore, int gamesPlayed, int quizzesPlayed,
                        int totalQuizzes, @Nullable Double averagePerQuestion) {
        this.profileKnown = profileKnown;
        this.totalScore = totalScore;
        this.gamesPlayed = gamesPlayed;
        this.quizzesPlayed = quizzesPlayed;
        this.totalQuizzes = totalQuizzes;
        this.averagePerQuestion = averagePerQuestion;
    }

    /**
     * Valorile din profilul public. Un profil care lipsește (cont nou, documentul nu există
     * încă) înseamnă 0 puncte și 0 partide.
     */
    @NonNull
    public PlayerStats withProfile(@Nullable UserProfile profile) {
        return new PlayerStats(true, profile == null ? 0 : profile.getTotalScore(),
                profile == null ? 0 : profile.getGamesPlayed(), quizzesPlayed, totalQuizzes,
                averagePerQuestion);
    }

    @NonNull
    public PlayerStats withQuizzesPlayed(int count) {
        return new PlayerStats(profileKnown, totalScore, gamesPlayed, Math.max(0, count),
                totalQuizzes, averagePerQuestion);
    }

    /** Numărul total de quiz-uri sau {@link #UNKNOWN}. */
    @NonNull
    public PlayerStats withTotalQuizzes(int count) {
        return new PlayerStats(profileKnown, totalScore, gamesPlayed, quizzesPlayed,
                count < 0 ? UNKNOWN : count, averagePerQuestion);
    }

    @NonNull
    public PlayerStats withAverage(@Nullable Double average) {
        return new PlayerStats(profileKnown, totalScore, gamesPlayed, quizzesPlayed, totalQuizzes,
                average);
    }

    /** Scorul total și partidele au fost citite din profil. */
    public boolean isProfileKnown() {
        return profileKnown;
    }

    /** Suma recordurilor din toate quiz-urile (clasamentul global). */
    public long getTotalScore() {
        return totalScore;
    }

    public int getGamesPlayed() {
        return gamesPlayed;
    }

    /** Câte quiz-uri diferite a terminat jucătorul pe acest telefon. */
    public int getQuizzesPlayed() {
        return quizzesPlayed;
    }

    /** Câte quiz-uri există sau {@link #UNKNOWN}. */
    public int getTotalQuizzes() {
        return totalQuizzes;
    }

    public boolean isQuizCountKnown() {
        return totalQuizzes != UNKNOWN;
    }

    /** Media pe întrebare a tuturor partidelor sau {@code null} dacă nu a jucat încă nimic. */
    @Nullable
    public Double getAveragePerQuestion() {
        return averagePerQuestion;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PlayerStats)) {
            return false;
        }
        PlayerStats other = (PlayerStats) o;
        return profileKnown == other.profileKnown && totalScore == other.totalScore
                && gamesPlayed == other.gamesPlayed && quizzesPlayed == other.quizzesPlayed
                && totalQuizzes == other.totalQuizzes
                && Objects.equals(averagePerQuestion, other.averagePerQuestion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(profileKnown, totalScore, gamesPlayed, quizzesPlayed, totalQuizzes,
                averagePerQuestion);
    }

    @NonNull
    @Override
    public String toString() {
        return "PlayerStats{score=" + totalScore + ", games=" + gamesPlayed + ", quizzes="
                + quizzesPlayed + '/' + totalQuizzes + ", average=" + averagePerQuestion + '}';
    }
}
