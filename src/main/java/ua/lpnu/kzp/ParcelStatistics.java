package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Optional;

/**
 * Зберігає коректні посилки й повідомлення про пропущені рядки та обчислює показники.
 *
 * <p>Показники (варіант 15): кількість коректних записів, середня вага, найбільший
 * термін доставлення та кількість експрес-доставлень. Об'єкт заповнює
 * {@link ParcelProcessor}; зовнішній код лише читає результати.
 */
public final class ParcelStatistics {

    private final List<Parcel> parcels = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();

    /**
     * Додає коректну посилку.
     *
     * <p>Приймає лише вже створений {@link Parcel}, тому некоректний запис сюди
     * потрапити не може: його відхилив конструктор або фабрика.
     *
     * @param parcel перевірена посилка
     */
    void addValid(Parcel parcel) {
        parcels.add(parcel);
    }

    /**
     * Запам'ятовує пропущений рядок.
     *
     * @param lineNumber номер рядка у файлі, починаючи з 1
     * @param reason причина пропуску
     */
    void addError(int lineNumber, String reason) {
        errors.add("Рядок %d: %s".formatted(lineNumber, reason));
    }

    /**
     * Обчислює незмінний підсумок показників.
     *
     * @return підсумок; для порожнього набору всі числа дорівнюють 0, а id порожній
     */
    public WeightDelivery summary() {
        // Лаба № 4: цикл з ручними акумуляторами замінено трьома незалежними запитами.
        DoubleSummaryStatistics weights = ParcelQueries.weightStatistics(parcels);
        // Stream.max за однакових ключів повертає перший елемент — як строга нерівність у циклі.
        Optional<Parcel> longest = parcels.stream()
                .max(Comparator.comparingInt(Parcel::getDeliveryDays));
        long express = parcels.stream()
                .filter(Parcel::isExpress)
                .count();
        // getAverage() для порожнього набору дорівнює 0.0, тож ділення на нуль немає.
        return new WeightDelivery(
                Math.toIntExact(weights.getCount()),
                weights.getAverage(),
                longest.map(Parcel::getDeliveryDays).orElse(0),
                longest.map(Parcel::getId).orElse(""),
                Math.toIntExact(express));
    }

    /**
     * Повертає кількість коректних записів.
     *
     * @return кількість записів, що пройшли перевірку
     */
    public int validCount() {
        return parcels.size();
    }

    /**
     * Повертає середню вагу посилки.
     *
     * @return середня вага в кг або 0.0, якщо коректних записів немає
     */
    public double averageWeightKg() {
        return summary().averageWeightKg();
    }

    /**
     * Повертає найбільший термін доставлення.
     *
     * @return кількість днів або -1, якщо коректних записів немає
     */
    public int maxDeliveryDays() {
        return parcels.isEmpty() ? -1 : summary().maxDeliveryDays();
    }

    /**
     * Повертає ідентифікатор посилки з найбільшим терміном доставлення.
     *
     * @return id посилки або порожній рядок, якщо коректних записів немає
     */
    public String maxDeliveryId() {
        return summary().maxDeliveryId();
    }

    /**
     * Повертає кількість експрес-доставлень.
     *
     * @return кількість записів з express = true
     */
    public int expressCount() {
        return summary().expressCount();
    }

    /**
     * Повертає коректні посилки в порядку читання.
     *
     * @return незмінна копія списку; самі посилки незмінні
     */
    public List<Parcel> parcels() {
        return List.copyOf(parcels);
    }

    /**
     * Повертає повідомлення про пропущені рядки.
     *
     * @return незмінна копія списку у форматі «Рядок N: причина»
     */
    public List<String> errors() {
        return List.copyOf(errors);
    }
}
