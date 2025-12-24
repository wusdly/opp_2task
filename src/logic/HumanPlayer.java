package logic;

/**
 * Игрок-человек.
 * Логика ходов человека реализуется через UI/консоль, а не внутри этого класса.
 */
public final class HumanPlayer extends AbstractPlayer {
    public HumanPlayer(String name) {
        super(PlayerId.HUMAN, name);
    }
}
