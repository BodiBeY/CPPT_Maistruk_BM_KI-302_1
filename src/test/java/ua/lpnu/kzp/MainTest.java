package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Наскрізні перевірки режимів командного рядка та роботи з файлами. */
class MainTest {

    @TempDir
    Path tempDir;

    private final ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(outBytes, true, StandardCharsets.UTF_8);
    private final PrintStream err = new PrintStream(errBytes, true, StandardCharsets.UTF_8);

    private String out() {
        return outBytes.toString(StandardCharsets.UTF_8);
    }

    private String err() {
        return errBytes.toString(StandardCharsets.UTF_8);
    }

    @Test
    void helpPrintsUsage() {
        assertEquals(Main.EXIT_OK, Main.run(new String[] {"--help"}, out, err));
        assertTrue(out().contains("Використання"), out());
    }

    @Test
    void versionPrintsVersionWithBuildNumber() {
        assertEquals(Main.EXIT_OK, Main.run(new String[] {"--version"}, out, err));
        assertTrue(out().strip().matches("\\d+\\.\\d+\\.\\d+\\+\\w+"), out());
    }

    @Test
    void unknownArgumentIsUsageError() {
        assertEquals(Main.EXIT_USAGE, Main.run(new String[] {"--bogus"}, out, err));
        assertTrue(err().contains("невідомий аргумент"), err());
    }

    @Test
    void missingPathAfterInputIsUsageError() {
        assertEquals(Main.EXIT_USAGE, Main.run(new String[] {"--input"}, out, err));
    }

    @Test
    void missingInputFileIsReported() {
        Path missing = tempDir.resolve("missing.csv");
        String[] args = {"--input", missing.toString(), "--output", tempDir.resolve("r.txt").toString()};
        assertEquals(Main.EXIT_IO_ERROR, Main.run(args, out, err));
        assertTrue(err().contains("файл не знайдено"), err());
    }

    @Test
    void reportIsPrintedAndWrittenInUtf8() throws IOException {
        Path input = tempDir.resolve("input-uk.csv");
        Files.writeString(input, String.join("\n",
                "UA-1;2.00;Львів;3;true",
                "UA-2;4.00;Київ;6;false",
                "UA-3;зламано;Одеса;1;true"), StandardCharsets.UTF_8);
        // Назви файлів латиницею: не кожна ОС/локаль CI підтримує кирилицю в шляхах.
        // Підкаталог ще не існує: програма має створити його сама.
        Path output = tempDir.resolve("reports").resolve("report.txt");

        int code = Main.run(new String[] {"--input", input.toString(), "--output", output.toString()}, out, err);

        assertEquals(Main.EXIT_OK, code, err());
        String fileText = Files.readString(output, StandardCharsets.UTF_8);
        assertTrue(out().startsWith(fileText), "Консоль і файл мають містити той самий звіт");
        assertTrue(fileText.contains("3.00"), fileText);
        assertTrue(fileText.contains("(посилка UA-2)"), fileText);
        assertTrue(fileText.contains("Рядок 3: weightKg не є числом: 'зламано'"), fileText);
    }

    @Test
    void fileWithoutValidRecordsReturnsSpecialCode() throws IOException {
        Path input = tempDir.resolve("bad.csv");
        Files.writeString(input, "\nUA-1;-1;Київ;1;true\n", StandardCharsets.UTF_8);
        Path output = tempDir.resolve("r.txt");

        int code = Main.run(new String[] {"--input", input.toString(), "--output", output.toString()}, out, err);

        assertEquals(Main.EXIT_NO_VALID_RECORDS, code);
        assertTrue(Files.exists(output));
    }
}
