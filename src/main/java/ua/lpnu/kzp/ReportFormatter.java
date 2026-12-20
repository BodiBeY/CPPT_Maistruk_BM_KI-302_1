package ua.lpnu.kzp;

import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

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

    /**
     * Будує додатковий розділ «Вартість і гарантований термін» для режиму {@code --details}.
     *
     * <p>Кожна посилка обробляється через спільний тип {@link Parcel}: вартість і термін
     * повертають поліморфні методи {@link Parcel#deliveryCost()} і
     * {@link Parcel#guaranteedDays()}, тому тут немає перевірок на кшталт
     * {@code instanceof ExpressParcel}. Новий підтип не потребуватиме змін цього методу,
     * крім підпису в {@link #tariffNote(Parcel)}.
     *
     * @param statistics коректні посилки
     * @return текст розділу з роздільниками рядків поточної ОС
     */
    public static String formatDetails(ParcelStatistics statistics) {
        StringBuilder details = new StringBuilder();
        append(details, "Вартість і гарантований термін (тарифи 2.0.0)%n");
        append(details, RULE);
        append(details, "%-10s %-9s %9s %6s  %s%n", "Посилка", "Вид", "Грн", "Дн.", "Примітка");
        append(details, RULE);
        List<Parcel> parcels = statistics.parcels();
        // Лаба № 4: рядки таблиці, сума й максимум — окремі потокові запити замість одного циклу.
        // Поліморфні виклики: реалізацію обирає фактичний підтип під час виконання.
        details.append(parcels.stream()
                .map(parcel -> String.format(Locale.ROOT, "%-10s %-9s %9.2f %6d  %s%n",
                        parcel.getId(), parcel.getKind().label(), parcel.deliveryCost(),
                        parcel.guaranteedDays(), tariffNote(parcel)))
                .collect(Collectors.joining()));
        double totalCost = parcels.stream()
                .mapToDouble(Parcel::deliveryCost)
                .sum();
        int maxGuaranteed = parcels.stream()
                .mapToInt(Parcel::guaranteedDays)
                .max()
                .orElse(0);
        append(details, RULE);
        append(details, DECIMAL_ROW, "Загальна вартість, грн", totalCost);
        append(details, INT_ROW, "Макс. гарантований термін, дн.", maxGuaranteed);
        return details.toString();
    }

    /**
     * Будує розділ «Запити Stream API» для режиму {@code --queries} (лабораторна робота № 4).
     *
     * <p>Самі обчислення виконує {@link ParcelQueries}; тут лише перетворення результатів
     * на текст. Порожні результати позначаються «—», а порожня статистика — окремим рядком.
     *
     * @param statistics коректні посилки
     * @return текст розділу з роздільниками рядків поточної ОС
     */
    public static String formatQueries(ParcelStatistics statistics) {
        List<Parcel> parcels = statistics.parcels();
        StringBuilder text = new StringBuilder();
        append(text, "Запити Stream API (лаба № 4)%n");
        append(text, RULE);
        append(text, "1. У дорозі (filter): %s%n",
                orDash(ParcelQueries.inTransit(parcels).stream().map(Parcel::getId).toList()));
        append(text, "2. Міста (map, distinct): %s%n", orDash(ParcelQueries.cities(parcels)));
        append(text, "3. Кількість за містом (groupingBy): %s%n",
                orDash(ParcelQueries.countByCity(parcels).entrySet().stream()
                        .map(entry -> entry.getKey() + "=" + entry.getValue())
                        .toList()));
        append(text, "4. Вага, кг (summarizingDouble): %s%n",
                formatStatistics(ParcelQueries.weightStatistics(parcels)));
        append(text, "5. Топ-%d за вагою (спадання, потім номер): %s%n", ParcelQueries.TOP_N,
                orDash(ParcelQueries.topByWeight(parcels, ParcelQueries.TOP_N).stream()
                        .map(parcel -> String.format(Locale.ROOT, "%s (%.2f)",
                                parcel.getId(), parcel.getWeightKg()))
                        .toList()));
        append(text, RULE);
        return text.toString();
    }

    /**
     * Будує рядок результату пошуку за номером для режиму {@code --find}.
     *
     * @param statistics коректні посилки
     * @param id номер посилки
     * @return «знайдено — …» з першою посилкою або «не знайдено»
     */
    public static String formatSearch(ParcelStatistics statistics, String id) {
        String result = ParcelQueries.findById(statistics.parcels(), id)
                .map(parcel -> "знайдено — " + parcel + ", " + parcel.getStatus().label())
                .orElse("не знайдено");
        return String.format(Locale.ROOT, "Пошук %s (Optional): %s%n", id, result);
    }

    /**
     * Будує розділ про CSV-експорт і перевірку round-trip (лабораторна робота № 5).
     *
     * @param path шлях до створеного CSV
     * @param check підсумок експорту й читання назад
     * @return текст розділу з роздільниками рядків поточної ОС
     */
    public static String formatExport(String path, ParcelCsvStore.RoundTrip check) {
        StringBuilder text = new StringBuilder();
        append(text, "CSV-експорт (лаба № 5): %s%n", path);
        append(text, RULE);
        append(text, "Заголовок: %s%n", check.header());
        append(text, "Записів у сховищі: %d%n", check.stored());
        append(text, "Фізичних рядків у файлі: %d%n", check.physicalLines());
        append(text, "CSV-записів із заголовком: %d%n", check.csvRecords());
        append(text, "Відновлених об'єктів: %d%n", check.restored());
        append(text, "Round-trip: %s%n", check.equal() ? "так, списки рівні" : "НІ, списки відрізняються");
        append(text, RULE);
        return text.toString();
    }

    /* Статистика ваги; для порожнього входу мінімум і максимум не виводяться (там ±Infinity). */
    private static String formatStatistics(DoubleSummaryStatistics stats) {
        if (stats.getCount() == 0) {
            return "кількість=0 (немає даних)";
        }
        return String.format(Locale.ROOT, "кількість=%d, сума=%.2f, мін=%.2f, макс=%.2f, середня=%.2f",
                stats.getCount(), stats.getSum(), stats.getMin(), stats.getMax(), stats.getAverage());
    }

    /* Значення через кому або «—» для порожнього результату. */
    private static String orDash(List<String> values) {
        return values.isEmpty() ? NO_DATA : String.join(", ", values);
    }

    /*
     * Підпис тарифу — це оформлення саме цього звіту, а не поведінка посилки,
     * тому він тут, а не в підтипах. Ієрархія sealed, тому switch вичерпний без
     * default: якщо додати третій підтип до permits, цей метод не скомпілюється.
     */
    private static String tariffNote(Parcel parcel) {
        return switch (parcel) {
            case RegularParcel regular -> "тариф звичайний, +%d дн. запасу"
                    .formatted(regular.guaranteedDays() - regular.getDeliveryDays());
            case ExpressParcel express -> "тариф експрес, %d дн. гарантовано"
                    .formatted(express.guaranteedDays());
        };
    }

    /* Єдине місце форматування: завжди Locale.ROOT. */
    private static void append(StringBuilder target, String pattern, Object... values) {
        target.append(String.format(Locale.ROOT, pattern, values));
    }
}
