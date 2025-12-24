package logic;

/**
 * Итог игры.
 */
public enum GameResult {
    /** Игрок-человек победил. */
    HUMAN_WIN,
    /** Игрок-человек проиграл. */
    HUMAN_LOSE,
    /** Ничья (например, по таймеру в режиме наблюдателя). */
    DRAW,
    /** Игра ещё идёт. */
    IN_PROGRESS
}
