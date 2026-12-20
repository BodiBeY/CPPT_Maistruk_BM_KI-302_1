package ua.lpnu.kzp;

import java.util.Optional;

/**
 * Описує формат CSV-рядка посилки: роздільник, кількість і порядок полів.
 *
 * <p>Формат (варіант 15): {@code id;weightKg;city;deliveryDays;express[;status[;dimensions]]}, наприклад
 * {@code UA-1001;2.50;Львів;2;false} або {@code UA-2001;2.50;Львів;2;false;IN_TRANSIT} або
 * {@code UA-3001;2.50;Львів;2;false;IN_TRANSIT;30x20x10}.
 *
 * <p>Починаючи з лабораторної роботи № 2 правила перевірки зосереджено в
 * {@link Parcel#fromCsv(String)} і конструкторі {@link Parcel}. Метод
 * {@link #validate(String)} лише делегує їм, тому правила не дублюються,
 * а тести попередньої роботи проходять без змін.
 */
public final class ParcelFields {

    /** Кількість обов'язкових полів у коректному рядку. */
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
    /** Індекс необов'язкового поля статусу (лабораторна робота № 4). */
    public static final int STATUS = 5;
    /** Індекс необов'язкового поля габаритів (лабораторна робота № 5). */
    public static final int DIMENSIONS = 6;
    /** Найбільша кількість полів: обов'язкові п'ять, необов'язкові статус і габарити. */
    public static final int MAX_FIELD_COUNT = 7;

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
     * <p>Делегує {@link Parcel#fromCsv(String)}: рядок коректний тоді й лише тоді,
     * коли з нього можна створити об'єкт {@link Parcel}.
     *
     * @param line рядок вхідного файла
     * @return {@link Optional#empty()} для коректного рядка або текст причини
     */
    public static Optional<String> validate(String line) {
        try {
            Parcel.fromCsv(line);
            return Optional.empty();
        } catch (IllegalArgumentException exception) {
            return Optional.of(exception.getMessage());
        }
    }

    /**
     * Перетворює текст поля express на логічне значення.
     *
     * @param text значення {@code true} або {@code false}, уже перевірене
     * @return логічне значення поля
     */
    public static boolean parseExpress(String text) {
        return "true".equals(text);
    }
}
