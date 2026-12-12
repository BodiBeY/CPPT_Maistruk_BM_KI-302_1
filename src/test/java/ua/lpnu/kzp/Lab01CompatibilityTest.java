package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Доводить, що перебудова на класи не змінила зовнішньої поведінки.
 *
 * <p>Файл {@code lab01-expected-report.txt} — звіт, який сформувала версія 1.0.0
 * (лабораторна робота № 1) на тому самому {@code data/input.csv}.
 */
class Lab01CompatibilityTest {

    @Test
    void reportForSampleDataMatchesLab01Output() throws IOException {
        // Arrange: контрольний вхід і збережений вивід попередньої роботи.
        List<String> input = FileReport.readLines(Path.of("data", "input.csv"));
        String expected;
        try (InputStream stream = getClass().getResourceAsStream("/lab01-expected-report.txt")) {
            assertNotNull(stream, "Немає еталонного звіту лабораторної роботи № 1");
            expected = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }

        // Act: той самий заголовок файла, що й під час запуску з каталогу проєкту.
        String actual = ReportFormatter.format(ParcelProcessor.process(input), "data/input.csv");

        // Assert: порівнюємо рядок за рядком, щоб не залежати від CRLF/LF.
        assertEquals(expected.lines().toList(), actual.lines().toList());
    }
}
