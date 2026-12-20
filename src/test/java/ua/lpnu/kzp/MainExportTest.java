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

/** Перевіряє режим {@code --export}. */
class MainExportTest {

    @TempDir
    Path tempDir;

    private final ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(outBytes, true, StandardCharsets.UTF_8);
    private final PrintStream err = new PrintStream(errBytes, true, StandardCharsets.UTF_8);

    @Test
    void exportWritesCsvAndReportsRoundTrip() throws IOException {
        Path csv = tempDir.resolve("out").resolve("parcels.csv");
        Path report = tempDir.resolve("report.txt");
        int code = Main.run(new String[] {"--input", Path.of("data", "parcels-lab05.csv").toString(),
            "--output", report.toString(), "--export", csv.toString()}, out, err);

        assertEquals(Main.EXIT_OK, code);
        assertTrue(Files.exists(csv));
        String text = Files.readString(report, StandardCharsets.UTF_8);
        assertTrue(text.contains("Заголовок: місто,габарити,статус,номер,вага"), text);
        assertTrue(text.contains("Записів у сховищі: 6"), text);
        assertTrue(text.contains("CSV-записів із заголовком: 7"), text);
        assertTrue(text.contains("Відновлених об'єктів: 6"), text);
        assertTrue(text.contains("Round-trip: так, списки рівні"), text);
    }

    @Test
    void exportWithoutPathIsUsageError() {
        assertEquals(Main.EXIT_USAGE, Main.run(new String[] {"--export"}, out, err));
        assertTrue(errBytes.toString(StandardCharsets.UTF_8).contains("--export"));
    }

    @Test
    void exportToDirectoryReportsErrorWithCause() throws IOException {
        Path directory = Files.createDirectory(tempDir.resolve("dir"));
        int code = Main.run(new String[] {"--output", tempDir.resolve("r.txt").toString(),
            "--export", directory.toString()}, out, err);
        assertEquals(Main.EXIT_IO_ERROR, code);
        String message = errBytes.toString(StandardCharsets.UTF_8);
        assertTrue(message.contains("Помилка CSV-експорту: Не вдалося записати CSV"), message);
        assertTrue(message.contains("причина: java.nio.file."), message);
    }

    @Test
    void reportWithoutExportHasNoCsvSection() throws IOException {
        Path report = tempDir.resolve("plain.txt");
        Main.run(new String[] {"--output", report.toString()}, out, err);
        assertTrue(!Files.readString(report, StandardCharsets.UTF_8).contains("CSV-експорт"));
    }
}
