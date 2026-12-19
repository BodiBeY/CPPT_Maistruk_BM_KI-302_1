package ua.lpnu.kzp;

/**
 * Вид доставлення посилки (варіант 15).
 *
 * <p>Множина видів фіксована, тому замість довільного тексту чи {@code boolean}
 * використовується enum. Кожна константа знає свій підпис для звіту та значення
 * поля {@code express} у CSV.
 */
public enum DeliveryKind {

    /** Звичайне доставлення; у CSV {@code express = false}. */
    REGULAR("звичайна", "false"),

    /** Експрес-доставлення; у CSV {@code express = true}. */
    EXPRESS("експрес", "true");

    private final String label;
    private final String csvFlag;

    /* Конструктор enum викликає JVM один раз для кожної константи. */
    DeliveryKind(String label, String csvFlag) {
        this.label = label;
        this.csvFlag = csvFlag;
    }

    /**
     * Повертає підпис виду доставлення для звіту.
     *
     * @return {@code звичайна} або {@code експрес}
     */
    public String label() {
        return label;
    }

    /**
     * Повертає значення поля {@code express} у CSV для цього виду.
     *
     * @return {@code false} або {@code true}
     */
    public String csvFlag() {
        return csvFlag;
    }

    /**
     * Перетворює текст поля {@code express} на вид доставлення.
     *
     * <p>Приймається рівно {@code true} або {@code false}: {@code Boolean.parseBoolean}
     * повернув би {@code false} для будь-якого іншого тексту й приховав помилку.
     *
     * @param text значення поля з CSV
     * @return відповідний вид доставлення
     * @throws IllegalArgumentException якщо текст не {@code true} і не {@code false}
     */
    public static DeliveryKind fromCsvFlag(String text) {
        for (DeliveryKind kind : values()) {
            if (kind.csvFlag.equals(text)) {
                return kind;
            }
        }
        throw new IllegalArgumentException(
                "express має бути true або false, отримано '%s'".formatted(text));
    }

    /**
     * Повертає вид доставлення за логічною ознакою експрес-доставлення.
     *
     * @param express {@code true} для експрес-доставлення
     * @return {@link #EXPRESS} або {@link #REGULAR}
     */
    public static DeliveryKind of(boolean express) {
        return express ? EXPRESS : REGULAR;
    }
}
