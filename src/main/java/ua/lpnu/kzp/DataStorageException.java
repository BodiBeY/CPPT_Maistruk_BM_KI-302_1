package ua.lpnu.kzp;

/**
 * Повідомляє про помилку зберігання даних: CSV-формат, значення поля, файл або рефлексія.
 *
 * <p>Перевірюваний (checked) виняток: виклик експорту чи імпорту мусить явно
 * обробити помилку або передати її далі. Першопричина ({@link #getCause()}) —
 * {@link java.io.IOException}, {@link NumberFormatException}, {@link IllegalArgumentException}
 * чи інший {@code DataStorageException} — зберігається, щоб її не було втрачено.
 */
public class DataStorageException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Створює виняток із повідомленням.
     *
     * @param message опис операції, яка не вдалася
     */
    public DataStorageException(String message) {
        super(message);
    }

    /**
     * Створює виняток із повідомленням і першопричиною.
     *
     * @param message опис операції, яка не вдалася
     * @param cause початкова технічна помилка
     */
    public DataStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
