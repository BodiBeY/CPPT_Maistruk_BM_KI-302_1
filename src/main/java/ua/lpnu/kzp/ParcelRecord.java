package ua.lpnu.kzp;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Плоский запис посилки для CSV-експорту (варіант 15, лабораторна робота № 5).
 *
 * <p>Поля варіанта: {@code trackingNumber}, {@code weightKg}, {@code dimensions},
 * {@code city}, {@code status}; ключ round-trip — {@code trackingNumber}.
 * Стовпці описано анотацією {@link CsvColumn}; {@link CsvExporter} упорядковує їх за
 * Java-іменем поля, тож заголовок має вигляд {@link #header()}. Вид доставлення й термін
 * не входять до запису варіанта і не експортуються.
 *
 * <p>Об'єкт незмінний; {@link #equals(Object)} порівнює всі п'ять полів.
 */
public final class ParcelRecord {

    /* Заголовок CSV у порядку стовпців експортера (сортування Java-імен полів). */
    private static final List<String> HEADER = List.of("місто", "габарити", "статус", "номер", "вага");

    /* Індекси полів у CSV-записі — той самий порядок, що й у заголовку. */
    private static final int CITY = 0;
    private static final int DIMENSIONS = 1;
    private static final int STATUS = 2;
    private static final int TRACKING_NUMBER = 3;
    private static final int WEIGHT_KG = 4;

    @CsvColumn("номер")
    private final String trackingNumber;

    @CsvColumn("вага")
    private final double weightKg;

    @CsvColumn("габарити")
    private final String dimensions;

    @CsvColumn("місто")
    private final String city;

    @CsvColumn("статус")
    private final ParcelStatus status;

    /**
     * Повертає заголовок CSV у порядку стовпців експортера.
     *
     * @return незмінний список {@code [місто, габарити, статус, номер, вага]}
     */
    public static List<String> header() {
        return HEADER;
    }

    /**
     * Створює перевірений запис.
     *
     * @param trackingNumber номер посилки, непорожній
     * @param weightKg вага в кілограмах, скінченна і більша за 0
     * @param dimensions габарити {@code ДxШxВ} у см або порожній рядок
     * @param city місто, непорожнє
     * @param status статус посилки
     * @throws NullPointerException якщо будь-який посилальний аргумент дорівнює {@code null}
     * @throws IllegalArgumentException якщо порушено інваріант
     */
    public ParcelRecord(String trackingNumber, double weightKg, String dimensions, String city,
                        ParcelStatus status) {
        this.trackingNumber = requireText(trackingNumber, "trackingNumber");
        if (!Double.isFinite(weightKg) || weightKg <= 0) {
            throw new IllegalArgumentException(
                    String.format(Locale.ROOT, "weightKg має бути скінченним і більшим за 0: '%s'", weightKg));
        }
        this.weightKg = weightKg;
        this.dimensions = Parcel.validateDimensions(dimensions);
        this.city = requireText(city, "city");
        this.status = Objects.requireNonNull(status, "status не може бути null");
    }

    /**
     * Створює запис з посилки будь-якого підтипу.
     *
     * @param parcel посилка
     * @return запис з номером, вагою, габаритами, містом і статусом посилки
     */
    public static ParcelRecord from(Parcel parcel) {
        Objects.requireNonNull(parcel, "parcel не може бути null");
        return new ParcelRecord(parcel.getId(), parcel.getWeightKg(), parcel.getDimensions(),
                parcel.getCity(), parcel.getStatus());
    }

    /**
     * Розбирає один CSV-запис у порядку {@link #header()}.
     *
     * @param line текст одного запису
     * @return відновлений запис
     * @throws DataStorageException якщо запис має не 5 полів, вага не є числом,
     *         статус невідомий або порушено інваріант
     */
    public static ParcelRecord fromCsv(String line) throws DataStorageException {
        return fromFields(CsvParser.parse(line));
    }

    /**
     * Створює запис з уже розібраних полів у порядку {@link #header()}.
     *
     * @param fields п'ять значень: місто, габарити, статус, номер, вага
     * @return відновлений запис
     * @throws DataStorageException якщо полів не 5, вага не є числом, статус невідомий
     *         або порушено інваріант; першопричина доступна через {@code getCause()}
     */
    public static ParcelRecord fromFields(List<String> fields) throws DataStorageException {
        Objects.requireNonNull(fields, "fields не може бути null");
        if (fields.size() != HEADER.size()) {
            throw new DataStorageException("очікується %d полів CSV, отримано %d"
                    .formatted(HEADER.size(), fields.size()));
        }
        double weightKg;
        try {
            weightKg = Double.parseDouble(fields.get(WEIGHT_KG));
        } catch (NumberFormatException exception) {
            throw new DataStorageException(
                    "вага не є числом: '%s'".formatted(fields.get(WEIGHT_KG)), exception);
        }
        ParcelStatus status;
        try {
            status = ParcelStatus.fromCsv(fields.get(STATUS));
        } catch (IllegalArgumentException exception) {
            throw new DataStorageException(
                    "невідомий статус: '%s'".formatted(fields.get(STATUS)), exception);
        }
        try {
            return new ParcelRecord(fields.get(TRACKING_NUMBER), weightKg, fields.get(DIMENSIONS),
                    fields.get(CITY), status);
        } catch (IllegalArgumentException exception) {
            throw new DataStorageException("некоректний запис посилки: " + exception.getMessage(),
                    exception);
        }
    }

    /**
     * Повертає номер посилки — ключ round-trip.
     *
     * @return непорожній номер
     */
    public String getTrackingNumber() {
        return trackingNumber;
    }

    /**
     * Повертає вагу.
     *
     * @return вага в кілограмах
     */
    public double getWeightKg() {
        return weightKg;
    }

    /**
     * Повертає габарити.
     *
     * @return {@code ДxШxВ} у см або порожній рядок
     */
    public String getDimensions() {
        return dimensions;
    }

    /**
     * Повертає місто.
     *
     * @return непорожня назва міста
     */
    public String getCity() {
        return city;
    }

    /**
     * Повертає статус.
     *
     * @return статус посилки
     */
    public ParcelStatus getStatus() {
        return status;
    }

    /**
     * Порівнює записи за всіма п'ятьма полями.
     *
     * @param other об'єкт для порівняння
     * @return {@code true}, якщо це {@code ParcelRecord} з тими самими значеннями
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof ParcelRecord record)) {
            return false;
        }
        return Double.compare(weightKg, record.weightKg) == 0
                && trackingNumber.equals(record.trackingNumber)
                && dimensions.equals(record.dimensions)
                && city.equals(record.city)
                && status == record.status;
    }

    /**
     * Обчислює хеш-код, узгоджений з {@link #equals(Object)}.
     *
     * @return хеш-код за всіма полями
     */
    @Override
    public int hashCode() {
        return Objects.hash(trackingNumber, weightKg, dimensions, city, status);
    }

    /**
     * Повертає текстове подання для налагодження.
     *
     * @return рядок на кшталт {@code UA-3001: 2.5 кг, 30x20x10, Львів, IN_TRANSIT}
     */
    @Override
    public String toString() {
        return "%s: %s кг, %s, %s, %s".formatted(trackingNumber, weightKg,
                dimensions.isEmpty() ? "—" : dimensions, city, status);
    }

    /* Непорожній текст. */
    private static String requireText(String value, String name) {
        Objects.requireNonNull(value, name + " не може бути null");
        if (value.isBlank()) {
            throw new IllegalArgumentException("порожнє поле " + name);
        }
        return value;
    }
}
