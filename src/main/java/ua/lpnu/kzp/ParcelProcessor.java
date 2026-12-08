package ua.lpnu.kzp;

import java.util.List;
import java.util.Optional;

/** Обробляє рядки вхідного файла за схемою «прочитати → перевірити → перетворити → врахувати». */
public final class ParcelProcessor {

    /* Позначка порядку байтів, яку Блокнот Windows може додати на початок UTF-8 файла. */
    private static final char BYTE_ORDER_MARK = '﻿';

    /* Забороняє створення екземплярів службового класу. */
    private ParcelProcessor() {
    }

    /**
     * Перевіряє кожен рядок і обчислює показники лише за коректними записами.
     *
     * <p>Хибний рядок не зупиняє обробку: його номер і причина потрапляють
     * до {@link ParcelStatistics#errors()}.
     *
     * @param lines рядки вхідного файла в порядку читання
     * @return накопичені показники та повідомлення про помилки
     */
    public static ParcelStatistics process(List<String> lines) {
        ParcelStatistics statistics = new ParcelStatistics();
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            if (index == 0 && !line.isEmpty() && line.charAt(0) == BYTE_ORDER_MARK) {
                line = line.substring(1);
            }
            int lineNumber = index + 1;
            Optional<String> error = ParcelFields.validate(line);
            if (error.isPresent()) {
                statistics.addError(lineNumber, error.get());
            } else {
                // До статистики потрапляють лише записи, які пройшли всі перевірки.
                statistics.addValid(ParcelFields.split(line));
            }
        }
        return statistics;
    }
}
