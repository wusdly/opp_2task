package logic;

import model.Card;
import model.Deck;
import model.Suit;

import java.util.*;

/**
 * Движок переводного дурака (2 игрока: человек vs бот, или бот vs бот в наблюдателе).
 * Исправлено:
 * - Раунд НЕ заканчивается сразу после того, как всё побито.
 *   Теперь: "всё побито" -> фаза ATTACK (атакующий может подкинуть ИЛИ закончить).
 *   Раунд заканчивается ТОЛЬКО когда атакующий нажал/решил "закончить" при allBeaten().
 * - Бот подкидывает, когда есть возможность.
 * - Добавлен пошаговый автосдел: playBotOneStep() (для UI-анимации).
 * - ФИКС: атакующий не может подкидывать, если у защитника уже не хватает карт для защиты.
 */
public final class GameEngine {

    /**
     * Слушатель, через который UI/консоль получают уведомления об изменениях состояния.
     */
    public interface Listener {
        void onStateChanged();
        void onInfoMessage(String msg);
    }

    /** Слушатель событий (может быть {@code null} в консольном режиме). */
    private final Listener listener;

    /** Источник случайности (передаётся извне для тестируемости/повторяемости). */
    private final Random rnd;

    /** Текущая колода. */
    private final Deck deck;

    /** Козырная масть текущей партии. */
    private final Suit trump;

    /** Игрок 1 (человек или бот). */
    private final Player p1;

    /** Игрок 2 (бот). */
    private final Player p2;

    /** Текущий атакующий. */
    private Player attacker;

    /** Текущий защищающийся. */
    private Player defender;

    /** Карты на столе (пары атака/защита). */
    private final Table table = new Table();

    /** Текущая фаза хода/раунда. */
    private GamePhase phase = GamePhase.ATTACK;

    /** Максимум пар (атак) в раунде, зависит от карт у защищающегося (и лимита 6). */
    private int trickMaxPairs;

    /** Итог игры. */
    private GameResult result = GameResult.IN_PROGRESS;

    public GameEngine(Player p1, Player p2, int deckCount, int startHand, Random rnd, Listener listener) {
        this.p1 = Objects.requireNonNull(p1);
        this.p2 = Objects.requireNonNull(p2);
        this.rnd = Objects.requireNonNull(rnd);
        this.listener = listener;

        this.deck = new Deck(deckCount, rnd);
        this.trump = deck.trumpSuit();

        // кто первый атакует — случайно
        attacker = rnd.nextBoolean() ? p1 : p2;
        defender = (attacker == p1) ? p2 : p1;

        dealUpTo(startHand, attacker, defender);
        beginNewTrick();

        notifyState();
        notifyInfo("Козырь: " + trump.display() + " (" + deck.trumpCard().display() + ")");
    }

    /**
     * @return текущая козырная масть
     */
    public Suit trump() {
        return trump;
    }

    /**
     * @return колода (для доступа к козырной карте и проверок)
     */
    public Deck deck() {
        return deck;
    }

    /**
     * @return текущий стол (пары атака/защита)
     */
    public Table table() {
        return table;
    }

    /**
     * @return текущая фаза игры
     */
    public GamePhase phase() {
        return phase;
    }

    /**
     * @return текущий атакующий игрок
     */
    public Player attacker() {
        return attacker;
    }

    /**
     * @return текущий защищающийся игрок
     */
    public Player defender() {
        return defender;
    }

    /**
     * @return результат игры (если игра закончена)
     */
    public GameResult result() {
        return result;
    }

