import console.ObserverRunner;
import ui.GameFrame;

import javax.swing.*;
import java.util.Scanner;

/**
 * Точка входа в программу.
 * Запуск:
 * 1) Ввод "Хочу играть!" -> интерактивный режим (Swing UI).
 * 2) Ввод "Я наблюдатель" -> не интерактивный режим.
 */
public class Main {

    /**
     * Запрашивает режим у пользователя и запускает нужный сценарий.
     *
     * @param args аргументы командной строки (в этом задании не используются)
     */
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        System.out.println("Введите режим: \"Хочу играть!\" или \"Я наблюдатель\"");
        String line = "";
        try {
            if (sc.hasNextLine()) line = sc.nextLine().trim();
        } catch (Exception ignored) {}

        if ("Хочу играть!".equalsIgnoreCase(line)) {
            SwingUtilities.invokeLater(GameFrame::new);
        } else if ("Я наблюдатель".equalsIgnoreCase(line)) {
            ObserverRunner.run();
        } else {
            System.out.println("Команда не распознана. Допустимо: \"Хочу играть!\" или \"Я наблюдатель\".");
            System.out.println("По умолчанию запускаю наблюдателя.");
            ObserverRunner.run();
        }
    }
}
