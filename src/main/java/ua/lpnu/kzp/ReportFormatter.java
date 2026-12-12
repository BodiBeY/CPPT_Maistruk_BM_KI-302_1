package ua.lpnu.kzp;

import java.util.List;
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
     * @param statistics коректні посилки та помилки
     * @param source назва вхідного файла для заголовка звіту
     * @return текст звіту з роздільниками рядків поточної ОС
     */
    public static String format(ParcelStatistics statistics, String source) {
        // Усі показники беремо з незмінного підсумку, обчисленого один раз.
        WeightDelivery summary = statistics.summary();
        StringBuilder report = new StringBuilder();
        append(report, "Звіт: доставлення посилок (варіант 15)%n");
        append(report, "Вхідний файл: %s%n", source);
        append(report, RULE);
        append(report, HEADER_ROW, "Показник", "Значення");
        append(report, RULE);
        append(report, INT_ROW, "Коректних записів", summary.validCount());

        if (summary.hasData()) {
            append(report, DECIMAL_ROW, "Середня вага, кг", summary.averageWeightKg());
            append(report, INT_ROW, "Найбільший термін, дн.", summary.maxDeliveryDays());
            append(report, "  (посилка %s)%n", summary.maxDeliveryId());
        } else {
            append(report, TEXT_ROW, "Середня вага, кг", NO_DATA);
            append(report, TEXT_ROW, "Найбільший термін, дн.", NO_DATA);
        }
        append(report, INT_ROW, "Експрес-доставлень", summary.expressCount());
        append(report, RULE);

        List<String> errors = statistics.errors();
        append(report, "Пропущено рядків: %d%n", errors.size());
        for (String error : errors) {
            append(report, "  %s%n", error);
        }
        if (!summary.hasData()) {
            append(report, "Увага: у файлі немає жодного коректного запису.%n");
        }
        return report.toString();
    }

    /* Єдине місце форматування: завжди Locale.ROOT. */
    private static void append(StringBuilder target, String pattern, Object... values) {
        target.append(String.format(Locale.ROOT, pattern, values));
    }
}