    /**
     * Проверяет, нужен ли сейчас ход человека (в интерактивном режиме).
     *
     * @return true, если сейчас ожидается действие человека
     */
    public boolean isHumanTurnNeeded() {
        if (phase == GamePhase.GAME_OVER) return false;
        if (phase == GamePhase.ATTACK) return attacker.id() == PlayerId.HUMAN;
        if (phase == GamePhase.DEFENSE) return defender.id() == PlayerId.HUMAN;
        if (phase == GamePhase.THROW_AFTER_TAKE) return attacker.id() == PlayerId.HUMAN;
        return false;
    }
    /**
     * Принудительно завершает игру по таймеру.
     *
     * @param humanPresent true, если в игре участвует человек (тогда ему ставится поражение)
     */
    public void forceTimeout(boolean humanPresent) {
        if (phase == GamePhase.GAME_OVER) return;
        if (humanPresent) {
            result = GameResult.HUMAN_LOSE;
            notifyInfo("⏰ Таймаут: игрок проиграл (одиночная игра).");
        } else {
            result = GameResult.DRAW;
            notifyInfo("⏰ Таймаут: ничья (наблюдатель, боты).");
        }
        phase = GamePhase.GAME_OVER;
        notifyState();
    }

    /**
     * Ход человека-атакующего: положить атакующую карту на стол.
     *
     * @param c карта из руки
     * @return true, если ход принят
     */
    public boolean humanAttack(Card c) {
        if (phase != GamePhase.ATTACK) return false;
        if (attacker.id() != PlayerId.HUMAN) return false;

        if (!attacker.hand().contains(c)) return fail("У тебя нет такой карты.");
        if (!Rules.canAttackWith(c, table, trickMaxPairs))
            return fail("Нельзя так атаковать: только по достоинствам на столе и не больше лимита.");
        if (!canAddMoreAttacksNow())
            return fail("Нельзя подкинуть: у соперника не хватает карт для защиты.");

        attacker.removeFromHand(c);
        table.addAttack(c);
        notifyInfo("Вы положили: " + c.display());

        // Если это самая первая карта в раунде — пусть защитник защищается
        if (table.size() == 1 && table.unbeatenPairs().size() == 1) {
            phase = GamePhase.DEFENSE;
        }
        notifyState();
        return true;
    }

    /**
     * "Закончить атаку"
     * - если есть непобитые карты -> просто отдаём ход защитнику (фаза DEFENSE)
     * - если всё побито -> ЗАВЕРШАЕМ РАУНД (сброс, добор, смена ролей)
     */
    public boolean humanEndAttack() {
        if (phase != GamePhase.ATTACK) return false;
        if (attacker.id() != PlayerId.HUMAN) return false;
        if (table.size() == 0) return fail("Сначала положите хотя бы одну карту.");

        if (table.allBeaten()) {
            endTrickSuccessfulDefense();
        } else {
            phase = GamePhase.DEFENSE;
            notifyState();
        }
        return true;
    }
    /**
     * Ход человека-защитника: побить выбранную атакующую карту.
     *
     * @param pairIndex индекс пары на столе (какую атаку бьём)
     * @param defenseCard карта защиты из руки
     * @return true, если ход принят
     */

    public boolean humanDefend(int pairIndex, Card defenseCard) {
        if (phase != GamePhase.DEFENSE) return false;
        if (defender.id() != PlayerId.HUMAN) return false;
        if (pairIndex < 0 || pairIndex >= table.pairs().size())
            return fail("Неверный выбор атакующей карты.");

        TablePair pair = table.pairs().get(pairIndex);
        if (pair.isBeaten()) return fail("Эта карта уже побита.");
        if (!defender.hand().contains(defenseCard)) return fail("У тебя нет такой карты.");
        if (!Rules.canBeat(pair.attack(), defenseCard, trump)) return fail("Этой картой нельзя побить.");

        defender.removeFromHand(defenseCard);
        pair.setDefense(defenseCard);
        notifyInfo("Вы побили: " + pair.attack().display() + " картой " + defenseCard.display());

        // если всё побито — НЕ заканчиваем раунд сразу (даём атакующему шанс подкинуть/закончить)
        if (table.allBeaten()) {
            phase = GamePhase.ATTACK;
        }
        notifyState();
        return true;
    }
    /**
     * Попытка перевода: защитник кладёт карту того же достоинства (пока ничего не побито).
     *
     * @param transferCard карта из руки
     * @return true, если перевод удался
     */

