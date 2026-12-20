package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Перевіряє документний {@link CsvParser}. */
class CsvParserTest {

    @Test
    void parsesSimpleRecords() throws DataStorageException {
        assertEquals(List.of(List.of("a", "b"), List.of("c", "d")), CsvParser.parseDocument("a,b\nc,d\n"));
    }

    @Test
    void quotedCommaQuoteAndNewlineAreData() throws DataStorageException {
        List<List<String>> rows = CsvParser.parseDocument("\"Київ, Оболонь\",\"Харків \"\"Центр\"\"\",\"1\n2\"\n");
        assertEquals(List.of(List.of("Київ, Оболонь", "Харків \"Центр\"", "1\n2")), rows);
    }

    @Test
    void splitWouldBreakQuotedComma() throws DataStorageException {
        String line = "\"Київ, Оболонь\",UA-1";
        assertEquals(3, line.split(",").length);
        assertEquals(2, CsvParser.parse(line).size());
    }

    @Test
    void lfCrlfAndCrGiveSameRecords() throws DataStorageException {
        List<List<String>> expected = List.of(List.of("a", "b"), List.of("c", "d"));
        assertEquals(expected, CsvParser.parseDocument("a,b\nc,d\n"));
        assertEquals(expected, CsvParser.parseDocument("a,b\r\nc,d\r\n"));
        assertEquals(expected, CsvParser.parseDocument("a,b\rc,d"));
        // Перенесення всередині лапок зберігається як є, навіть \r\n.
        assertEquals(List.of(List.of("x\r\ny")), CsvParser.parseDocument("\"x\r\ny\"\r\n"));
    }

    @Test
    void emptyFieldsAndEmptyDocument() throws DataStorageException {
        assertEquals(List.of(), CsvParser.parseDocument(""));
        assertEquals(List.of(List.of("a", "", "")), CsvParser.parseDocument("a,,\n"));
        assertEquals(List.of(List.of("")), CsvParser.parseDocument("\"\""));
    }

    @Test
    void rejectsBrokenQuotes() {
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument("\"не закрито\n"));
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument("\"ab\"c,d"));
        assertThrows(DataStorageException.class, () -> CsvParser.parseDocument(null));
    }

    @Test
    void parseRequiresExactlyOneRecord() {
        assertThrows(DataStorageException.class, () -> CsvParser.parse("a\nb"));
        assertThrows(DataStorageException.class, () -> CsvParser.parse(""));
    }
}
