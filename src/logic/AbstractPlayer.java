package logic;

import model.Card;

import java.util.ArrayList;
import java.util.List;

/**
 * Базовая реализация игрока: хранит руку, id и имя.
 * От неё наследуются HumanPlayer и BotPlayer.
 */
public abstract class AbstractPlayer implements Player {

    /** Идентификатор игрока (человек/бот). */
    private final PlayerId id;

    /** Имя игрока. */
    private final String name;

    /** Список карт в руке игрока. */
    private final List<Card> hand = new ArrayList<>();

    protected AbstractPlayer(PlayerId id, String name) {
        this.id = id;
        this.name = name;
    }

    @Override public PlayerId id() { return id; }
    @Override public String name() { return name; }

    @Override public List<Card> hand() { return hand; }

    /**
     * Добавляет карту в руку, если карта не null.
     *
     * @param c карта
     */
    @Override
    public void addToHand(Card c) {
        if (c != null) hand.add(c);
    }

    /**
     * Убирает карту из руки (если она там есть).
     *
     * @param c карта
     */
    @Override
    public void removeFromHand(Card c) {
        hand.remove(c);
    }
}
