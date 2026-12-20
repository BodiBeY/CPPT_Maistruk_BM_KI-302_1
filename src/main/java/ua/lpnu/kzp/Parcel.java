package ua.lpnu.kzp;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Спільний базовий тип посилки (варіант 15).
 *
 * <p>Містить поля й інваріанти, спільні для всіх видів доставлення:
 * <ul>
 *   <li>{@code id} і {@code city} не {@code null} і не порожні;</li>
 *   <li>{@code weightKg} — скінченне число, більше за 0;</li>
 *   <li>{@code deliveryDays} — не менше 0 (0 — доставлено в той самий день);</li>
 *   <li>{@code dimensions} — порожній рядок або габарити {@code ДxШxВ} у сантиметрах,
 *       кожен вимір від 1 до 9999 (з лабораторної роботи № 5).</li>
 * </ul>
 * Відмінну поведінку (вартість, гарантований термін, обмеження ваги) визначають
 * підтипи {@link RegularParcel} і {@link ExpressParcel}. Ієрархія запечатана
 * ({@code sealed}): інших підтипів бути не може, тому {@code switch} за підтипами
 * компілятор перевіряє на вичерпність.
 *
 * <p>Усі поля {@code private final}, сеттерів немає — об'єкти незмінні.
 */
public abstract sealed class Parcel permits RegularParcel, ExpressParcel {

    private final String id;
    private final double weightKg;
    private final String city;
    private final int deliveryDays;
    private final DeliveryKind kind;
    private final ParcelStatus status;
    private final String dimensions;

    /* Габарити ДxШxВ у см: кожен вимір — ціле від 1 до 9999 без ведучих нулів. */
    private static final Pattern DIMENSIONS = Pattern.compile("[1-9]\\d{0,3}x[1-9]\\d{0,3}x[1-9]\\d{0,3}");

    /** Значення габаритів, коли їх не задано. */
    public static final String NO_DIMENSIONS = "";

    /**
     * Створює посилку після перевірки спільних інваріантів.
     *
     * <p>Значення перевіряються в аргументах делегованого виклику {@code this(...)},
     * тобто ще до створення об'єкта: некоректний частково створений об'єкт
     * не може з'явитися навіть у підтипі.
     *
     * @param id ідентифікатор посилки, непорожній
     * @param weightKg вага в кілограмах, скінченна і більша за 0
     * @param city місто призначення, непорожнє
     * @param deliveryDays термін доставлення в днях, не менше 0
     * @param kind вид доставлення, який задає конкретний підтип
     * @param status статус посилки
     * @throws NullPointerException якщо {@code id}, {@code city}, {@code kind} або {@code status} дорівнює {@code null}
     * @throws IllegalArgumentException якщо порушено інваріант
     */
    protected Parcel(String id, double weightKg, String city, int deliveryDays, DeliveryKind kind,
                     ParcelStatus status) {
        // Не делегуємо до конструктора з габаритами: виклик конструктора, що кидає виняток,
        // SpotBugs позначає як CT_CONSTRUCTOR_THROW. Перевірки — в аргументах, як і нижче.
        this(validateId(id), validateCity(city), validateWeight(weightKg),
                validateDeliveryDays(deliveryDays),
                Objects.requireNonNull(kind, "kind не може бути null"),
                Objects.requireNonNull(status, "status не може бути null"),
                NO_DIMENSIONS, true);
    }

    /**
     * Створює посилку з габаритами після перевірки спільних інваріантів.
     *
     * @param id ідентифікатор посилки, непорожній
     * @param weightKg вага в кілограмах, скінченна і більша за 0
     * @param city місто призначення, непорожнє
     * @param deliveryDays термін доставлення в днях, не менше 0
     * @param kind вид доставлення, який задає конкретний підтип
     * @param status статус посилки
     * @param dimensions габарити {@code ДxШxВ} у см або {@link #NO_DIMENSIONS}
     * @throws NullPointerException якщо будь-який посилальний аргумент дорівнює {@code null}
     * @throws IllegalArgumentException якщо порушено інваріант
     */
    protected Parcel(String id, double weightKg, String city, int deliveryDays, DeliveryKind kind,
                     ParcelStatus status, String dimensions) {
        // Порядок аргументів = порядок перевірок, як у лабораторній роботі № 2.
        this(validateId(id), validateCity(city), validateWeight(weightKg),
                validateDeliveryDays(deliveryDays),
                Objects.requireNonNull(kind, "kind не може бути null"),
                Objects.requireNonNull(status, "status не може бути null"),
                validateDimensions(dimensions), true);
    }

    /* Присвоює вже перевірений стан; параметр validated лише відрізняє сигнатуру. */
    private Parcel(String id, String city, double weightKg, int deliveryDays, DeliveryKind kind,
                   ParcelStatus status, String dimensions, boolean validated) {
        this.id = id;
        this.weightKg = weightKg;
        this.city = city;
        this.deliveryDays = deliveryDays;
        this.kind = kind;
        this.status = status;
        this.dimensions = dimensions;
    }

