package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Перевіряє експорт, імпорт і round-trip записів посилок. */
class ParcelCsvStoreTest {

    @TempDir
    Path tempDir;

    /* Контрольний набір data/parcels-lab05.csv: 6 коректних посилок і один хибний рядок. */
    private static List<ParcelRecord> lab05Records() throws IOException {
        ParcelStatistics stats = ParcelProcessor.process(
                FileReport.readLines(Path.of("data", "parcels-lab05.csv")));
        return stats.parcels().stream().map(ParcelRecord::from).toList();
    }

    @Test
    void controlSetHasSixRecordsAndOneError() throws IOException {
        ParcelStatistics stats = ParcelProcessor.process(
                FileReport.readLines(Path.of("data", "parcels-lab05.csv")));
        assertEquals(6, stats.validCount());
        assertEquals(List.of("Рядок 7: dimensions має бути у форматі ДxШxВ (см), отримано '30x20'"), stats.errors());
    }

    @Test
    void roundTripOfControlSet() throws Exception {
        List<ParcelRecord> original = lab05Records();
        Path path = tempDir.resolve("parcels.csv");
        ParcelCsvStore.RoundTrip check = ParcelCsvStore.exportAndVerify(path, original);

        assertEquals(6, check.stored());
        assertEquals(7, check.csvRecords());
        assertEquals(7, check.physicalLines());
        assertEquals(6, check.restored());
        assertTrue(check.equal());
        assertEquals(original, ParcelCsvStore.read(path));
        // Ключ round-trip — номер: порядок і номери збігаються.
        assertEquals(original.stream().map(ParcelRecord::getTrackingNumber).toList(),
                ParcelCsvStore.read(path).stream().map(ParcelRecord::getTrackingNumber).toList());

        String csv = Files.readString(path, StandardCharsets.UTF_8);
        assertTrue(csv.startsWith("місто,габарити,статус,номер,вага"), csv);
        assertTrue(csv.contains("\"Київ, Оболонь\",20x15x5,DELIVERED,UA-3002,0.75"), csv);
        assertTrue(csv.contains("\"Харків \"\"Центр\"\"\",,IN_TRANSIT,UA-3004,5.2"), csv);
    }

    @Test
    void roundTripPreservesMultilineField() throws Exception {
        List<ParcelRecord> original = List.of(
                new ParcelRecord("UA-9001", 1.0, "10x10x10", "Київ\nвідділення 5", ParcelStatus.CREATED));
        Path path = tempDir.resolve("multiline.csv");
        ParcelCsvStore.RoundTrip check = ParcelCsvStore.exportAndVerify(path, original);

        // Логічних записів 2 (заголовок + 1), а фізичних рядків 3: перенесення всередині лапок.
        assertEquals(2, check.csvRecords());
        assertEquals(3, check.physicalLines());
        assertTrue(check.equal());
        assertTrue(Files.readString(path, StandardCharsets.UTF_8).contains("\"Київ\nвідділення 5\""));
    }

    @Test
    void bothLineSeparatorsAreRead() throws Exception {
        String lf = "місто,габарити,статус,номер,вага\nЛьвів,30x20x10,IN_TRANSIT,UA-3001,2.5\n";
        String crlf = lf.replace("\n", "\r\n");
        assertEquals(ParcelCsvStore.parse(lf), ParcelCsvStore.parse(crlf));
        assertEquals(1, ParcelCsvStore.parse(crlf).size());
    }

    @Test
    void emptyListAndEmptyFile() throws Exception {
        Path headerOnly = tempDir.resolve("empty.csv");
        ParcelCsvStore.write(headerOnly, List.of());
        assertEquals("місто,габарити,статус,номер,вага" + System.lineSeparator(),
                Files.readString(headerOnly, StandardCharsets.UTF_8));
        assertEquals(List.of(), ParcelCsvStore.read(headerOnly));

        Path zeroBytes = Files.writeString(tempDir.resolve("zero.csv"), "");
        assertEquals(List.of(), ParcelCsvStore.read(zeroBytes));
    }

    @Test
    void badRowReportsRecordNumberAndCause() throws IOException {
        Path path = Files.writeString(tempDir.resolve("bad.csv"),
                "місто,габарити,статус,номер,вага\nЛьвів,,CREATED,UA-1,1\nКиїв,,CREATED,UA-2,abc\n",
                StandardCharsets.UTF_8);
        DataStorageException exception = assertThrows(DataStorageException.class, () -> ParcelCsvStore.read(path));
        assertEquals("CSV-запис 3: вага не є числом: 'abc'", exception.getMessage());
        DataStorageException inner = assertInstanceOf(DataStorageException.class, exception.getCause());
        assertInstanceOf(NumberFormatException.class, inner.getCause());
    }

    @Test
    void wrongHeaderIsRejected() throws IOException {
        Path path = Files.writeString(tempDir.resolve("header.csv"), "a,b,c,d,e\n", StandardCharsets.UTF_8);
        DataStorageException exception = assertThrows(DataStorageException.class, () -> ParcelCsvStore.read(path));
        assertEquals("неочікуваний заголовок CSV: a,b,c,d,e", exception.getMessage());
    }

    @Test
    void missingFileKeepsIoCause() {
        Path path = tempDir.resolve("missing.csv");
        DataStorageException exception = assertThrows(DataStorageException.class, () -> ParcelCsvStore.read(path));
        assertInstanceOf(NoSuchFileException.class, exception.getCause());
    }

    @Test
    void exportDoesNotChangeInputList() throws Exception {
        List<ParcelRecord> original = lab05Records();
        List<ParcelRecord> copy = List.copyOf(original);
        ParcelCsvStore.write(tempDir.resolve("x.csv"), original);
        assertEquals(copy, original);
    }
}
