package ua.lpnu.kzp;

import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Чисті запити Stream API до колекції посилок (варіант 15, лабораторна робота № 4).
 *
 * <p>Кожен метод створює новий потік із переданого списку, не змінює його й
 * повертає один результат: список, карту, статистику або {@link Optional}.
 * Форматування для консолі тут немає — його виконує {@link ReportFormatter}.
 * Усі методи працюють зі спільним типом {@link Parcel} без перевірок підтипу.
 */
public final class ParcelQueries {

    /** Кількість елементів у запиті top-N за домовленістю методички. */
    public static final int TOP_N = 5;

    /**
     * Складений компаратор для top-N: вага за спаданням, за однакової ваги — номер за зростанням.
     *
     * <p>{@code reversed()} застосовано до ключа ваги до {@code thenComparing}: інакше
     * розвернувся б і другий критерій.
     */
    public static final Comparator<Parcel> BY_WEIGHT_DESC_THEN_ID =
            Comparator.comparingDouble(Parcel::getWeightKg)
                    .reversed()
                    .thenComparing(Parcel::getId);

    /* Забороняє створення екземплярів класу статичних запитів. */
    private ParcelQueries() {
    }

    /**
     * Запит 1 (filter): посилки зі статусом «у дорозі».
     *
     * @param parcels вхідна колекція, не {@code null}
     * @return незмінний список у порядку входу; порожній, якщо таких посилок немає
     */
    public static List<Parcel> inTransit(List<Parcel> parcels) {
        return streamOf(parcels)
                .filter(parcel -> parcel.getStatus() == ParcelStatus.IN_TRANSIT)
                .toList();
    }

    /**
     * Запит 2 (map): міста призначення без повторів у порядку першої появи.
     *
     * @param parcels вхідна колекція, не {@code null}
     * @return незмінний список міст
     */
    public static List<String> cities(List<Parcel> parcels) {
        return streamOf(parcels)
                .map(Parcel::getCity)
                .distinct()
                .toList();
    }

    /**
     * Запит 3 (groupingBy): кількість посилок за містом.
     *
     * <p>{@link LinkedHashMap} зберігає порядок першої появи міст, тож звіт стабільний
     * на будь-якій ОС; звичайна {@code HashMap} такого порядку не гарантує.
     *
     * @param parcels вхідна колекція, не {@code null}
     * @return карта «місто → кількість»; порожня для порожнього входу
     */
    public static Map<String, Long> countByCity(List<Parcel> parcels) {
        return streamOf(parcels)
                .collect(Collectors.groupingBy(
                        Parcel::getCity,
                        LinkedHashMap::new,
                        Collectors.counting()));
    }

    /**
     * Запит 4 (summarizingDouble): статистика ваги.
     *
     * <p>Для порожнього входу {@code getCount() == 0}, сума й середнє 0.0, мінімум
     * {@code +Infinity}, максимум {@code -Infinity}; звіт обробляє цей випадок окремо.
     *
     * @param parcels вхідна колекція, не {@code null}
     * @return кількість, сума, мінімум, максимум і середнє ваги в кілограмах
     */
    public static DoubleSummaryStatistics weightStatistics(List<Parcel> parcels) {
        return streamOf(parcels)
                .collect(Collectors.summarizingDouble(Parcel::getWeightKg));
    }

    /**
     * Запит 5 (sorted + limit): найважчі посилки.
     *
     * @param parcels вхідна колекція, не {@code null}
     * @param limit кількість елементів: 0 — порожній результат, більше за розмір — усі
     * @return незмінний список, упорядкований {@link #BY_WEIGHT_DESC_THEN_ID}
     * @throws IllegalArgumentException якщо {@code limit} від'ємний
     */
    public static List<Parcel> topByWeight(List<Parcel> parcels, int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("limit не може бути від'ємним: " + limit);
        }
        // Спершу повний порядок, потім limit: limit(n).sorted() відсортував би лише перші n.
        return streamOf(parcels)
                .sorted(BY_WEIGHT_DESC_THEN_ID)
                .limit(limit)
                .toList();
    }

    /**
     * Пошук (Optional): перша посилка із заданим номером.
     *
     * <p>Якщо номер повторюється, повертається перший запис у порядку входу.
     *
     * @param parcels вхідна колекція, не {@code null}
     * @param id номер посилки, не {@code null}
     * @return знайдена посилка або {@link Optional#empty()}; ніколи не {@code null}
     * @throws NullPointerException якщо {@code parcels} або {@code id} дорівнює {@code null}
     */
    public static Optional<Parcel> findById(List<Parcel> parcels, String id) {
        Objects.requireNonNull(id, "id не може бути null");
        return streamOf(parcels)
                .filter(parcel -> parcel.getId().equals(id))
                .findFirst();
    }

    /* Перевіряє список і створює новий потік для кожного незалежного запиту. */
    private static Stream<Parcel> streamOf(List<Parcel> parcels) {
        return Objects.requireNonNull(parcels, "Список посилок не може бути null").stream();
    }
}
