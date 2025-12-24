package logic;

import model.Card;
import model.Rank;
import model.Suit;

import java.util.Set;

/**
 * Набор базовых правил для переводного дурака.
 * Здесь только проверки (можно/нельзя).
 */
public final class Rules {

    private Rules() {}

    /**
     * Проверка: может ли карта защиты побить карту атаки.
     * Бьём старшей той же масти или козырем.
     *
     * @param attack карта атаки
     * @param defense карта защиты
     * @param trump масть козыря
     * @return true, если defense может побить attack
     */
    public static boolean canBeat(Card attack, Card defense, Suit trump) {
        if (attack == null || defense == null) return false;
        if (defense.suit() == attack.suit() && defense.rank().power() > attack.rank().power()) return true;
        return defense.suit() == trump && attack.suit() != trump;
    }

    /**
     * Проверка: можно ли положить карту как атаку/подкидной.
     * Разрешено подкидывать только карты достоинств, которые уже есть на столе.
     *
     * @param c карта, которую хотят положить
     * @param table стол
     * @param maxPairs лимит пар в текущем раунде (обычно <= 6)
     * @return true, если можно атаковать/подкинуть
     */
    public static boolean canAttackWith(Card c, Table table, int maxPairs) {
        if (c == null) return false;
        if (table.size() >= maxPairs) return false;
        if (table.size() == 0) return true;
        Set<Rank> ranks = table.ranksOnTable();
        return ranks.contains(c.rank());
    }

    /**
     * Проверка: можно ли перевести (подкинуть карту того же достоинства на стол).
     * Перевод возможен только до первого побития.
     *
     * @param c карта для перевода
     * @param table стол
     * @param anyBeatenAlready true, если на столе уже есть побитая пара
     * @param maxPairs лимит пар в текущем раунде
     * @return true, если перевод возможен
     */
    public static boolean canTransferWith(Card c, Table table, boolean anyBeatenAlready, int maxPairs) {
        if (c == null) return false;
        if (anyBeatenAlready) return false;
        if (table.size() == 0) return false;
        if (table.size() >= maxPairs) return false;
        for (TablePair p : table.pairs()) {
            if (p.attack().rank() == c.rank()) return true;
        }
        return false;
    }
}
