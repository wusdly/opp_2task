package logic;

/**
 * Идентификаторы игроков.
 * HUMAN используется в интерактивной игре, BOT/BOT2 - для AI.
 */
public enum PlayerId {
    HUMAN,
    BOT,
    /** Второй бот для режима наблюдателя (бот vs бот). */
    BOT2
}
