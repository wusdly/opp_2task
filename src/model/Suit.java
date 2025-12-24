package model;

/**
 * Масти игральных карт.
 *
 * <p>Константы названы ASCII (HEARTS, DIAMONDS, CLUBS, SPADES),
 * а отображаемое имя остаётся на русском через {@link #display()}.</p>
 */
public enum Suit {
    HEARTS("Черви"),
    DIAMONDS("Бубны"),
    CLUBS("Трефы"),
    SPADES("Пики");

    /** Отображаемое название масти. */
    private final String display;

    Suit(String display) {
        this.display = display;
    }

    /**
     * @return название масти для UI/консоли
     */
    public String display() {
        return display;
    }
}
