package model;

import java.util.Objects;

/**
 * Игральная карта из колоды.
 * Состоит из масти и достоинства.
 */
public final class Card {

    /** Масть карты. */
    private final Suit suit;

    /** Достоинство карты. */
    private final Rank rank;

    public Card(Suit suit, Rank rank) {
        this.suit = Objects.requireNonNull(suit);
        this.rank = Objects.requireNonNull(rank);
    }

    /**
     * @return масть карты
     */
    public Suit suit() {
        return suit;
    }

    /**
     * @return достоинство карты
     */
    public Rank rank() {
        return rank;
    }

    /**
     * Возвращает текст для UI/консоли.
     * Пример: "Валет Пики".
     */
    public String display() {
        return rank.display() + " " + suit.display();
    }

    /**
     * Удобный вывод карты в лог/консоль.
     *
     * @return строковое представление, совпадающее с {@link #display()}
     */
    @Override
    public String toString() {
        return display();
    }

    /**
     * Две карты равны, если совпадают масть и достоинство.
     */
    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Card)) return false;
        Card c = (Card) o;
        return suit == c.suit && rank == c.rank;
    }

    /**
     * Хэш-код по масти и достоинству.
     */
    @Override
    public int hashCode() {
        return Objects.hash(suit, rank);
    }
}
