package ua.lpnu.kzp;

import java.util.List;

/** Перетворює рядки вхідного файла на об'єкти {@link Parcel} і збирає помилки. */
public final class ParcelProcessor {

    /* Позначка порядку байтів, яку Блокнот Windows може додати на початок UTF-8 файла. */
    private static final char BYTE_ORDER_MARK = '﻿';

    /* Забороняє створення екземплярів службового класу. */
    private ParcelProcessor() {
    }

    /**
     * Створює посилку з кожного рядка; хибні рядки потрапляють до переліку помилок.
     *
     * <p>Хибний рядок не зупиняє обробку. Посилка додається до статистики лише
     * після успішного створення об'єкта, тобто після всіх перевірок.
     *
     * @param lines рядки вхідного файла в порядку читання
     * @return коректні посилки та повідомлення про помилки
     */
    public static ParcelStatistics process(List<String> lines) {
        ParcelStatistics statistics = new ParcelStatistics();
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            if (index == 0 && !line.isEmpty() && line.charAt(0) == BYTE_ORDER_MARK) {
                line = line.substring(1);
            }
            int lineNumber = index + 1;
            // Помилку одного рядка перехоплюємо тут, де відомий його номер.
            try {
                statistics.addValid(Parcel.fromCsv(line));
            } catch (IllegalArgumentException exception) {
                statistics.addError(lineNumber, exception.getMessage());
            }
        }
        return statistics;
    }
}
