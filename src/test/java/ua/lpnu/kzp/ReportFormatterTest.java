package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;

/** Перевіряє текст звіту та незалежність форматування від локалі. */
class ReportFormatterTest {

    @Test
    void decimalSeparatorIsDotEvenWithUkrainianLocale() {
        Locale original = Locale.getDefault();
        try {
            // В українській локалі десятковий роздільник — кома.
            Locale.setDefault(Locale.forLanguageTag("uk-UA"));
            ParcelStatistics stats = ParcelProcessor.process(List.of("UA-1;2.5;Київ;1;true"));
            String report = ReportFormatter.format(stats, "input.csv");
            assertTrue(report.contains("2.50"), report);
            assertFalse(report.contains("2,50"), report);
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void reportContainsAllIndicatorsAndErrors() {
        ParcelStatistics stats = ParcelProcessor.process(List.of(
                "UA-1;1.00;Київ;3;true",
                "UA-2;абв;Львів;1;false"));
        String report = ReportFormatter.format(stats, "input.csv");

        assertTrue(report.contains("Коректних записів"), report);
        assertTrue(report.contains("Середня вага, кг"), report);
        assertTrue(report.contains("Найбільший термін, дн."), report);
        assertTrue(report.contains("(посилка UA-1)"), report);
        assertTrue(report.contains("Експрес-доставлень"), report);
        assertTrue(report.contains("Пропущено рядків: 1"), report);
        assertTrue(report.contains("Рядок 2: weightKg не є числом"), report);
    }

    @Test
    void reportUsesPlatformLineSeparator() {
        ParcelStatistics stats = ParcelProcessor.process(List.of("UA-1;1.00;Київ;3;true"));
        String report = ReportFormatter.format(stats, "input.csv");
        assertTrue(report.endsWith(System.lineSeparator()), "Звіт має закінчуватися %n");
    }

    @Test
    void reportWarnsWhenThereAreNoValidRecords() {
        ParcelStatistics stats = ParcelProcessor.process(List.of("зламаний рядок"));
        String report = ReportFormatter.format(stats, "input.csv");
        assertTrue(report.contains("немає жодного коректного запису"), report);
        assertTrue(report.contains("—"), report);
    }
}
