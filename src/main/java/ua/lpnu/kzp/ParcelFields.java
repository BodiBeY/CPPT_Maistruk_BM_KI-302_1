package ua.lpnu.kzp;

import java.util.Optional;

/**
 * Розбиває та перевіряє один рядок CSV про доставлення посилки.
 *
 * <p>Формат рядка (варіант 15):
 * {@code id;weightKg;city;deliveryDays;express}, наприклад
 * {@code UA-1001;2.50;Львів;2;false}. У лабораторній роботі № 2 масив полів
 * буде замінено власним класом запису.
 */
public final class ParcelFields {

    /** Кількість полів у коректному рядку. */
    public static final int FIELD_COUNT = 5;
    /** Індекс поля ідентифікатора посилки. */
    public static final int ID = 0;
    /** Індекс поля ваги в кілограмах. */
    public static final int WEIGHT_KG = 1;
    /** Індекс поля міста призначення. */
    public static final int CITY = 2;
    /** Індекс поля терміну доставлення в днях. */
    public static final int DELIVERY_DAYS = 3;
    /** Індекс поля ознаки експрес-доставлення. */
    public static final int EXPRESS = 4;

    private static final String SEPARATOR = ";";

    /* Забороняє створення екземплярів службового класу. */
    private ParcelFields() {
    }

    /**
     * Розбиває рядок на поля та прибирає пробіли навколо кожного поля.
     *
     * <p>Другий аргумент {@code -1} у {@link String#split(String, int)} зберігає
     * порожні поля в кінці рядка, тому {@code "a;b;"} дає три поля, а не два.
     *
     * @param line рядок вхідного файла
     * @return масив полів (може мати будь-яку довжину)
     */
    public static String[] split(String line) {
        String[] fields = line.split(SEPARATOR, -1);
        for (int i = 0; i < fields.length; i++) {
            fields[i] = fields[i].strip();
        }
        return fields;
    }

    /**
     * Перевіряє рядок і повертає причину помилки, якщо рядок некоректний.
     *
     * <p>Перевірки виконуються в такому порядку: порожній рядок, кількість полів,
     * обов'язкові текстові поля, вага, термін доставлення, ознака express.
     * Повертається перша знайдена причина.
     *
     * @param line рядок вхідного файла
     * @return {@link Optional#empty()} для коректного рядка або текст причини
     */
    public static Optional<String> validate(String line) {
        if (line.isBlank()) {
            return Optional.of("порожній рядок");
        }
        String[] fields = split(line);
        if (fields.length != FIELD_COUNT) {
            return Optional.of("очікується %d полів, отримано %d"
                    .formatted(FIELD_COUNT, fields.length));
        }
        if (fields[ID].isEmpty()) {
            return Optional.of("порожнє поле id");
        }
        if (fields[CITY].isEmpty()) {
            return Optional.of("порожнє поле city");
        }
        Optional<String> weightError = checkWeight(fields[WEIGHT_KG]);
        if (weightError.isPresent()) {
            return weightError;
        }
        Optional<String> daysError = checkDeliveryDays(fields[DELIVERY_DAYS]);
        if (daysError.isPresent()) {
            return daysError;
        }
        if (!isBoolean(fields[EXPRESS])) {
            return Optional.of("express має бути true або false, отримано '%s'"
                    .formatted(fields[EXPRESS]));
        }
        return Optional.empty();
    }

    /**
     * Перетворює текст поля express на логічне значення.
     *
     * @param text значення {@code true} або {@code false}, уже перевірене {@link #validate}
     * @return логічне значення поля
     */
    public static boolean parseExpress(String text) {
        return "true".equals(text);
    }

    /* Вага має бути скінченним додатним числом із крапкою як роздільником. */
    private static Optional<String> checkWeight(String text) {
        double weight;
        try {
            weight = Double.parseDouble(text);
        } catch (NumberFormatException exception) {
            return Optional.of("weightKg не є числом: '%s'".formatted(text));
        }
        // parseDouble приймає "NaN" та "Infinity", але для ваги це не числа.
        if (!Double.isFinite(weight)) {
            return Optional.of("weightKg має бути скінченним числом: '%s'".formatted(text));
        }
        if (weight <= 0) {
            return Optional.of("weightKg має бути більшим за 0: '%s'".formatted(text));
        }
        return Optional.empty();
    }

    /* Термін доставлення — ціле невід'ємне число днів (0 — доставлено в той самий день). */
    private static Optional<String> checkDeliveryDays(String text) {
        int days;
        try {
            days = Integer.parseInt(text);
        } catch (NumberFormatException exception) {
            return Optional.of("deliveryDays не є цілим числом: '%s'".formatted(text));
        }
        if (days < 0) {
            return Optional.of("deliveryDays не може бути від'ємним: '%s'".formatted(text));
        }
        return Optional.empty();
    }

    /* Boolean.parseBoolean повертає false для будь-якого тексту, тому перевіряємо явно. */
    private static boolean isBoolean(String text) {
        return "true".equals(text) || "false".equals(text);
    }
}