    public boolean humanTransfer(Card transferCard) {
        if (phase != GamePhase.DEFENSE) return false;
        if (defender.id() != PlayerId.HUMAN) return false;
        if (!defender.hand().contains(transferCard)) return fail("У тебя нет такой карты.");

        boolean can = Rules.canTransferWith(transferCard, table, table.anyBeaten(), trickMaxPairs);
        if (!can)
            return fail("Нельзя перевести этой картой (перевод только до первого побития и по совп. достоинству).");

        defender.removeFromHand(transferCard);
        table.addAttack(transferCard);
        notifyInfo("Вы перевели ход: " + transferCard.display());


        Player oldAttacker = attacker;
        attacker = defender;
        defender = oldAttacker;

        trickMaxPairs = Math.min(6, defender.hand().size());

        phase = GamePhase.DEFENSE;
        notifyState();
        return true;
    }
    /**
     * Действие защитника: взять карты со стола (переход в подкид после взятия).
     *
     * @return true, если действие принято
     */

    public boolean humanTake() {
        if (phase != GamePhase.DEFENSE) return false;
        if (defender.id() != PlayerId.HUMAN) return false;

        notifyInfo("Вы решили взять карты.");
        phase = GamePhase.THROW_AFTER_TAKE;
        notifyState();
        return true;
    }
    /**
     * Действие атакующего после того, как защитник решил взять: подкинуть карту по достоинству.
     *
     * @param c карта из руки
     * @return true, если подкид принят
     */

    public boolean humanThrowAfterTake(Card c) {
        if (phase != GamePhase.THROW_AFTER_TAKE) return false;
        if (attacker.id() != PlayerId.HUMAN) return false;
        if (!attacker.hand().contains(c)) return fail("У тебя нет такой карты.");
        if (!Rules.canAttackWith(c, table, trickMaxPairs))
            return fail("Нельзя подкинуть: не совпадает достоинство/лимит.");

        attacker.removeFromHand(c);
        table.addAttack(c);
        notifyInfo("Вы подкинули: " + c.display());
        notifyState();
        return true;
    }
    /**
     * Завершает подкид после взятия и раздаёт добор.
     *
     * @return true, если действие принято
     */

    public boolean humanFinishThrowAfterTake() {
        if (phase != GamePhase.THROW_AFTER_TAKE) return false;
        if (attacker.id() != PlayerId.HUMAN) return false;

        takeTableToDefender();
        resolveEndOfTrickDealAfterTake();
        notifyState();
        return true;
    }

    /**
     * Делает один шаг логики бота (для пошагового отображения в UI и наблюдателе).
     */
    public void playBotOneStep() {
        if (phase == GamePhase.GAME_OVER) return;
        if (isHumanTurnNeeded()) return;

        if (phase == GamePhase.ATTACK) botAttackStep();
        else if (phase == GamePhase.DEFENSE) botDefenseStep();
        else if (phase == GamePhase.THROW_AFTER_TAKE) botThrowAfterTakeStep();
        else if (phase == GamePhase.ROUND_RESOLVE) resolveRound();

        checkForGameOver();
    }

    private void beginNewTrick() {
        table.clear();
        trickMaxPairs = Math.min(6, defender.hand().size());
        phase = GamePhase.ATTACK;
    }

    /**
     * Можно ли прямо сейчас добавить ещё одну атакующую карту.
     *
     * Ограничения:
     * 1) Общее число атакующих карт не больше лимита на раунд (trickMaxPairs).
     * 2) Защитнику должно хватать карт в руке, чтобы теоретически иметь возможность отбиваться
     *    от новых непобитых карт.
     *
     * @return true, если можно добавить ещё одну атакующую карту
     */
    private boolean canAddMoreAttacksNow() {
        if (table.size() >= trickMaxPairs) return false;
        int unbeaten = table.unbeatenPairs().size();
        return defender.hand().size() > unbeaten;
    }

