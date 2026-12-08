package ua.lpnu.kzp;

import java.util.ArrayList;
import java.util.List;

/**
 * Накопичує показники варіанта 15 і перелік пропущених рядків.
 *
 * <p>Показники: кількість коректних записів, середня вага, найбільший термін
 * доставлення та кількість експрес-доставлень. Об'єкт заповнює
 * {@link ParcelProcessor}; зовнішній код лише читає результати.
 */
public final class ParcelStatistics {

    private int validCount;
    private double totalWeightKg;
    private int maxDeliveryDays = -1;
    private String maxDeliveryId = "";
    private int expressCount;
    private final List<String> errors = new ArrayList<>();

    /**
     * Додає до показників уже перевірений рядок.
     *
     * @param fields поля рядка, для якого {@link ParcelFields#validate} не знайшов помилок
     */
    void addValid(String[] fields) {
        double weight = Double.parseDouble(fields[ParcelFields.WEIGHT_KG]);
        int days = Integer.parseInt(fields[ParcelFields.DELIVERY_DAYS]);

        validCount++;
        totalWeightKg += weight;
        // Строга нерівність: за однакового терміну залишається перша посилка.
        if (days > maxDeliveryDays) {
            maxDeliveryDays = days;
            maxDeliveryId = fields[ParcelFields.ID];
        }
        if (ParcelFields.parseExpress(fields[ParcelFields.EXPRESS])) {
            expressCount++;
        }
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
     * Повертає кількість коректних записів.
     *
     * @return кількість записів, що пройшли перевірку
     */
    public int validCount() {
        return validCount;
    }

    /**
     * Повертає середню вагу посилки.
     *
     * @return середня вага в кг або 0.0, якщо коректних записів немає
     */
    public double averageWeightKg() {
        // Окремо обробляємо порожній набір, щоб не ділити на нуль.
        return validCount == 0 ? 0.0 : totalWeightKg / validCount;
    }

    /**
     * Повертає найбільший термін доставлення.
     *
     * @return кількість днів або -1, якщо коректних записів немає
     */
    public int maxDeliveryDays() {
        return maxDeliveryDays;
    }

    /**
     * Повертає ідентифікатор посилки з найбільшим терміном доставлення.
     *
     * @return id посилки або порожній рядок, якщо коректних записів немає
     */
    public String maxDeliveryId() {
        return maxDeliveryId;
    }

    /**
     * Повертає кількість експрес-доставлень.
     *
     * @return кількість записів з express = true
     */
    public int expressCount() {
        return expressCount;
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
