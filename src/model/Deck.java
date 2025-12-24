package model;

import java.util.*;

/**
 * Колода(ы) по 36 карт.
 * Козырь хранится как "открытая" нижняя карта, как в классическом дураке.
 */
public final class Deck {

    /** Очередь карт. Первый элемент - "верх" колоды. */
    private final Deque<Card> pile = new ArrayDeque<>();

    /** Карта-козырь (лежит внизу и видна игрокам). */
    private final Card trumpCard;

    /** Масть козыря. */
    private final Suit trumpSuit;

    public Deck(int deckCount, Random rnd) {
        if (deckCount < 1) deckCount = 1;

        List<Card> list = new ArrayList<>();
        for (int d = 0; d < deckCount; d++) {
            for (Suit s : Suit.values()) {
                for (Rank r : Rank.values()) {
                    list.add(new Card(s, r));
                }
            }
        }
        Collections.shuffle(list, rnd);

        trumpCard = list.remove(list.size() - 1);
        trumpSuit = trumpCard.suit();

        for (Card c : list) {
            pile.addLast(c);
        }
        pile.addLast(trumpCard);
    }

    /**
     * @return масть козыря
     */
    public Suit trumpSuit() {
        return trumpSuit;
    }

    /**
     * @return козырная карта (нижняя открытая)
     */
    public Card trumpCard() {
        return trumpCard;
    }

    /**
     * @return сколько карт осталось в колоде
     */
    public int size() {
        return pile.size();
    }

    /**
     * @return true, если колода пуста
     */
    public boolean isEmpty() {
        return pile.isEmpty();
    }

    /**
     * Берет карту с верха колоды.
     *
     * @return карта или null, если колода пуста
     */
    public Card draw() {
        return pile.pollFirst();
    }
}
