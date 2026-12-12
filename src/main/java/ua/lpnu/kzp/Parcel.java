package ua.lpnu.kzp;

import java.util.Locale;
import java.util.Objects;

/**
 * Незмінний запис про доставлення посилки (варіант 15).
 *
 * <p>Інваріанти, які виконуються для кожного створеного об'єкта:
 * <ul>
 *   <li>{@code id} і {@code city} не {@code null} і не порожні;</li>
 *   <li>{@code weightKg} — скінченне число, більше за 0;</li>
 *   <li>{@code deliveryDays} — не менше 0 (0 — доставлено в той самий день).</li>
 * </ul>
 * Усі поля {@code private final}, сеттерів немає, тому після перевірки в
 * конструкторі стан об'єкта змінити неможливо.
 */
public final class Parcel {

    private final String id;
    private final double weightKg;
    private final String city;
    private final int deliveryDays;
    private final boolean express;

    /**
     * Створює посилку після перевірки всіх інваріантів.
     *
     * @param id ідентифікатор посилки, непорожній
     * @param weightKg вага в кілограмах, скінченна і більша за 0
     * @param city місто призначення, непорожнє
     * @param deliveryDays термін доставлення в днях, не менше 0
     * @param express ознака експрес-доставлення
     * @throws NullPointerException якщо {@code id} або {@code city} дорівнює {@code null}
     * @throws IllegalArgumentException якщо порушено будь-який інший інваріант
     */
    public Parcel(String id, double weightKg, String city, int deliveryDays, boolean express) {
        // Спершу перевіряємо всі значення, і лише потім присвоюємо поля.
        Objects.requireNonNull(id, "id не може бути null");
        Objects.requireNonNull(city, "city не може бути null");
        if (id.isBlank()) {
            throw new IllegalArgumentException("порожнє поле id");
        }
        if (city.isBlank()) {
            throw new IllegalArgumentException("порожнє поле city");
        }
        // NaN і Infinity порівняння "<= 0" не відсіює, тому окрема перевірка.
        if (!Double.isFinite(weightKg)) {
            throw new IllegalArgumentException(
                    String.format(Locale.ROOT, "weightKg має бути скінченним числом: '%.2f'", weightKg));
        }
        if (weightKg <= 0) {
            throw new IllegalArgumentException(
                    String.format(Locale.ROOT, "weightKg має бути більшим за 0: '%.2f'", weightKg));
        }
        if (deliveryDays < 0) {
            throw new IllegalArgumentException(
                    String.format(Locale.ROOT, "deliveryDays не може бути від'ємним: '%d'", deliveryDays));
        }
        this.id = id;
        this.weightKg = weightKg;
        this.city = city;
        this.deliveryDays = deliveryDays;
        this.express = express;
    }

    /**
     * Створює посилку з одного рядка CSV.
     *
     * <p>Фабрика відповідає за структуру рядка й перетворення типів, а інваріанти
     * перевіряє конструктор. Тому обійти перевірки іншим способом створення неможливо.
     *
     * @param line рядок у форматі {@code id;weightKg;city;deliveryDays;express}
     * @return створена посилка
     * @throws NullPointerException якщо {@code line} дорівнює {@code null}
     * @throws IllegalArgumentException якщо рядок порожній, має не 5 полів,
     *         містить нечислові значення або порушує інваріанти
     */
    public static Parcel fromCsv(String line) {
        Objects.requireNonNull(line, "Рядок не може бути null");
        if (line.isBlank()) {
            throw new IllegalArgumentException("порожній рядок");
        }
        String[] fields = ParcelFields.split(line);
        if (fields.length != ParcelFields.FIELD_COUNT) {
            throw new IllegalArgumentException("очікується %d полів, отримано %d"
                    .formatted(ParcelFields.FIELD_COUNT, fields.length));
        }
        double weightKg = parseWeight(fields[ParcelFields.WEIGHT_KG]);
        int deliveryDays = parseDeliveryDays(fields[ParcelFields.DELIVERY_DAYS]);
        boolean express = parseExpress(fields[ParcelFields.EXPRESS]);
        return new Parcel(fields[ParcelFields.ID], weightKg, fields[ParcelFields.CITY],
                deliveryDays, express);
    }

    /**
     * Повертає будівник для покрокового створення посилки.
     *
     * @return новий порожній будівник
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Повертає ідентифікатор посилки.
     *
     * @return непорожній ідентифікатор
     */
    public String getId() {
        return id;
    }

