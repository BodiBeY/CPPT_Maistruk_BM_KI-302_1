package ua.lpnu.kzp;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Універсальний рефлексивний CSV-експортер (лабораторна робота № 5).
 *
 * <p>Експортер не знає жодного предметного класу: стовпці — це поля, позначені
 * {@link CsvColumn}, у класі та його суперкласах до {@link Object}. Порядок стовпців
 * детермінований — сортування за Java-іменем поля; текст заголовка береться з анотації.
 * Значення перетворюються на текст через {@link Objects#toString(Object, String)}: {@code toString()}
 * значення, а {@code null} — порожнє поле. Поля з комою, лапкою або перенесенням рядка беруться в лапки,
 * лапка всередині подвоюється.
 *
 * <p>Файл записується в UTF-8 з {@code TRUNCATE_EXISTING}; записи розділяються
 * {@link System#lineSeparator()}, тобто {@code \r\n} у Windows і {@code \n} в Ubuntu
 * та macOS. {@link CsvParser} читає обидва варіанти.
 */
public final class CsvExporter {

    /* Забороняє створення екземплярів статичного експортера. */
    private CsvExporter() {
    }

    /**
     * Записує анотовані поля записів у CSV-файл у кодуванні UTF-8.
     *
     * <p>Батьківські каталоги створюються за потреби; наявний файл перезаписується.
     *
     * @param <T> тип записів
     * @param path шлях до файла
     * @param type клас записів; потрібен для заголовка навіть без жодного запису
     * @param records записи для експорту; список не змінюється
     * @throws DataStorageException якщо в класі немає анотованих полів, поле недоступне,
     *         список містить {@code null} або файл неможливо записати ({@code cause} — {@link IOException})
     * @throws NullPointerException якщо будь-який аргумент дорівнює {@code null}
     */
    public static <T> void write(Path path, Class<T> type, List<? extends T> records)
            throws DataStorageException {
        Objects.requireNonNull(path, "Шлях не може бути null");
        String csv = toCsv(type, records);
        try {
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(path, csv, StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE);
        } catch (IOException exception) {
            throw new DataStorageException("Не вдалося записати CSV: %s".formatted(path), exception);
        }
    }

    /**
     * Будує повний текст CSV: заголовок і по одному запису на об'єкт.
     *
     * @param <T> тип записів
     * @param type клас записів
     * @param records записи для експорту
     * @return текст CSV, кожен запис завершується {@link System#lineSeparator()}
     * @throws DataStorageException якщо в класі немає анотованих полів, поле недоступне
     *         або список містить {@code null}
     * @throws NullPointerException якщо {@code type} або {@code records} дорівнює {@code null}
     */
    public static <T> String toCsv(Class<T> type, List<? extends T> records) throws DataStorageException {
        Objects.requireNonNull(type, "Тип не може бути null");
        Objects.requireNonNull(records, "Записи не можуть бути null");
        List<Field> fields = annotatedFields(type);
        String newline = System.lineSeparator();
        StringBuilder csv = new StringBuilder(header(fields)).append(newline);
        int number = 0;
        for (T record : records) {
            number++;
            if (record == null) {
                throw new DataStorageException("Запис %d дорівнює null".formatted(number));
            }
            List<String> values = new ArrayList<>(fields.size());
            for (Field field : fields) {
                try {
                    values.add(escape(Objects.toString(field.get(record), "")));
                } catch (IllegalAccessException exception) {
                    throw new DataStorageException(
                            "Не вдалося прочитати поле %s".formatted(field.getName()), exception);
                }
            }
            csv.append(String.join(",", values)).append(newline);
        }
        return csv.toString();
    }

    /**
     * Повертає рядок заголовка для класу без завершального перенесення рядка.
     *
     * @param type клас записів
     * @return назви стовпців з {@link CsvColumn} через кому, з CSV-екрануванням
     * @throws DataStorageException якщо в класі немає анотованих полів або поле недоступне
     */
    public static String header(Class<?> type) throws DataStorageException {
        return header(annotatedFields(Objects.requireNonNull(type, "Тип не може бути null")));
    }

    /**
     * Екранує одне значення за правилами CSV.
     *
     * @param text значення поля
     * @return текст без змін або в лапках із подвоєними лапками всередині
     */
    public static String escape(String text) {
        Objects.requireNonNull(text, "Текст не може бути null");
        boolean quote = text.contains(",") || text.contains("\"")
                || text.contains("\r") || text.contains("\n");
        return quote ? "\"" + text.replace("\"", "\"\"") + "\"" : text;
    }

    /* Заголовок з уже відібраних полів. */
    private static String header(List<Field> fields) {
        return fields.stream()
                .map(field -> escape(field.getAnnotation(CsvColumn.class).value()))
                .collect(Collectors.joining(","));
    }

    /* Анотовані нестатичні поля класу та суперкласів, відсортовані за іменем і відкриті для читання. */
    private static List<Field> annotatedFields(Class<?> type) throws DataStorageException {
        List<Field> fields = new ArrayList<>();
        for (Class<?> current = type; current != null && current != Object.class;
                current = current.getSuperclass()) {
            Arrays.stream(current.getDeclaredFields())
                    .filter(field -> field.isAnnotationPresent(CsvColumn.class))
                    .filter(field -> !Modifier.isStatic(field.getModifiers()))
                    .forEach(fields::add);
        }
        if (fields.isEmpty()) {
            throw new DataStorageException(
                    "Клас %s не має полів з @CsvColumn".formatted(type.getName()));
        }
        fields.sort(Comparator.comparing(Field::getName));
        for (Field field : fields) {
            if (!field.trySetAccessible()) {
                throw new DataStorageException("Немає доступу до поля %s".formatted(field.getName()));
            }
        }
        return List.copyOf(fields);
    }
}
