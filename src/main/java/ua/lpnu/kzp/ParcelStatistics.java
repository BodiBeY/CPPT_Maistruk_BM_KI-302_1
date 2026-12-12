package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;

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
        double totalWeightKg = 0.0;
        int maxDays = -1;
        String maxId = "";
        int express = 0;
        for (Parcel parcel : parcels) {
            totalWeightKg += parcel.getWeightKg();
            // Строга нерівність: за однакового терміну залишається перша посилка.
            if (parcel.getDeliveryDays() > maxDays) {
                maxDays = parcel.getDeliveryDays();
                maxId = parcel.getId();
            }
            if (parcel.isExpress()) {
                express++;
            }
        }
        int count = parcels.size();
        // Окремо обробляємо порожній набір, щоб не ділити на нуль.
        double average = count == 0 ? 0.0 : totalWeightKg / count;
        return new WeightDelivery(count, average, Math.max(maxDays, 0), maxId, express);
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
