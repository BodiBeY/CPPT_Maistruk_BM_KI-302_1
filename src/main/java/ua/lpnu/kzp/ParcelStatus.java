package ua.lpnu.kzp;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Статус посилки (варіант 15, лабораторна робота № 4).
 *
 * <p>У CSV статус — необов'язкове шосте поле зі значенням, що дорівнює імені
 * константи ({@code CREATED}, {@code IN_TRANSIT}, {@code DELIVERED}). Рядки з
 * п'ятьма полями (формат лабораторних робіт № 1–3) отримують {@link #DEFAULT}.
 */
public enum ParcelStatus {

    /** Посилку зареєстровано, але ще не відправлено. */
    CREATED("створено"),

    /** Посилка в дорозі. */
    IN_TRANSIT("у дорозі"),

    /** Посилку доставлено. */
    DELIVERED("доставлено");

    /** Статус для рядків без шостого поля. */
    public static final ParcelStatus DEFAULT = CREATED;

    private final String label;

    /* Конструктор enum викликає JVM один раз для кожної константи. */
    ParcelStatus(String label) {
        this.label = label;
    }

    /**
     * Повертає підпис статусу для звіту.
     *
     * @return {@code створено}, {@code у дорозі} або {@code доставлено}
     */
    public String label() {
        return label;
    }

    /**
     * Перетворює текст шостого поля CSV на статус.
     *
     * <p>Приймається лише точне ім'я константи. {@code valueOf} кинув би виняток
     * без зрозумілого повідомлення, тому пошук виконується потоком по {@link #values()}.
     *
     * @param text значення поля
     * @return відповідний статус
     * @throws IllegalArgumentException якщо текст не є іменем жодної константи
     */
    public static ParcelStatus fromCsv(String text) {
        return Arrays.stream(values())
                .filter(status -> status.name().equals(text))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "status має бути одним із %s, отримано '%s'".formatted(allowedValues(), text)));
    }

    /* Перелік допустимих значень для повідомлення про помилку. */
    private static String allowedValues() {
        return Arrays.stream(values())
                .map(ParcelStatus::name)
                .collect(Collectors.joining(", "));
    }
}
