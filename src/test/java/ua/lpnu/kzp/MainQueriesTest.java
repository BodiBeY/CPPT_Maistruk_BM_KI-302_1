package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Перевіряє режими --queries і --find. */
class MainQueriesTest {

    @TempDir
    Path tempDir;

    private final PrintStream out = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);
    private final ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
    private final PrintStream err = new PrintStream(errBytes, true, StandardCharsets.UTF_8);

    private String runAndRead(String... extra) throws IOException {
        Path output = tempDir.resolve("report.txt");
        String[] base = {"--input", Path.of("data", "parcels-lab04.csv").toString(), "--output", output.toString()};
        String[] args = new String[base.length + extra.length];
        System.arraycopy(base, 0, args, 0, base.length);
        System.arraycopy(extra, 0, args, base.length, extra.length);
        assertEquals(Main.EXIT_OK, Main.run(args, out, err));
        return Files.readString(output, StandardCharsets.UTF_8);
    }

    @Test
    void queriesSectionListsAllFiveResults() throws IOException {
        String report = runAndRead("--queries");
        assertTrue(report.contains("1. У дорозі (filter): UA-2001, UA-2003, UA-2005, UA-2006"), report);
        assertTrue(report.contains("2. Міста (map, distinct): Львів, Київ, Одеса, Харків, Дніпро"), report);
        assertTrue(report.contains("Львів=2, Київ=2, Одеса=2, Харків=1, Дніпро=1"), report);
        assertTrue(report.contains("кількість=8, сума=35.65, мін=0.50, макс=12.40, середня=4.46"), report);
        assertTrue(report.contains("UA-2003 (12.40), UA-2007 (8.00), UA-2004 (5.20), UA-2005 (5.20), UA-2001 (2.50)"),
                report);
    }

    @Test
    void findReportsFoundAndMissingParcel() throws IOException {
        assertTrue(runAndRead("--find", "UA-2003").contains("Пошук UA-2003 (Optional): знайдено — UA-2003: 12.40 кг"));
        assertTrue(runAndRead("--find", "UA-9999").contains("Пошук UA-9999 (Optional): не знайдено"));
    }

    @Test
    void findWithoutIdIsUsageError() {
        assertEquals(Main.EXIT_USAGE, Main.run(new String[] {"--find"}, out, err));
        assertTrue(errBytes.toString(StandardCharsets.UTF_8).contains("--find"));
    }

    @Test
    void reportWithoutFlagsHasNoQueriesSection() throws IOException {
        assertFalse(runAndRead().contains("Запити Stream API"));
    }

    @Test
    void lab04FileReportsInvalidStatusAndExtraField() throws IOException {
        String report = runAndRead();
        assertTrue(report.contains("Рядок 9: status має бути одним із CREATED, IN_TRANSIT, DELIVERED, отримано 'LOST'"),
                report);
        // Лаба № 5: сьоме поле — габарити, тож рядок 10 і далі відхиляється, але вже через формат 'x'.
        assertTrue(report.contains("Рядок 10: dimensions має бути у форматі ДxШxВ (см), отримано 'x'"), report);
    }
}