    /**
     * Створює посилку потрібного підтипу за логічною ознакою експрес-доставлення.
     *
     * @param id ідентифікатор посилки
     * @param weightKg вага в кілограмах
     * @param city місто призначення
     * @param deliveryDays термін доставлення в днях
     * @param express {@code true} — {@link ExpressParcel}, інакше {@link RegularParcel}
     * @return нова незмінна посилка
     * @throws NullPointerException якщо {@code id} або {@code city} дорівнює {@code null}
     * @throws IllegalArgumentException якщо порушено інваріант базового типу чи підтипу
     */
    public static Parcel of(String id, double weightKg, String city, int deliveryDays,
                            boolean express) {
        return create(DeliveryKind.of(express), id, weightKg, city, deliveryDays, ParcelStatus.DEFAULT);
    }

    /**
     * Створює посилку потрібного підтипу із заданим статусом.
     *
     * @param id ідентифікатор посилки
     * @param weightKg вага в кілограмах
     * @param city місто призначення
     * @param deliveryDays термін доставлення в днях
     * @param express {@code true} — {@link ExpressParcel}, інакше {@link RegularParcel}
     * @param status статус посилки
     * @return нова незмінна посилка
     * @throws NullPointerException якщо {@code id}, {@code city} або {@code status} дорівнює {@code null}
     * @throws IllegalArgumentException якщо порушено інваріант базового типу чи підтипу
     */
    public static Parcel of(String id, double weightKg, String city, int deliveryDays,
                            boolean express, ParcelStatus status) {
        return create(DeliveryKind.of(express), id, weightKg, city, deliveryDays, status);
    }

    /**
     * Створює посилку підтипу, що відповідає виду доставлення.
     *
     * <p>Це єдине місце, де вид доставлення перетворюється на клас. {@code switch}
     * за enum вичерпний: якщо додати константу до {@link DeliveryKind}, код не
     * скомпілюється, доки тут не з'явиться відповідна гілка.
     *
     * @param kind вид доставлення
     * @param id ідентифікатор посилки
     * @param weightKg вага в кілограмах
     * @param city місто призначення
     * @param deliveryDays термін доставлення в днях
     * @return нова незмінна посилка зі статусом {@link ParcelStatus#DEFAULT}
     * @throws NullPointerException якщо {@code kind}, {@code id} або {@code city} дорівнює {@code null}
     * @throws IllegalArgumentException якщо порушено інваріант
     */
    public static Parcel create(DeliveryKind kind, String id, double weightKg, String city,
                                int deliveryDays) {
        return create(kind, id, weightKg, city, deliveryDays, ParcelStatus.DEFAULT);
    }

    /**
     * Створює посилку підтипу, що відповідає виду доставлення, із заданим статусом.
     *
     * @param kind вид доставлення
     * @param id ідентифікатор посилки
     * @param weightKg вага в кілограмах
     * @param city місто призначення
     * @param deliveryDays термін доставлення в днях
     * @param status статус посилки
     * @return нова незмінна посилка
     * @throws NullPointerException якщо {@code kind}, {@code id}, {@code city} або {@code status} дорівнює {@code null}
     * @throws IllegalArgumentException якщо порушено інваріант
     */
    public static Parcel create(DeliveryKind kind, String id, double weightKg, String city,
                                int deliveryDays, ParcelStatus status) {
        return create(kind, id, weightKg, city, deliveryDays, status, NO_DIMENSIONS);
    }

    /**
     * Створює посилку підтипу, що відповідає виду доставлення, зі статусом і габаритами.
     *
     * @param kind вид доставлення
     * @param id ідентифікатор посилки
     * @param weightKg вага в кілограмах
     * @param city місто призначення
     * @param deliveryDays термін доставлення в днях
     * @param status статус посилки
     * @param dimensions габарити {@code ДxШxВ} у см або {@link #NO_DIMENSIONS}
     * @return нова незмінна посилка
     * @throws NullPointerException якщо будь-який посилальний аргумент дорівнює {@code null}
     * @throws IllegalArgumentException якщо порушено інваріант
     */
    public static Parcel create(DeliveryKind kind, String id, double weightKg, String city,
                                int deliveryDays, ParcelStatus status, String dimensions) {
        Objects.requireNonNull(kind, "kind не може бути null");
        return switch (kind) {
            case REGULAR -> new RegularParcel(id, weightKg, city, deliveryDays, status, dimensions);
            case EXPRESS -> new ExpressParcel(id, weightKg, city, deliveryDays, status, dimensions);
        };
    }

