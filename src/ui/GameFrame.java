package ui;

import config.Config;
import logic.*;
import model.Card;

import javax.swing.*;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Random;

/**
 * Главное окно интерактивной игры (Swing).
 * Пользователь кликает по своим картам и кнопкам действий.
 */
public final class GameFrame extends JFrame implements GameEngine.Listener {

    /** Строка состояния (фаза игры, результат). */
    private final JLabel status = new JLabel(" ");
    /** Информационные сообщения (ошибки/ходы). */
    private final JLabel info = new JLabel(" ");
    /** Отображение таймера. */
    private final JLabel timerLabel = new JLabel(" ");
    /** Счётчик карт у бота. */
    private final JLabel botCount = new JLabel(" ");
    /** Отображение козыря и козырной карты. */
    private final JLabel trumpLabel = new JLabel(" ");

    /** Панель стола (пары атака/защита). */
    private final JPanel tablePanel = new JPanel();
    /** Панель руки человека. */
    private final JPanel handPanel = new JPanel();

    /** Кнопка "Закончить атаку". */
    private final JButton endAttackBtn = new JButton("Закончить атаку");
    /** Кнопка "Взять" (когда игрок защищается). */
    private final JButton takeBtn = new JButton("Взять");
    /** Кнопка завершения подкида после взятия. */
    private final JButton finishThrowBtn = new JButton("Отдать (закончить подкид)");

    /** Игровой движок (правила и состояние). */
    private GameEngine engine;

    /** Индекс выбранной атакующей карты на столе (для побития). */
    private int selectedAttackIndex = -1;

    /** Время старта текущей партии (для таймера). */
    private Instant startTime = Instant.now();
    /** Таймаут партии в секундах. */
    private final int timeoutSeconds = Config.timeoutMinutes() * 60;

    /** Swing-таймер для обновления таймера и хода бота. */
    private final javax.swing.Timer swingTimer;

    // чтобы бот не "телепортировал" ходы, а ходил шагами
    /** Чтобы бот делал шаги с задержкой, а не моментально. */
    private long lastBotStepMs = 0;

