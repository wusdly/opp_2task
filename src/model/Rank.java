package model;

/**
 * Достоинства карт для 36-карточной колоды.
 * Минимальная карта: 6.
 *
 * <p>Константы названы ASCII (SIX..ACE),
 * а отображаемое имя остаётся на русском через {@link #display()}.</p>
 */
public enum Rank {
    SIX("6", 6),
    SEVEN("7", 7),
    EIGHT("8", 8),
    NINE("9", 9),
    TEN("10", 10),
    JACK("Валет", 11),
    QUEEN("Дама", 12),
    KING("Король", 13),
    ACE("Туз", 14);

    /** Текстовое отображение достоинства (для UI). */
    private final String display;

    /** Сила карты для сравнения (6..14). */
    private final int power;

    Rank(String display, int power) {
        this.display = display;
        this.power = power;
    }

    /**
     * @return строка, которая показывается на карте в интерфейсе
     */
    public String display() {
        return display;
    }

    /**
     * @return числовая сила карты для сравнения (чем больше, тем старше)
     */
    public int power() {
        return power;
    }
}
