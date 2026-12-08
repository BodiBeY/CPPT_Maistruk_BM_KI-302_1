package ua.lpnu.kzp;

import java.util.Locale;

/**
 * Формує текст звіту один раз; той самий текст виводиться в консоль і у файл.
 *
 * <p>Числа форматуються з {@link Locale#ROOT}, тому десятковий роздільник —
 * завжди крапка, незалежно від мовних налаштувань ОС. Роздільник рядків
 * {@code %n} відповідає поточній ОС.
 */
public final class ReportFormatter {

    private static final String RULE = "-".repeat(44) + "%n";
    private static final String HEADER_ROW = "%-32s %11s%n";
    private static final String INT_ROW = "%-32s %11d%n";
    private static final String DECIMAL_ROW = "%-32s %11.2f%n";
    private static final String TEXT_ROW = "%-32s %11s%n";
    private static final String NO_DATA = "—";

    /* Забороняє створення екземплярів службового класу. */
    private ReportFormatter() {
    }

    /**
     * Будує повний текст звіту: таблицю показників і перелік пропущених рядків.
     *
     * @param statistics обчислені показники
     * @param source назва вхідного файла для заголовка звіту
     * @return текст звіту з роздільниками рядків поточної ОС
     */
    public static String format(ParcelStatistics statistics, String source) {
        StringBuilder report = new StringBuilder();
        append(report, "Звіт: доставлення посилок (варіант 15)%n");
        append(report, "Вхідний файл: %s%n", source);
        append(report, RULE);
        append(report, HEADER_ROW, "Показник", "Значення");
        append(report, RULE);
        append(report, INT_ROW, "Коректних записів", statistics.validCount());

        if (statistics.validCount() == 0) {
            append(report, TEXT_ROW, "Середня вага, кг", NO_DATA);
            append(report, TEXT_ROW, "Найбільший термін, дн.", NO_DATA);
        } else {
            append(report, DECIMAL_ROW, "Середня вага, кг", statistics.averageWeightKg());
            append(report, INT_ROW, "Найбільший термін, дн.", statistics.maxDeliveryDays());
            append(report, "  (посилка %s)%n", statistics.maxDeliveryId());
        }
        append(report, INT_ROW, "Експрес-доставлень", statistics.expressCount());
        append(report, RULE);

        append(report, "Пропущено рядків: %d%n", statistics.errors().size());
        for (String error : statistics.errors()) {
            append(report, "  %s%n", error);
        }
        if (statistics.validCount() == 0) {
            append(report, "Увага: у файлі немає жодного коректного запису.%n");
        }
        return report.toString();
    }

    /* Єдине місце форматування: завжди Locale.ROOT. */
    private static void append(StringBuilder target, String pattern, Object... values) {
        target.append(String.format(Locale.ROOT, pattern, values));
    }
}