    private void botAttackStep() {
        BotPlayer bot = (BotPlayer) attacker;
        bot.sortHand(trump);

        if (table.size() == 0) {
            if (!canAddMoreAttacksNow()) return;
            Card c = chooseLowestAttack(bot.hand());
            if (c == null) return;

            attacker.removeFromHand(c);
            table.addAttack(c);
            notifyInfo(attacker.name() + " атакует: " + c.display());
            phase = GamePhase.DEFENSE;
            notifyState();
            return;
        }

        if (table.allBeaten()) {
            if (!canAddMoreAttacksNow()) {
                notifyInfo(attacker.name() + " заканчивает атаку. Отбой.");
                endTrickSuccessfulDefense();
                return;
            }
            Card toThrow = chooseThrowCard(attacker.hand());
            if (toThrow != null
                    && Rules.canAttackWith(toThrow, table, trickMaxPairs)
                    && canAddMoreAttacksNow()
                    && rnd.nextDouble() < 0.55) {
                attacker.removeFromHand(toThrow);
                table.addAttack(toThrow);
                notifyInfo(attacker.name() + " подкидывает: " + toThrow.display());
                phase = GamePhase.DEFENSE;
                notifyState();
                return;
            }

            notifyInfo(attacker.name() + " заканчивает атаку. Отбой.");
            endTrickSuccessfulDefense();
            return;
        }

        phase = GamePhase.DEFENSE;
        notifyState();
    }

    private void botDefenseStep() {
        BotPlayer bot = (BotPlayer) defender;
        bot.sortHand(trump);

        if (table.allBeaten()) {
            phase = GamePhase.ATTACK;
            notifyState();
            return;
        }

        if (!table.anyBeaten()) {
            Card transfer = chooseTransferCard(defender.hand());
            if (transfer != null && rnd.nextDouble() < 0.45) {
                defender.removeFromHand(transfer);
                table.addAttack(transfer);
                notifyInfo(defender.name() + " переводит: " + transfer.display());

                Player oldAttacker = attacker;
                attacker = defender;
                defender = oldAttacker;

                trickMaxPairs = Math.min(6, defender.hand().size());
                phase = GamePhase.DEFENSE;
                notifyState();
                return;
            }
        }

        TablePair target = null;
        for (TablePair p : table.pairs()) {
            if (!p.isBeaten()) { target = p; break; }
        }
        if (target == null) {
            phase = GamePhase.ATTACK;
            notifyState();
            return;
        }

        Card beat = chooseCheapestBeat(defender.hand(), target.attack());
        if (beat == null) {
            notifyInfo(defender.name() + " не может отбиться и берёт.");
            phase = GamePhase.THROW_AFTER_TAKE;
            notifyState();
            return;
        }

        defender.removeFromHand(beat);
        target.setDefense(beat);
        notifyInfo(defender.name() + " бьёт " + target.attack().display() + " картой " + beat.display());

        if (table.allBeaten()) {
            phase = GamePhase.ATTACK;
        }
        notifyState();
    }

    private void botThrowAfterTakeStep() {
        BotPlayer bot = (BotPlayer) attacker;
        bot.sortHand(trump);

        int throwsDone = 0;
        while (true) {
            Card toThrow = chooseThrowCard(attacker.hand());
            if (toThrow == null) break;
            if (!Rules.canAttackWith(toThrow, table, trickMaxPairs)) break;

            if (throwsDone >= 1 && rnd.nextDouble() < 0.55) break;

            attacker.removeFromHand(toThrow);
            table.addAttack(toThrow);
            notifyInfo(attacker.name() + " подкидывает: " + toThrow.display());
            throwsDone++;

            if (table.size() >= trickMaxPairs) break;
        }

        takeTableToDefender();
        resolveEndOfTrickDealAfterTake();
        notifyState();
    }

