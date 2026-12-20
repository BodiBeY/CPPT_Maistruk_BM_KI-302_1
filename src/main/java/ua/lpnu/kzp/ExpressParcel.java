package ua.lpnu.kzp;

import java.util.Locale;

/**
 * Посилка з експрес-доставленням.
 *
 * <p>Тариф: {@value #BASE_COST} грн + {@value #COST_PER_KG} грн за кілограм.
 * Гарантований термін дорівнює заявленому — запасу немає.
 * Обмеження підтипу: вага не більше {@value #MAX_WEIGHT_KG} кг.
 */
public final class ExpressParcel extends Parcel {

    /** Найбільша вага експрес-посилки, кг. */
    public static final double MAX_WEIGHT_KG = 30.0;
    /** Базова вартість експрес-доставлення, грн. */
    public static final double BASE_COST = 90.0;
    /** Вартість одного кілограма, грн. */
    public static final double COST_PER_KG = 15.0;

    /**
     * Створює експрес-посилку.
     *
     * <p>Статус — {@link ParcelStatus#DEFAULT}. Спершу базовий клас перевіряє спільні поля,
     * потім підтип — власне обмеження ваги.
     *
     * @param id ідентифікатор посилки
     * @param weightKg вага в кілограмах, не більше {@value #MAX_WEIGHT_KG}
     * @param city місто призначення
     * @param deliveryDays заявлений термін доставлення в днях
     * @throws NullPointerException якщо {@code id} або {@code city} дорівнює {@code null}
     * @throws IllegalArgumentException якщо порушено інваріант базового типу або вага завелика
     */
    public ExpressParcel(String id, double weightKg, String city, int deliveryDays) {
        this(id, weightKg, city, deliveryDays, ParcelStatus.DEFAULT);
    }

    /**
     * Створює посилку із заданим статусом.
     *
     * @param id ідентифікатор посилки
     * @param weightKg вага в кілограмах, не більше {@value #MAX_WEIGHT_KG}
     * @param city місто призначення
     * @param deliveryDays заявлений термін доставлення в днях
     * @param status статус посилки
     * @throws NullPointerException якщо {@code id}, {@code city} або {@code status} дорівнює {@code null}
     * @throws IllegalArgumentException якщо порушено інваріант базового типу або вага завелика
     */
    public ExpressParcel(String id, double weightKg, String city, int deliveryDays, ParcelStatus status) {
        this(id, weightKg, city, deliveryDays, status, Parcel.NO_DIMENSIONS);
    }

    /**
     * Створює посилку із заданим статусом і габаритами (лабораторна робота № 5).
     *
     * @param id ідентифікатор посилки
     * @param weightKg вага в кілограмах, не більше {@value #MAX_WEIGHT_KG}
     * @param city місто призначення
     * @param deliveryDays заявлений термін доставлення в днях
     * @param status статус посилки
     * @param dimensions габарити {@code ДxШxВ} у см або {@link Parcel#NO_DIMENSIONS}
     * @throws NullPointerException якщо будь-який посилальний аргумент дорівнює {@code null}
     * @throws IllegalArgumentException якщо порушено інваріант базового типу або вага завелика
     */
    public ExpressParcel(String id, double weightKg, String city, int deliveryDays, ParcelStatus status,
                  String dimensions) {
        super(id, weightKg, city, deliveryDays, DeliveryKind.EXPRESS, status, dimensions);
        if (weightKg > MAX_WEIGHT_KG) {
            throw new IllegalArgumentException(String.format(Locale.ROOT,
                    "weightKg для експрес-доставлення не може перевищувати %.0f кг: '%.2f'",
                    MAX_WEIGHT_KG, weightKg));
        }
    }

    /**
     * Обчислює вартість експрес-доставлення.
     *
     * @return {@code BASE_COST + COST_PER_KG * weightKg}, грн
     */
    @Override
    public double deliveryCost() {
        return BASE_COST + COST_PER_KG * getWeightKg();
    }

    /**
     * Повертає гарантований термін без запасу.
     *
     * @return {@code deliveryDays}
     */
    @Override
    public int guaranteedDays() {
        return getDeliveryDays();
    }
}
