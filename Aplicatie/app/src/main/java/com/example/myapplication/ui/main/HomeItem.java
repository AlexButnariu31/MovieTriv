package com.example.myapplication.ui.main;

import androidx.annotation.NonNull;

import com.example.myapplication.model.Category;
import com.example.myapplication.model.PlayerStats;

import java.util.Objects;

/**
 * Un rând din grila ecranului principal. Are trei forme, de sus în jos: cardul „Statistici”
 * ({@link Stats}), titlul unui grup ({@link Header}: „Genuri” sau „Colecții”) și cardul unei
 * categorii ({@link CategoryCard}). Obiectele sunt imutabile și le compară DiffUtil.
 */
public abstract class HomeItem {

    /** Numărul de quiz-uri nu a fost încă citit din baza de date. */
    public static final int UNKNOWN_COUNT = -1;

    private HomeItem() {
    }

    /** Același rând (aceeași formă și aceeași cheie), chiar dacă valorile s-au schimbat. */
    public abstract boolean isSameAs(@NonNull HomeItem other);

    /** Același rând cu aceleași valori: cardul nu trebuie redesenat. */
    @Override
    public abstract boolean equals(Object o);

    @Override
    public abstract int hashCode();

    /** Cardul „Statistici”, pe toată lățimea grilei. */
    public static final class Stats extends HomeItem {

        @NonNull
        private final PlayerStats stats;

        public Stats(@NonNull PlayerStats stats) {
            this.stats = stats;
        }

        @NonNull
        public PlayerStats getStats() {
            return stats;
        }

        @Override
        public boolean isSameAs(@NonNull HomeItem other) {
            return other instanceof Stats;
        }

        @Override
        public boolean equals(Object o) {
            return this == o || (o instanceof Stats && stats.equals(((Stats) o).stats));
        }

        @Override
        public int hashCode() {
            return stats.hashCode();
        }
    }

    /** Titlul unui grup, pe toată lățimea grilei. */
    public static final class Header extends HomeItem {

        @NonNull
        private final Category.Group group;

        public Header(@NonNull Category.Group group) {
            this.group = group;
        }

        @NonNull
        public Category.Group getGroup() {
            return group;
        }

        @Override
        public boolean isSameAs(@NonNull HomeItem other) {
            return equals(other);
        }

        @Override
        public boolean equals(Object o) {
            return this == o || (o instanceof Header && group == ((Header) o).group);
        }

        @Override
        public int hashCode() {
            return group.hashCode();
        }
    }

    /** Cardul unei categorii, cu numărul de quiz-uri și câte dintre ele au fost jucate. */
    public static final class CategoryCard extends HomeItem {

        @NonNull
        private final Category category;
        private final int quizCount;
        private final int playedCount;

        public CategoryCard(@NonNull Category category, int quizCount, int playedCount) {
            this.category = category;
            this.quizCount = quizCount;
            this.playedCount = playedCount;
        }

        @NonNull
        public Category getCategory() {
            return category;
        }

        /** Numărul de quiz-uri sau {@link #UNKNOWN_COUNT} cât timp se încarcă. */
        public int getQuizCount() {
            return quizCount;
        }

        public boolean isCountKnown() {
            return quizCount != UNKNOWN_COUNT;
        }

        /** Câte quiz-uri diferite din categorie a jucat utilizatorul. */
        public int getPlayedCount() {
            return playedCount;
        }

        @Override
        public boolean isSameAs(@NonNull HomeItem other) {
            return other instanceof CategoryCard && category.equals(((CategoryCard) other).category);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof CategoryCard)) {
                return false;
            }
            CategoryCard other = (CategoryCard) o;
            return quizCount == other.quizCount && playedCount == other.playedCount
                    && category.equals(other.category);
        }

        @Override
        public int hashCode() {
            return Objects.hash(category, quizCount, playedCount);
        }
    }
}