    public GameFrame() {
        super("Переводной дурак (Swing)");

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(900, 650);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // ===== Верх =====
        JPanel top = new JPanel(new GridLayout(3, 1));
        status.setHorizontalAlignment(SwingConstants.CENTER);
        info.setHorizontalAlignment(SwingConstants.CENTER);
        trumpLabel.setHorizontalAlignment(SwingConstants.CENTER);

        JPanel topRow = new JPanel(new BorderLayout());
        topRow.add(botCount, BorderLayout.WEST);
        topRow.add(trumpLabel, BorderLayout.CENTER);
        topRow.add(timerLabel, BorderLayout.EAST);

        top.add(topRow);
        top.add(status);
        top.add(info);
        add(top, BorderLayout.NORTH);

        // ===== Центр: стол =====
        tablePanel.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 10));
        tablePanel.setBorder(BorderFactory.createTitledBorder("Стол (атака сверху, защита снизу)"));
        add(new JScrollPane(tablePanel), BorderLayout.CENTER);

        // ===== Низ: рука + кнопки =====
        JPanel bottom = new JPanel(new BorderLayout());

        handPanel.setLayout(new FlowLayout(FlowLayout.CENTER, 6, 6));
        handPanel.setBorder(BorderFactory.createTitledBorder("Ваша рука (клик по карте)"));
        bottom.add(new JScrollPane(handPanel), BorderLayout.CENTER);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 6));

        endAttackBtn.addActionListener(this::onEndAttack);
        takeBtn.addActionListener(this::onTake);
        finishThrowBtn.addActionListener(this::onFinishThrow);

        JButton newGameBtn = new JButton("Новая игра");
        newGameBtn.addActionListener(e -> restart());

        JButton exitBtn = new JButton("Выход");
        exitBtn.addActionListener(e -> System.exit(0));

        controls.add(endAttackBtn);
        controls.add(takeBtn);
        controls.add(finishThrowBtn);
        controls.add(newGameBtn);
        controls.add(exitBtn);

        bottom.add(controls, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        // ===== Старт =====
        restart();

        swingTimer = new javax.swing.Timer(200, e -> tick());
        swingTimer.start();

        setVisible(true);
    }

    /**
     * Запускает новую партию (новый движок, сброс таймера).
     */
    private void restart() {
        startTime = Instant.now();      // сброс таймера
        lastBotStepMs = 0;
        selectedAttackIndex = -1;

        Random rnd = new Random();
        HumanPlayer human = new HumanPlayer("Игрок");
        BotPlayer bot = new BotPlayer(PlayerId.BOT, "Бот", rnd);

        engine = new GameEngine(human, bot, Config.decks(), Config.startHand(), rnd, this);
        refreshUI();
    }

    /**
     * Периодическое обновление: таймер + шаг бота.
     */
    private void tick() {
        tickTimer();

        if (engine == null) return;
        if (engine.phase() == GamePhase.GAME_OVER) return;

        // бот ходит пошагово
        if (!engine.isHumanTurnNeeded()) {
            long now = System.currentTimeMillis();
            if (now - lastBotStepMs > 550) {
                lastBotStepMs = now;
                engine.playBotOneStep();
            }
        }
    }

    /**
     * Проверяет и обновляет таймер.
     * По истечению времени завершает игру.
     */
    private void tickTimer() {
        if (engine == null) return;
        if (engine.phase() == GamePhase.GAME_OVER) return;

        long passed = Duration.between(startTime, Instant.now()).getSeconds();
        long left = Math.max(0, timeoutSeconds - passed);
        timerLabel.setText("⏱ Осталось: " + (left / 60) + "м " + (left % 60) + "с");

        if (left <= 0) {
            engine.forceTimeout(true); // одиночная игра -> проигрыш
            refreshUI();
            JOptionPane.showMessageDialog(this, "⏰ Время вышло. Поражение (одиночная игра).");
        }
    }
    /**
     * Вызывается движком при изменении состояния.
     * Обновляет интерфейс на EDT потоке Swing.
     */

    @Override
    public void onStateChanged() {
        SwingUtilities.invokeLater(this::refreshUI);
    }
    /**
     * Вызывается движком для вывода информационных сообщений.
     *
     * @param msg текст сообщения
     */

    @Override
    public void onInfoMessage(String msg) {
        SwingUtilities.invokeLater(() -> info.setText(msg));
    }

    /**
     * Перерисовывает стол и руку по текущему состоянию движка.
     */
    private void refreshUI() {
        if (engine == null) return;

        trumpLabel.setText("Козырь: " + engine.trump().display()
                + " | Козырная карта: " + engine.deck().trumpCard().display());

        if (engine.phase() == GamePhase.GAME_OVER) {
            String r;
            switch (engine.result()) {
                case HUMAN_WIN:
                    r = "🏆 Победа игрока!";
                    break;
                case HUMAN_LOSE:
                    r = "💀 Поражение игрока.";
                    break;
                case DRAW:
                    r = "🤝 Ничья.";
                    break;
                default:
                    r = "Игра окончена.";
                    break;
            }
            status.setText(r);
        } else {
            String whoAtk = (engine.attacker().id() == PlayerId.HUMAN) ? "Вы" : engine.attacker().name();
            String whoDef = (engine.defender().id() == PlayerId.HUMAN) ? "Вы" : engine.defender().name();

            String phaseText;
            switch (engine.phase()) {
                case ATTACK:
                    phaseText = "Атака: " + whoAtk + " (кликайте карту / закончить).";
                    break;
                case DEFENSE:
                    phaseText = "Защита: " + whoDef + " (бейте/переводите/берите).";
                    break;
                case THROW_AFTER_TAKE:
                    phaseText = "Подкид после взятия: " + whoAtk + " (можно подкинуть / отдать).";
                    break;
                default:
                    phaseText = "…";
                    break;
            }
            status.setText(phaseText);
        }

        botCount.setText("Карты бота: " + getBotHandSize());

        endAttackBtn.setEnabled(engine.phase() == GamePhase.ATTACK
                && engine.attacker().id() == PlayerId.HUMAN
                && engine.table().size() > 0);

        takeBtn.setEnabled(engine.phase() == GamePhase.DEFENSE
                && engine.defender().id() == PlayerId.HUMAN);

        finishThrowBtn.setEnabled(engine.phase() == GamePhase.THROW_AFTER_TAKE
                && engine.attacker().id() == PlayerId.HUMAN);

        // ===== стол =====
        tablePanel.removeAll();
        List<TablePair> pairs = engine.table().pairs();
        for (int i = 0; i < pairs.size(); i++) {
            TablePair p = pairs.get(i);
            JPanel pairPanel = new JPanel(new GridLayout(2, 1, 2, 2));
            pairPanel.setBorder(BorderFactory.createTitledBorder("#" + (i + 1)));

            JLabel atk = clickableAttackLabel(p.attack().display(), i);
            JLabel def = new JLabel(p.defense() == null ? "(не побито)" : p.defense().display(), SwingConstants.CENTER);
            def.setOpaque(true);
            def.setBackground(Color.WHITE);
            def.setBorder(new LineBorder(Color.GRAY));

            pairPanel.add(atk);
            pairPanel.add(def);
            tablePanel.add(pairPanel);
        }
        if (pairs.isEmpty()) tablePanel.add(new JLabel("Стол пуст."));
        tablePanel.revalidate();
        tablePanel.repaint();

        // ===== рука =====
        handPanel.removeAll();
        List<Card> humanHand = getHumanHand();
        for (Card c : humanHand) {
            JButton b = new JButton(c.display());
            b.setPreferredSize(new Dimension(190, 45));
            b.addActionListener(e -> onHumanCardClick(c));
            handPanel.add(b);
        }
        if (humanHand.isEmpty()) handPanel.add(new JLabel("Нет карт."));
        handPanel.revalidate();
        handPanel.repaint();
    }

    private JLabel clickableAttackLabel(String text, int pairIndex) {
        JLabel l = new JLabel(text, SwingConstants.CENTER);
        l.setOpaque(true);
        l.setBackground(new Color(245, 245, 245));
        l.setBorder(new LineBorder(Color.BLACK));
        l.setPreferredSize(new Dimension(210, 45));

        if (pairIndex == selectedAttackIndex) {
            l.setBorder(new LineBorder(Color.RED, 2));
        }

        l.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if (engine.phase() == GamePhase.DEFENSE && engine.defender().id() == PlayerId.HUMAN) {
                    selectedAttackIndex = pairIndex;
                    refreshUI();
                }
            }
        });
        return l;
    }

    /**
     * Обработка клика по карте в руке человека.
     * В зависимости от фазы это атака/защита/перевод/подкид.
     */
    private void onHumanCardClick(Card c) {
        try {
            if (engine.phase() == GamePhase.GAME_OVER) return;

            if (engine.phase() == GamePhase.ATTACK && engine.attacker().id() == PlayerId.HUMAN) {
                engine.humanAttack(c);
                return;
            }

            if (engine.phase() == GamePhase.THROW_AFTER_TAKE && engine.attacker().id() == PlayerId.HUMAN) {
                engine.humanThrowAfterTake(c);
                return;
            }

            if (engine.phase() == GamePhase.DEFENSE && engine.defender().id() == PlayerId.HUMAN) {

                // если выбрана конкретная атака на столе — это "бить"
                if (selectedAttackIndex >= 0) {
                    engine.humanDefend(selectedAttackIndex, c);
                    selectedAttackIndex = -1;
                    return;
                }

                // иначе — попытка "перевести"
                boolean transferred = engine.humanTransfer(c);
                if (transferred) return;

                JOptionPane.showMessageDialog(this,
                        "Чтобы побить — выберите атакующую карту на столе (клик по атаке), затем карту из руки.\n" +
                                "Чтобы перевести — кликните карту нужного достоинства, НЕ выбирая атаку.");
            }

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Ошибка хода: " + ex.getMessage());
        }
    }

    /** Обработчик кнопки "Закончить атаку". */
    private void onEndAttack(ActionEvent e) {
        try {
            engine.humanEndAttack();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Ошибка: " + ex.getMessage());
        }
    }

    /** Обработчик кнопки "Взять". */
    private void onTake(ActionEvent e) {
        try {
            engine.humanTake();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Ошибка: " + ex.getMessage());
        }
    }

    /** Обработчик кнопки завершения подкида. */
    private void onFinishThrow(ActionEvent e) {
        try {
            engine.humanFinishThrowAfterTake();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Ошибка: " + ex.getMessage());
        }
    }

    private int getBotHandSize() {
        if (engine.attacker().id() == PlayerId.BOT || engine.attacker().id() == PlayerId.BOT2) return engine.attacker().hand().size();
        if (engine.defender().id() == PlayerId.BOT || engine.defender().id() == PlayerId.BOT2) return engine.defender().hand().size();
        return 0;
    }

    private List<Card> getHumanHand() {
        if (engine.attacker().id() == PlayerId.HUMAN) return engine.attacker().hand();
        return engine.defender().hand();
    }
}