    private void takeTableToDefender() {
        for (Card c : table.allCards()) defender.addToHand(c);
        notifyInfo(defender.name() + " забирает карты со стола.");
        table.clear();
    }

    private void endTrickSuccessfulDefense() {
        notifyInfo("Сброс со стола.");
        table.clear();

        phase = GamePhase.ROUND_RESOLVE;
        resolveRound();

        Player oldAttacker = attacker;
        attacker = defender;
        defender = oldAttacker;

        beginNewTrick();
        notifyState();
    }

    private void resolveEndOfTrickDealAfterTake() {
        phase = GamePhase.ROUND_RESOLVE;
        resolveRound();

        beginNewTrick();
    }

    private void resolveRound() {
        dealUpTo(6, attacker, defender);
        checkForGameOver();
    }

    private void dealUpTo(int targetHand, Player first, Player second) {
        while (!deck.isEmpty() && first.hand().size() < targetHand) first.addToHand(deck.draw());
        while (!deck.isEmpty() && second.hand().size() < targetHand) second.addToHand(deck.draw());
    }

    private Card chooseLowestAttack(List<Card> hand) {
        Card best = null;
        for (Card c : hand) {
            if (best == null) best = c;
            else if (attackValue(c) < attackValue(best)) best = c;
        }
        return best;
    }

    private int attackValue(Card c) {
        int trumpPenalty = (c.suit() == trump) ? 100 : 0;
        return trumpPenalty + c.rank().power();
    }

    private Card chooseCheapestBeat(List<Card> hand, Card attack) {
        Card best = null;
        for (Card c : hand) {
            if (!Rules.canBeat(attack, c, trump)) continue;
            if (best == null) best = c;
            else if (defenseValue(c) < defenseValue(best)) best = c;
        }
        return best;
    }

    private int defenseValue(Card c) {
        int trumpPenalty = (c.suit() == trump) ? 50 : 0;
        return trumpPenalty + c.rank().power();
    }

    private Card chooseThrowCard(List<Card> hand) {
        if (table.size() == 0) return null;
        Set<model.Rank> ranks = table.ranksOnTable();

        Card best = null;
        for (Card c : hand) {
            if (!ranks.contains(c.rank())) continue;
            if (best == null) best = c;
            else if (attackValue(c) < attackValue(best)) best = c;
        }
        return best;
    }

    private Card chooseTransferCard(List<Card> hand) {
        if (table.anyBeaten() || table.size() == 0) return null;
        for (Card c : hand) {
            if (Rules.canTransferWith(c, table, false, trickMaxPairs)) return c;
        }
        return null;
    }

    private void checkForGameOver() {
        if (phase == GamePhase.GAME_OVER) return;

        boolean deckEmpty = deck.isEmpty();
        boolean p1Empty = p1.hand().isEmpty();
        boolean p2Empty = p2.hand().isEmpty();

        if (deckEmpty && (p1Empty || p2Empty)) {
            if (p1Empty && p2Empty) result = GameResult.DRAW;
            else if (p1Empty) result = (p1.id() == PlayerId.HUMAN) ? GameResult.HUMAN_WIN : GameResult.HUMAN_LOSE;
            else result = (p2.id() == PlayerId.HUMAN) ? GameResult.HUMAN_WIN : GameResult.HUMAN_LOSE;

            phase = GamePhase.GAME_OVER;
            notifyState();
        }
    }

    private boolean fail(String msg) {
        notifyInfo("⚠ " + msg);
        notifyState();
        return false;
    }

    private void notifyState() {
        if (listener != null) listener.onStateChanged();
    }

    private void notifyInfo(String msg) {
        if (listener != null) listener.onInfoMessage(msg);
    }
}