    /**
     * Повертає вагу посилки.
     *
     * @return вага в кілограмах, більша за 0
     */
    public double getWeightKg() {
        return weightKg;
    }

    /**
     * Повертає місто призначення.
     *
     * @return непорожня назва міста
     */
    public String getCity() {
        return city;
    }

    /**
     * Повертає термін доставлення.
     *
     * @return кількість днів, не менше 0
     */
    public int getDeliveryDays() {
        return deliveryDays;
    }

    /**
     * Повідомляє, чи це експрес-доставлення.
     *
     * @return {@code true} для експрес-доставлення
     */
    public boolean isExpress() {
        return express;
    }

    /**
     * Повертає текстове подання посилки для налагодження та звітів.
     *
     * <p>Вага форматується з {@link Locale#ROOT}, тому роздільник — завжди крапка.
     * Це не формат CSV: для зворотного розбору використовується {@link #fromCsv}.
     *
     * @return рядок на кшталт {@code UA-1001: 2.50 кг, Львів, 2 дн., звичайна}
     */
    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s: %.2f кг, %s, %d дн., %s",
                id, weightKg, city, deliveryDays, express ? "експрес" : "звичайна");
    }

    /**
     * Порівнює посилки за значеннями всіх полів.
     *
     * @param other об'єкт для порівняння
     * @return {@code true}, якщо всі поля однакові
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Parcel parcel)) {
            return false;
        }
        return Double.compare(weightKg, parcel.weightKg) == 0
                && deliveryDays == parcel.deliveryDays
                && express == parcel.express
                && id.equals(parcel.id)
                && city.equals(parcel.city);
    }

    /**
     * Обчислює хеш-код, узгоджений з {@link #equals(Object)}.
     *
     * @return хеш-код посилки
     */
    @Override
    public int hashCode() {
        return Objects.hash(id, weightKg, city, deliveryDays, express);
    }

    /* Вага: число з крапкою; діапазон перевіряє конструктор. */
    private static double parseWeight(String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("weightKg не є числом: '%s'".formatted(text), exception);
        }
    }

    /* Термін: ціле число; знак перевіряє конструктор. */
    private static int parseDeliveryDays(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "deliveryDays не є цілим числом: '%s'".formatted(text), exception);
        }
    }

    /* Boolean.parseBoolean повертає false для будь-якого тексту, тому перевіряємо явно. */
    private static boolean parseExpress(String text) {
        if (!"true".equals(text) && !"false".equals(text)) {
            throw new IllegalArgumentException(
                    "express має бути true або false, отримано '%s'".formatted(text));
        }
        return ParcelFields.parseExpress(text);
    }

    /**
     * Будівник посилки: зручно задавати поля за іменами, а не за позицією.
     *
     * <p>Метод {@link #build()} викликає конструктор {@link Parcel}, тому будівник
     * не може обійти жодної перевірки. Сам будівник змінний і не призначений для
     * спільного використання між потоками.
     */
    public static final class Builder {

        private String id;
        private double weightKg;
        private String city;
        private int deliveryDays;
        private boolean express;

        /* Створюється лише через Parcel.builder(). */
        private Builder() {
        }

        /**
         * Задає ідентифікатор.
         *
         * @param value ідентифікатор посилки
         * @return цей будівник
         */
        public Builder id(String value) {
            this.id = value;
            return this;
        }

        /**
         * Задає вагу.
         *
         * @param value вага в кілограмах
         * @return цей будівник
         */
        public Builder weightKg(double value) {
            this.weightKg = value;
            return this;
        }

        /**
         * Задає місто призначення.
         *
         * @param value місто
         * @return цей будівник
         */
        public Builder city(String value) {
            this.city = value;
            return this;
        }

        /**
         * Задає термін доставлення.
         *
         * @param value кількість днів
         * @return цей будівник
         */
        public Builder deliveryDays(int value) {
            this.deliveryDays = value;
            return this;
        }

        /**
         * Задає ознаку експрес-доставлення.
         *
         * @param value {@code true} для експрес-доставлення
         * @return цей будівник
         */
        public Builder express(boolean value) {
            this.express = value;
            return this;
        }

        /**
         * Створює посилку через конструктор із повною перевіркою.
         *
         * @return нова незмінна посилка
         * @throws NullPointerException якщо не задано {@code id} або {@code city}
         * @throws IllegalArgumentException якщо порушено інваріант
         */
        public Parcel build() {
            return new Parcel(id, weightKg, city, deliveryDays, express);
        }
    }
}
