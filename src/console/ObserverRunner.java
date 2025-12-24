package console;

import config.Config;
import logic.*;

import java.util.Random;

/**
 * Режим "Я наблюдатель": бот vs бот в консоли, без UI.
 */
public final class ObserverRunner {

    /**
     * Запускает режим наблюдателя: бот vs бот в консоли без участия человека.
     *
     * <p>Игра выполняется пошагово (через {@link GameEngine#playBotOneStep()}),
     * а при превышении таймаута из конфига объявляется ничья.</p>
     */
    public static void run() {
        Random rnd = new Random();

        BotPlayer bot1 = new BotPlayer(PlayerId.BOT, "Бот-А", rnd);
        BotPlayer bot2 = new BotPlayer(PlayerId.BOT2, "Бот-Б", rnd);

        final long timeoutMs = Config.timeoutMinutes() * 60_000L;
        final long start = System.currentTimeMillis();

        GameEngine engine = new GameEngine(
                bot1, bot2,
                Config.decks(),
                Config.startHand(),
                rnd,
                new GameEngine.Listener() {
                    @Override public void onStateChanged() { }
                    @Override public void onInfoMessage(String msg) {
                        System.out.println(msg);
                    }
                }
        );

        System.out.println("=== Наблюдатель: переводной дурак (бот vs бот) ===");
        System.out.println("Козырь: " + engine.trump().display());
        System.out.println("-----------------------------------------------");

        while (engine.phase() != GamePhase.GAME_OVER) {
            if (System.currentTimeMillis() - start > timeoutMs) {
                engine.forceTimeout(false); // в наблюдателе — ничья
                break;
            }

            engine.playBotOneStep();

            try { Thread.sleep(Config.observerTickMs()); } catch (InterruptedException ignored) {}
        }

        System.out.println("-----------------------------------------------");

        String winnerText;
        if (engine.result() == GameResult.DRAW) {
            winnerText = "🤝 Ничья";
        } else if (bot1.hand().isEmpty() && bot2.hand().isEmpty()) {
            winnerText = "🤝 Ничья";
        } else if (bot1.hand().isEmpty()) {
            winnerText = "🏆 Победил " + bot1.name();
        } else if (bot2.hand().isEmpty()) {
            winnerText = "🏆 Победил " + bot2.name();
        } else {
            winnerText = "Игра окончена.";
        }

        System.out.println(winnerText);
    }

    private ObserverRunner() {}
}
