package logic;

import model.Card;
import model.Suit;

import java.util.Comparator;
import java.util.Random;

/**
 * Игрок-бот.
 * Содержит генератор случайных чисел и простую сортировку руки.
 */
public final class BotPlayer extends AbstractPlayer {

    /** Random для вероятностных решений бота. */
    private final Random rnd;

    public BotPlayer(PlayerId id, String name, Random rnd) {
        super(id, name);
        this.rnd = rnd;
    }

    /**
     * @return Random, который использует бот
     */
    public Random rnd() {
        return rnd;
    }

    /**
     * Сортирует руку для более "человечного" поведения.
     * Сначала идут НЕ козыри, потом козыри, внутри сортировка по силе.
     *
     * @param trump козырная масть
     */
    public void sortHand(Suit trump) {
        hand().sort(Comparator
                .comparing((Card c) -> c.suit() == trump ? 1 : 0)
                .thenComparingInt(c -> c.rank().power())
                .thenComparing(c -> c.suit().ordinal()));
    }
}
