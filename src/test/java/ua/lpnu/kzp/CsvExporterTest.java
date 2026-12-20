package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Перевіряє універсальний {@link CsvExporter} на класах, не пов'язаних із посилками. */
class CsvExporterTest {

    @TempDir
    Path tempDir;

    /* Базовий клас з анотованим полем — перевіряє обхід суперкласів. */
    static class Item {
        @CsvColumn("код")
        private final String code;

        Item(String code) {
            this.code = code;
        }
    }

    /* Інший предметний клас: експортер нічого про нього не знає. */
    static final class Book extends Item {
        @CsvColumn("назва")
        private final String title;
        @CsvColumn("рік")
        private final int year;
        @CsvColumn("примітка")
        private final String note;
        @SuppressWarnings("unused")
        private final String hidden = "не експортується";

        Book(String code, String title, int year, String note) {
            super(code);
            this.title = title;
            this.year = year;
            this.note = note;
        }
    }

    /* Клас без жодного анотованого поля. */
    static final class Plain {
        @SuppressWarnings("unused")
        private final int value = 1;
    }

    @Test
    void annotationIsVisibleAtRuntimeOnFieldsOnly() throws NoSuchFieldException {
        Retention retention = CsvColumn.class.getAnnotation(Retention.class);
        Target target = CsvColumn.class.getAnnotation(Target.class);
        assertEquals(RetentionPolicy.RUNTIME, retention.value());
        assertEquals(List.of(ElementType.FIELD), Arrays.asList(target.value()));
        assertEquals("номер",
                ParcelRecord.class.getDeclaredField("trackingNumber").getAnnotation(CsvColumn.class).value());
    }

    @Test
    void headerIsSortedByJavaFieldNameIncludingSuperclass() throws DataStorageException {
        // code, note, title, year — сортування Java-імен; тексти — з анотації.
        assertEquals("код,примітка,назва,рік", CsvExporter.header(Book.class));
    }

    @Test
    void exportsAnyAnnotatedClassWithEscaping() throws DataStorageException {
        String csv = CsvExporter.toCsv(Book.class, List.of(
                new Book("B-1", "Тіні, забутих предків", 1911, null),
                new Book("B-2", "Слово \"Мойсей\"", 1905, "рядок 1\nрядок 2")));
        String nl = System.lineSeparator();
        assertEquals("код,примітка,назва,рік" + nl
                + "B-1,,\"Тіні, забутих предків\",1911" + nl
                + "B-2,\"рядок 1\nрядок 2\",\"Слово \"\"Мойсей\"\"\",1905" + nl, csv);
    }

    @Test
    void emptyListGivesHeaderOnly() throws DataStorageException {
        assertEquals("код,примітка,назва,рік" + System.lineSeparator(), CsvExporter.toCsv(Book.class, List.of()));
    }

    @Test
    void escapeRules() {
        assertEquals("abc", CsvExporter.escape("abc"));
        assertEquals("\"a,b\"", CsvExporter.escape("a,b"));
        assertEquals("\"a\"\"b\"", CsvExporter.escape("a\"b"));
        assertEquals("\"a\nb\"", CsvExporter.escape("a\nb"));
        assertEquals("\"a\rb\"", CsvExporter.escape("a\rb"));
        assertEquals("", CsvExporter.escape(""));
    }

    @Test
    void classWithoutAnnotatedFieldsIsRejected() {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> CsvExporter.toCsv(Plain.class, List.of(new Plain())));
        assertTrue(exception.getMessage().contains("@CsvColumn"), exception.getMessage());
    }

    @Test
    void nullRecordIsRejected() {
        List<Book> books = Arrays.asList(new Book("B-1", "Т", 2000, null), null);
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> CsvExporter.toCsv(Book.class, books));
        assertEquals("Запис 2 дорівнює null", exception.getMessage());
    }

    @Test
    void writesUtf8AndCreatesDirectories() throws Exception {
        Path path = tempDir.resolve("a").resolve("b").resolve("books.csv");
        CsvExporter.write(path, Book.class, List.of(new Book("B-1", "Їжак", 2000, "ґ")));
        byte[] bytes = Files.readAllBytes(path);
        assertEquals(CsvExporter.toCsv(Book.class, List.of(new Book("B-1", "Їжак", 2000, "ґ"))),
                new String(bytes, StandardCharsets.UTF_8));
        // «Ї» у UTF-8 — два байти D0 87.
        assertTrue(new String(bytes, StandardCharsets.ISO_8859_1).contains("\u00D0\u0087"));
    }

    @Test
    void rewriteTruncatesOldContent() throws Exception {
        Path path = tempDir.resolve("books.csv");
        CsvExporter.write(path, Book.class, List.of(new Book("B-1", "Довга назва", 2000, "x"),
                new Book("B-2", "Ще одна", 2001, "y")));
        CsvExporter.write(path, Book.class, List.of());
        assertEquals(CsvExporter.header(Book.class) + System.lineSeparator(),
                Files.readString(path, StandardCharsets.UTF_8));
    }

    @Test
    void fileErrorKeepsIoExceptionAsCause() throws IOException {
        Path directory = Files.createDirectory(tempDir.resolve("not-a-file"));
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> CsvExporter.write(directory, Book.class, List.of()));
        assertInstanceOf(IOException.class, exception.getCause());
        assertTrue(exception.getMessage().startsWith("Не вдалося записати CSV"), exception.getMessage());
    }
}
