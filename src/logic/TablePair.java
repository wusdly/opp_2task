package logic;

import model.Card;

/**
 * Пара карт на столе: атакующая карта и (возможно) защитная.
 */
public final class TablePair {

    /** Атакующая карта (всегда есть). */
    private final Card attack;

    /** Защитная карта (может быть null, пока не побили). */
    private Card defense;

    public TablePair(Card attack) {
        this.attack = attack;
    }
    /**
     * @return атакующая карта
     */

    public Card attack() {
        return attack;
    }
    /**
     * @return защитная карта (может быть null, если не побито)
     */

    public Card defense() {
        return defense;
    }

    /**
     * @return true, если пара побита (есть защитная карта)
     */
    public boolean isBeaten() {
        return defense != null;
    }

    /**
     * Устанавливает защитную карту, которая бьёт атаку.
     *
     * @param defense карта защиты
     */
    public void setDefense(Card defense) {
        this.defense = defense;
    }
}
