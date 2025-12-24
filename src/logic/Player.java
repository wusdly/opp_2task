package logic;

import model.Card;

import java.util.List;

/**
 * Общий интерфейс игрока (человек или бот).
 * Игрок хранит свою руку и умеет брать/убирать карты.
 */
public interface Player {

    /**
     * @return идентификатор игрока (HUMAN/BOT/...)
     */
    PlayerId id();

    /**
     * @return имя игрока для вывода в UI/консоль
     */
    String name();

    /**
     * @return список карт в руке (может меняться по ходу игры)
     */
    List<Card> hand();

    /**
     * Добавляет карту в руку.
     *
     * @param c карта
     */
    void addToHand(Card c);

    /**
     * Убирает карту из руки.
     *
     * @param c карта
     */
    void removeFromHand(Card c);
}
