package shahspoker;

import java.util.*;

/** The strength of a five-card hand: its category, then ranks that break ties. */
public class HandValue implements Comparable<HandValue> {

    public enum Category {
        HIGH_CARD("high card"),
        ONE_PAIR("a pair"),
        TWO_PAIR("two pair"),
        THREE_OF_A_KIND("three of a kind"),
        STRAIGHT("a straight"),
        FLUSH("a flush"),
        FULL_HOUSE("a full house"),
        FOUR_OF_A_KIND("four of a kind"),
        STRAIGHT_FLUSH("a straight flush");

        private final String displayName;

        Category(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }
    }

    private final Category category;
    private final List<Integer> tieBreaks;

    public HandValue(Category category, List<Integer> tieBreaks) {
        this.category = category;
        this.tieBreaks = new ArrayList<>(tieBreaks);
    }

    public Category getCategory() {
        return category;
    }

    public List<Integer> getTieBreaks() {
        return Collections.unmodifiableList(tieBreaks);
    }

    public String getName() {
        return category.getDisplayName();
    }

    @Override
    public int compareTo(HandValue other) {
        if (category != other.category) {
            return category.compareTo(other.category);
        }
        for (int i = 0; i < tieBreaks.size() && i < other.tieBreaks.size(); i++) {
            int difference = tieBreaks.get(i) - other.tieBreaks.get(i);
            if (difference != 0) {
                return difference;
            }
        }
        return 0;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof HandValue)) {
            return false;
        }
        HandValue that = (HandValue) other;
        return category == that.category && tieBreaks.equals(that.tieBreaks);
    }

    @Override
    public int hashCode() {
        return Objects.hash(category, tieBreaks);
    }

    @Override
    public String toString() {
        return category + " " + tieBreaks;
    }
}