    /**
     * Створює посилку з одного рядка CSV.
     *
     * <p>Фабрика перевіряє структуру рядка й типи, вид доставлення визначає
     * {@link DeliveryKind#fromCsvFlag(String)}, а допустимі значення — конструктори
     * базового типу та підтипу.
     *
     * <p>Шосте поле {@code status} необов'язкове: рядок із п'ятьма полями (формат
     * лабораторних робіт № 1–3) отримує {@link ParcelStatus#DEFAULT}. Сьоме поле
     * {@code dimensions} (лабораторна робота № 5) теж необов'язкове; без нього або з
     * порожнім значенням габарити дорівнюють {@link #NO_DIMENSIONS}.
     *
     * @param line рядок у форматі {@code id;weightKg;city;deliveryDays;express[;status[;dimensions]]}
     * @return посилка підтипу {@link RegularParcel} або {@link ExpressParcel}
     * @throws NullPointerException якщо {@code line} дорівнює {@code null}
     * @throws IllegalArgumentException якщо рядок порожній, має менше 5 або більше 7 полів,
     *         містить нечислові значення, невідомий статус або порушує інваріанти
     */
    public static Parcel fromCsv(String line) {
        Objects.requireNonNull(line, "Рядок не може бути null");
        if (line.isBlank()) {
            throw new IllegalArgumentException("порожній рядок");
        }
        String[] fields = ParcelFields.split(line);
        // Повідомлення для нестачі полів те саме, що в лабах № 1–3 (його містить еталонний звіт).
        if (fields.length < ParcelFields.FIELD_COUNT) {
            throw new IllegalArgumentException("очікується %d полів, отримано %d"
                    .formatted(ParcelFields.FIELD_COUNT, fields.length));
        }
        if (fields.length > ParcelFields.MAX_FIELD_COUNT) {
            throw new IllegalArgumentException("очікується не більше %d полів, отримано %d"
                    .formatted(ParcelFields.MAX_FIELD_COUNT, fields.length));
        }
        double weightKg = parseWeight(fields[ParcelFields.WEIGHT_KG]);
        int deliveryDays = parseDeliveryDays(fields[ParcelFields.DELIVERY_DAYS]);
        DeliveryKind kind = DeliveryKind.fromCsvFlag(fields[ParcelFields.EXPRESS]);
        ParcelStatus status = fields.length > ParcelFields.STATUS
                ? ParcelStatus.fromCsv(fields[ParcelFields.STATUS])
                : ParcelStatus.DEFAULT;
        String dimensions = fields.length > ParcelFields.DIMENSIONS
                ? fields[ParcelFields.DIMENSIONS]
                : NO_DIMENSIONS;
        return create(kind, fields[ParcelFields.ID], weightKg, fields[ParcelFields.CITY], deliveryDays,
                status, dimensions);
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
     * Обчислює вартість доставлення за тарифом конкретного підтипу.
     *
     * @return вартість у гривнях, більша за 0
     */
    public abstract double deliveryCost();

    /**
     * Обчислює гарантований термін доставлення за правилами конкретного підтипу.
     *
     * @return кількість днів, не менша за {@link #getDeliveryDays()}
     */
    public abstract int guaranteedDays();

    /**
     * Повертає ідентифікатор посилки.
     *
     * @return непорожній ідентифікатор
     */
    public final String getId() {
        return id;
    }

    /**
     * Повертає вагу посилки.
     *
     * @return вага в кілограмах, більша за 0
     */
    public final double getWeightKg() {
        return weightKg;
    }

    /**
     * Повертає місто призначення.
     *
     * @return непорожня назва міста
     */
    public final String getCity() {
        return city;
    }

    /**
     * Повертає заявлений термін доставлення з вхідних даних.
     *
     * @return кількість днів, не менше 0
     */
    public final int getDeliveryDays() {
        return deliveryDays;
    }

    /**
     * Повертає вид доставлення.
     *
     * @return {@link DeliveryKind#REGULAR} або {@link DeliveryKind#EXPRESS}
     */
    public final DeliveryKind getKind() {
        return kind;
    }

    /**
     * Повертає статус посилки.
     *
     * @return статус; для рядків CSV без шостого поля — {@link ParcelStatus#DEFAULT}
     */
    public final ParcelStatus getStatus() {
        return status;
    }

    /**
     * Повертає габарити посилки.
     *
     * @return {@code ДxШxВ} у сантиметрах або {@link #NO_DIMENSIONS}, якщо їх не задано
     */
    public final String getDimensions() {
        return dimensions;
    }

    /**
     * Повідомляє, чи це експрес-доставлення.
     *
     * @return {@code true} для {@link DeliveryKind#EXPRESS}
     */
    public final boolean isExpress() {
        // Значення enum — фіксовані екземпляри, тому порівняння через == коректне.
        return kind == DeliveryKind.EXPRESS;
    }

    /**
     * Повертає текстове подання посилки для налагодження та звітів.
     *
     * @return рядок на кшталт {@code UA-1001: 2.50 кг, Львів, 2 дн., звичайна}
     */
    @Override
    public final String toString() {
        return String.format(Locale.ROOT, "%s: %.2f кг, %s, %d дн., %s",
                id, weightKg, city, deliveryDays, kind.label());
    }

    /**
     * Порівнює посилки: однаковий підтип і однакові значення всіх полів, зокрема статусу й габаритів.
     *
     * <p>{@code getClass()} не дає вважати рівними звичайну й експрес-посилку з
     * однаковими полями: це різні відправлення з різним тарифом.
     *
     * @param other об'єкт для порівняння
     * @return {@code true}, якщо підтип і всі поля однакові
     */
    @Override
    public final boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || getClass() != other.getClass()) {
            return false;
        }
        Parcel parcel = (Parcel) other;
        return Double.compare(weightKg, parcel.weightKg) == 0
                && deliveryDays == parcel.deliveryDays
                && status == parcel.status
                && id.equals(parcel.id)
                && dimensions.equals(parcel.dimensions)
                && city.equals(parcel.city);
    }

    /**
     * Обчислює хеш-код, узгоджений з {@link #equals(Object)}.
     *
     * @return хеш-код за підтипом і всіма полями
     */
    @Override
    public final int hashCode() {
        return Objects.hash(getClass(), id, weightKg, city, deliveryDays, status, dimensions);
    }

    /* Ідентифікатор: не null і не порожній. */
    private static String validateId(String id) {
        Objects.requireNonNull(id, "id не може бути null");
        if (id.isBlank()) {
            throw new IllegalArgumentException("порожнє поле id");
        }
        return id;
    }

    /* Місто: не null і не порожнє. */
    private static String validateCity(String city) {
        Objects.requireNonNull(city, "city не може бути null");
        if (city.isBlank()) {
            throw new IllegalArgumentException("порожнє поле city");
        }
        return city;
    }

    /* Вага: скінченна і більша за 0. NaN порівняння "<= 0" не відсіює. */
    private static double validateWeight(double weightKg) {
        if (!Double.isFinite(weightKg)) {
            throw new IllegalArgumentException(
                    String.format(Locale.ROOT, "weightKg має бути скінченним числом: '%.2f'", weightKg));
        }
        if (weightKg <= 0) {
            throw new IllegalArgumentException(
                    String.format(Locale.ROOT, "weightKg має бути більшим за 0: '%.2f'", weightKg));
        }
        return weightKg;
    }

    /* Габарити: порожньо або ДxШxВ у см. Спільна перевірка для Parcel і ParcelRecord. */
    static String validateDimensions(String dimensions) {
        Objects.requireNonNull(dimensions, "dimensions не може бути null");
        if (!dimensions.isEmpty() && !DIMENSIONS.matcher(dimensions).matches()) {
            throw new IllegalArgumentException(
                    "dimensions має бути у форматі ДxШxВ (см), отримано '%s'".formatted(dimensions));
        }
        return dimensions;
    }

    /* Термін: не менше 0. */
    private static int validateDeliveryDays(int deliveryDays) {
        if (deliveryDays < 0) {
            throw new IllegalArgumentException(
                    String.format(Locale.ROOT, "deliveryDays не може бути від'ємним: '%d'", deliveryDays));
        }
        return deliveryDays;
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

    /**
     * Будівник посилки: поля задаються за іменами, а не за позицією.
     *
     * <p>{@link #build()} викликає {@link Parcel#create}, тому будівник не обходить
     * жодної перевірки базового типу чи підтипу.
     */
    public static final class Builder {

        private String id;
        private double weightKg;
        private String city;
        private int deliveryDays;
        private boolean express;
        private ParcelStatus status = ParcelStatus.DEFAULT;
        private String dimensions = NO_DIMENSIONS;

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
         * Задає статус посилки.
         *
         * @param value статус; за замовчуванням {@link ParcelStatus#DEFAULT}
         * @return цей будівник
         */
        public Builder status(ParcelStatus value) {
            this.status = value;
            return this;
        }

        /**
         * Задає габарити посилки.
         *
         * @param value {@code ДxШxВ} у см; за замовчуванням {@link Parcel#NO_DIMENSIONS}
         * @return цей будівник
         */
        public Builder dimensions(String value) {
            this.dimensions = value;
            return this;
        }

        /**
         * Створює посилку потрібного підтипу з повною перевіркою.
         *
         * @return нова незмінна посилка
         * @throws NullPointerException якщо не задано {@code id} або {@code city}
         * @throws IllegalArgumentException якщо порушено інваріант
         */
        public Parcel build() {
            return Parcel.create(DeliveryKind.of(express), id, weightKg, city, deliveryDays, status,
                    dimensions);
        }
    }
}
