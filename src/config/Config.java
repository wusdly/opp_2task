package config;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * Чтение настроек из файла конфигурации.
 * Файл: resources/config.properties
 * Если файл не найден, используются значения по умолчанию.
 */
public final class Config {

    /** Путь к файлу при запуске из IDE (working dir = корень проекта). */
    private static final String FILE_PATH = "resources/config.properties";

    /** Путь к файлу при запуске из jar/classpath. */
    private static final String CLASSPATH_PATH = "/config.properties";

    /** Загруженные свойства. */
    private static final Properties P = new Properties();

    static {
        boolean loaded = false;

        try (InputStream in = Config.class.getResourceAsStream(CLASSPATH_PATH)) {
            if (in != null) {
                P.load(new InputStreamReader(in, StandardCharsets.UTF_8));
                loaded = true;
            }
        } catch (Exception ignored) { }

        if (!loaded) {
            try (InputStream in = new FileInputStream(FILE_PATH)) {
                P.load(new InputStreamReader(in, StandardCharsets.UTF_8));
            } catch (Exception e) {
                System.out.println("⚠ Не удалось загрузить config.properties, используются значения по умолчанию.");
            }
        }
    }

    private Config() {}

    /**
     * @return таймаут игры в минутах (по умолчанию 5)
     */
    public static int timeoutMinutes() {
        return getInt("game.timeout.minutes", 5);
    }

    /**
     * @return сколько карт раздать каждому игроку в начале (по умолчанию 6)
     */
    public static int startHand() {
        return getInt("game.start.hand", 6);
    }

    /**
     * @return количество колод (по умолчанию 1)
     */
    public static int decks() {
        return getInt("game.decks", 1);
    }

    /**
     * @return задержка (мс) между шагами ботов в режиме наблюдателя
     */
    public static int observerTickMs() {
        return getInt("observer.tick.ms", 250);
    }

    /**
     * Безопасно читает int из properties.
     *
     * @param key ключ
     * @param def значение по умолчанию
     * @return int из настроек или def
     */
    private static int getInt(String key, int def) {
        try {
            return Integer.parseInt(P.getProperty(key, String.valueOf(def)).trim());
        } catch (Exception e) {
            return def;
        }
    }
}
