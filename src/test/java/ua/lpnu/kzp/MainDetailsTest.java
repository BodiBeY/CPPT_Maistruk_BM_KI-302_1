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

/** Перевіряє режим --details і те, що без нього звіт не змінився. */
class MainDetailsTest {

    @TempDir
    Path tempDir;

    private final ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
    private final PrintStream out = new PrintStream(outBytes, true, StandardCharsets.UTF_8);
    private final PrintStream err = new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8);

    @Test
    void detailsFlagAddsCostSectionToConsoleAndFile() throws IOException {
        Path output = tempDir.resolve("details.txt");
        String[] args = {"--input", Path.of("data", "input.csv").toString(),
            "--output", output.toString(), "--details"};

        assertEquals(Main.EXIT_OK, Main.run(args, out, err));

        String fileText = Files.readString(output, StandardCharsets.UTF_8);
        assertTrue(fileText.contains("Вартість і гарантований термін"), fileText);
        // 5 коректних посилок із data/input.csv: 3 звичайні та 2 експрес.
        assertTrue(fileText.contains("Загальна вартість, грн"), fileText);
        assertTrue(fileText.contains("488.55"), fileText);
        assertTrue(outBytes.toString(StandardCharsets.UTF_8).contains("488.55"));
    }

    @Test
    void reportWithoutFlagHasNoDetailsSection() throws IOException {
        Path output = tempDir.resolve("plain.txt");
        String[] args = {"--input", Path.of("data", "input.csv").toString(), "--output", output.toString()};

        assertEquals(Main.EXIT_OK, Main.run(args, out, err));

        assertFalse(Files.readString(output, StandardCharsets.UTF_8).contains("Вартість"));
    }
}
