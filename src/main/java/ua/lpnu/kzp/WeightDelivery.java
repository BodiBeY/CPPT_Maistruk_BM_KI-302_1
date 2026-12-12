package ua.lpnu.kzp;

import java.util.Objects;

/**
 * Незмінний підсумок показників варіанта 15 за коректними посилками.
 *
 * <p>Для порожнього набору: {@code validCount = 0}, {@code averageWeightKg = 0.0},
 * {@code maxDeliveryDays = 0}, {@code maxDeliveryId = ""}, {@code expressCount = 0}.
 *
 * @param validCount кількість коректних записів
 * @param averageWeightKg середня вага посилки, кг
 * @param maxDeliveryDays найбільший термін доставлення, дн.
 * @param maxDeliveryId ідентифікатор посилки з найбільшим терміном
 * @param expressCount кількість експрес-доставлень
 */
public record WeightDelivery(int validCount, double averageWeightKg, int maxDeliveryDays,
                             String maxDeliveryId, int expressCount) {

    /**
     * Перевіряє узгодженість підсумку.
     *
     * @throws NullPointerException якщо {@code maxDeliveryId} дорівнює {@code null}
     * @throws IllegalArgumentException якщо показник від'ємний, нескінченний
     *         або експрес-доставлень більше, ніж записів
     */
    public WeightDelivery {
        Objects.requireNonNull(maxDeliveryId, "maxDeliveryId не може бути null");
        if (validCount < 0 || maxDeliveryDays < 0 || expressCount < 0) {
            throw new IllegalArgumentException("Показники не можуть бути від'ємними");
        }
        if (averageWeightKg < 0 || !Double.isFinite(averageWeightKg)) {
            throw new IllegalArgumentException("Середня вага має бути скінченною і не від'ємною");
        }
        if (expressCount > validCount) {
            throw new IllegalArgumentException("Експрес-доставлень не може бути більше, ніж записів");
        }
    }

    /**
     * Повідомляє, чи є хоча б один коректний запис.
     *
     * @return {@code true}, якщо {@code validCount > 0}
     */
    public boolean hasData() {
        return validCount > 0;
    }
}
