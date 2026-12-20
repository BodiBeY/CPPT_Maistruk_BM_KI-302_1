package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;

/**
 * Документний CSV-парсер: розрізняє коми й перенесення рядка всередині та поза лапками.
 *
 * <p>Правила (RFC 4180 у межах лабораторної роботи № 5): поля розділяються комою,
 * записи — {@code \n}, {@code \r\n} або {@code \r}; поле в подвійних лапках може містити
 * кому, лапку (подвоєну {@code ""}) і перенесення рядка. Парсер повертає логічні записи,
 * а не фізичні рядки файла, тому {@code split(",")} тут не використовується.
 */
public final class CsvParser {

    /* Забороняє створення екземплярів статичного парсера. */
    private CsvParser() {
    }

    /**
     * Розбирає рівно один CSV-запис.
     *
     * @param line текст одного запису (може містити перенесення всередині лапок)
     * @return незмінний список полів
     * @throws DataStorageException якщо текст не є рівно одним коректним записом
     */
    public static List<String> parse(String line) throws DataStorageException {
        List<List<String>> records = parseDocument(line);
        if (records.size() != 1) {
            throw new DataStorageException(
                    "очікується один CSV-запис, отримано %d".formatted(records.size()));
        }
        return records.get(0);
    }

    /**
     * Розбирає весь CSV-документ.
     *
     * <p>Порожній текст дає порожній список. Завершальне перенесення рядка нового
     * запису не створює.
     *
     * @param text увесь текст файла
     * @return незмінний список записів, кожен — незмінний список полів
     * @throws DataStorageException якщо {@code text} дорівнює {@code null}, лапки не закрито
     *         або після закривної лапки стоїть щось, крім коми чи кінця запису
     */
    public static List<List<String>> parseDocument(String text) throws DataStorageException {
        if (text == null) {
            throw new DataStorageException("CSV-документ не може бути null");
        }
        List<List<String>> records = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        // quoted — поточне поле всередині лапок; quoteClosed — лапки вже закрито,
        // і допустимі лише кома або кінець запису.
        boolean quoted = false;
        boolean quoteClosed = false;
        int index = 0;
        while (index < text.length()) {
            char symbol = text.charAt(index);
            if (quoted) {
                if (symbol == '"' && index + 1 < text.length() && text.charAt(index + 1) == '"') {
                    current.append('"');
                    index++;
                } else if (symbol == '"') {
                    quoted = false;
                    quoteClosed = true;
                } else {
                    current.append(symbol);
                }
            } else if (symbol == '"' && !quoteClosed && current.isEmpty()) {
                quoted = true;
            } else if (symbol == ',') {
                fields.add(current.toString());
                current.setLength(0);
                quoteClosed = false;
            } else if (symbol == '\r' || symbol == '\n') {
                fields.add(current.toString());
                records.add(List.copyOf(fields));
                fields = new ArrayList<>();
                current.setLength(0);
                quoteClosed = false;
                if (symbol == '\r' && index + 1 < text.length() && text.charAt(index + 1) == '\n') {
                    index++;
                }
            } else if (quoteClosed) {
                throw new DataStorageException(
                        "символ '%c' після закривної лапки, позиція %d".formatted(symbol, index));
            } else {
                current.append(symbol);
            }
            index++;
        }
        if (quoted) {
            throw new DataStorageException("незакриті CSV-лапки");
        }
        // Останній запис без завершального перенесення рядка.
        if (!fields.isEmpty() || !current.isEmpty() || quoteClosed) {
            fields.add(current.toString());
            records.add(List.copyOf(fields));
        }
        return List.copyOf(records);
    }
}
