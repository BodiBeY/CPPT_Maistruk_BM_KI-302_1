package ua.lpnu.kzp;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Збереження й відновлення записів посилок у CSV (лабораторна робота № 5).
 *
 * <p>Запис виконує універсальний {@link CsvExporter}; тут лише предметна частина:
 * перевірка заголовка та розбір записів через {@link ParcelRecord#fromFields(List)}.
 * Порожній файл і файл лише із заголовком — допустимі випадки, обидва дають порожній список.
 */
public final class ParcelCsvStore {

    /* Забороняє створення екземплярів службового класу. */
    private ParcelCsvStore() {
    }

    /**
     * Записує записи в CSV у кодуванні UTF-8.
     *
     * @param path шлях до файла
     * @param records записи
     * @throws DataStorageException якщо файл неможливо записати
     */
    public static void write(Path path, List<ParcelRecord> records) throws DataStorageException {
        CsvExporter.write(path, ParcelRecord.class, records);
    }

    /**
     * Читає CSV-файл у кодуванні UTF-8 і відновлює записи.
     *
     * @param path шлях до файла
     * @return незмінний список записів у порядку файла
     * @throws DataStorageException якщо файл неможливо прочитати ({@code cause} — {@link IOException}),
     *         CSV пошкоджений, заголовок неочікуваний або запис некоректний
     */
    public static List<ParcelRecord> read(Path path) throws DataStorageException {
        return parse(readText(path));
    }

    /**
     * Відновлює записи з тексту CSV.
     *
     * @param csv увесь текст файла
     * @return незмінний список записів
     * @throws DataStorageException якщо CSV пошкоджений, заголовок неочікуваний або запис
     *         некоректний; повідомлення містить номер запису (заголовок — запис 1)
     */
    public static List<ParcelRecord> parse(String csv) throws DataStorageException {
        List<List<String>> rows = CsvParser.parseDocument(csv);
        if (rows.isEmpty()) {
            return List.of();
        }
        if (!ParcelRecord.header().equals(rows.get(0))) {
            throw new DataStorageException("неочікуваний заголовок CSV: " + String.join(",", rows.get(0)));
        }
        List<ParcelRecord> records = new ArrayList<>(rows.size() - 1);
        for (int index = 1; index < rows.size(); index++) {
            try {
                records.add(ParcelRecord.fromFields(rows.get(index)));
            } catch (DataStorageException exception) {
                throw new DataStorageException(
                        "CSV-запис %d: %s".formatted(index + 1, exception.getMessage()), exception);
            }
        }
        return List.copyOf(records);
    }

    /**
     * Експортує записи, читає файл назад і порівнює списки.
     *
     * @param path шлях до файла
     * @param records записи для експорту
     * @return підсумок перевірки round-trip
     * @throws DataStorageException якщо експорт або імпорт не вдався
     */
    public static RoundTrip exportAndVerify(Path path, List<ParcelRecord> records)
            throws DataStorageException {
        Objects.requireNonNull(records, "records не може бути null");
        write(path, records);
        String csv = readText(path);
        List<ParcelRecord> restored = parse(csv);
        return new RoundTrip(records.size(), csv.lines().count(),
                CsvParser.parseDocument(csv).size(), restored.size(),
                CsvExporter.header(ParcelRecord.class), records.equals(restored));
    }

    /* Увесь текст файла в UTF-8; помилка файлової системи зберігається як cause. */
    private static String readText(Path path) throws DataStorageException {
        Objects.requireNonNull(path, "Шлях не може бути null");
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new DataStorageException("Не вдалося прочитати CSV: %s".formatted(path), exception);
        }
    }

    /**
     * Підсумок перевірки «об'єкти → CSV → об'єкти».
     *
     * @param stored кількість записів до експорту
     * @param physicalLines кількість фізичних рядків файла
     * @param csvRecords кількість логічних CSV-записів разом із заголовком
     * @param restored кількість відновлених записів
     * @param header рядок заголовка
     * @param equal {@code true}, якщо відновлений список дорівнює початковому
     */
    public record RoundTrip(int stored, long physicalLines, int csvRecords, int restored, String header,
                            boolean equal) {
    }
}
