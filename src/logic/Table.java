package logic;

import model.Card;
import model.Rank;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Стол, на который выкладываются атакующие и защитные карты.
 * Хранится как список пар (атака + защита).
 */
public final class Table {

    /** Список пар (атака/защита) в порядке выкладывания. */
    private final List<TablePair> pairs = new ArrayList<>();

    /**
     * @return неизменяемый список всех пар на столе
     */
    public List<TablePair> pairs() {
        return Collections.unmodifiableList(pairs);
    }

    /** Очистить стол (отбой/новый раунд). */
    public void clear() {
        pairs.clear();
    }

    /**
     * @return количество атакующих карт (пар) на столе
     */
    public int size() {
        return pairs.size();
    }

    /**
     * Добавить атакующую карту на стол.
     *
     * @param c атакующая карта
     */
    public void addAttack(Card c) {
        pairs.add(new TablePair(c));
    }

    /**
     * @return список пар, которые ещё не побиты
     */
    public List<TablePair> unbeatenPairs() {
        List<TablePair> res = new ArrayList<>();
        for (TablePair p : pairs) if (!p.isBeaten()) res.add(p);
        return res;
    }

    /**
     * @return true, если хотя бы одна пара уже побита
     */
    public boolean anyBeaten() {
        for (TablePair p : pairs) if (p.isBeaten()) return true;
        return false;
    }

    /**
     * @return множество всех достоинств, которые есть на столе (атаки и защиты)
     */
    public Set<Rank> ranksOnTable() {
        Set<Rank> set = new HashSet<>();
        for (TablePair p : pairs) {
            set.add(p.attack().rank());
            if (p.defense() != null) set.add(p.defense().rank());
        }
        return set;
    }

    /**
     * @return все карты со стола (и атаки, и защиты)
     */
    public List<Card> allCards() {
        List<Card> res = new ArrayList<>();
        for (TablePair p : pairs) {
            res.add(p.attack());
            if (p.defense() != null) res.add(p.defense());
        }
        return res;
    }

    /**
     * @return true, если на столе есть карты и каждая пара побита
     */
    public boolean allBeaten() {
        if (pairs.isEmpty()) return false;
        for (TablePair p : pairs) if (!p.isBeaten()) return false;
        return true;
    }

    /**
     * Строка для отладки (не обязательно использовать в UI).
     *
     * @return строковое представление стола
     */
    public String debugString() {
        return pairs.stream()
                .map(p -> p.attack() + (p.defense()==null? "": (" <- " + p.defense())))
                .collect(Collectors.joining(", "));
    }
}
