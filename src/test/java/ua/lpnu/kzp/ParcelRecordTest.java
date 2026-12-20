package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Перевіряє запис варіанта {@link ParcelRecord} і габарити посилки. */
class ParcelRecordTest {

    private static final ParcelRecord SAMPLE =
            new ParcelRecord("UA-3001", 2.5, "30x20x10", "Львів", ParcelStatus.IN_TRANSIT);

    @Test
    void headerMatchesExporterOrder() throws DataStorageException {
        assertEquals(String.join(",", ParcelRecord.header()), CsvExporter.header(ParcelRecord.class));
        assertEquals("місто,габарити,статус,номер,вага", CsvExporter.header(ParcelRecord.class));
    }

    @Test
    void fromParcelCopiesVariantFields() {
        Parcel parcel = Parcel.fromCsv("UA-3001;2.50;Львів;2;false;IN_TRANSIT;30x20x10");
        assertEquals(SAMPLE, ParcelRecord.from(parcel));
    }

    @Test
    void fromCsvRestoresRecord() throws DataStorageException {
        assertEquals(SAMPLE, ParcelRecord.fromCsv("Львів,30x20x10,IN_TRANSIT,UA-3001,2.5"));
        assertEquals(new ParcelRecord("UA-3004", 5.2, "", "Харків \"Центр\"", ParcelStatus.IN_TRANSIT),
                ParcelRecord.fromCsv("\"Харків \"\"Центр\"\"\",,IN_TRANSIT,UA-3004,5.2"));
    }

    @Test
    void wrongFieldCount() {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> ParcelRecord.fromCsv("Львів,30x20x10,IN_TRANSIT,UA-3001"));
        assertEquals("очікується 5 полів CSV, отримано 4", exception.getMessage());
    }

    @Test
    void badNumberKeepsCause() {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> ParcelRecord.fromFields(List.of("Львів", "", "CREATED", "UA-1", "2,5")));
        assertEquals("вага не є числом: '2,5'", exception.getMessage());
        assertInstanceOf(NumberFormatException.class, exception.getCause());
    }

    @Test
    void badEnumKeepsCause() {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> ParcelRecord.fromFields(List.of("Львів", "", "LOST", "UA-1", "2.5")));
        assertEquals("невідомий статус: 'LOST'", exception.getMessage());
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
    }

    @Test
    void invariantViolationKeepsCause() {
        DataStorageException exception = assertThrows(DataStorageException.class,
                () -> ParcelRecord.fromFields(List.of("Львів", "30x20", "CREATED", "UA-1", "2.5")));
        assertEquals("некоректний запис посилки: dimensions має бути у форматі ДxШxВ (см), отримано '30x20'",
                exception.getMessage());
        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
        assertThrows(DataStorageException.class,
                () -> ParcelRecord.fromFields(List.of("Львів", "", "CREATED", "UA-1", "-1")));
        assertThrows(DataStorageException.class,
                () -> ParcelRecord.fromFields(List.of(" ", "", "CREATED", "UA-1", "1")));
    }

    @Test
    void equalityUsesAllFields() {
        assertEquals(SAMPLE, new ParcelRecord("UA-3001", 2.5, "30x20x10", "Львів", ParcelStatus.IN_TRANSIT));
        assertEquals(SAMPLE.hashCode(),
                new ParcelRecord("UA-3001", 2.5, "30x20x10", "Львів", ParcelStatus.IN_TRANSIT).hashCode());
        assertNotEquals(SAMPLE, new ParcelRecord("UA-3001", 2.5, "30x20x10", "Львів", ParcelStatus.DELIVERED));
        assertNotEquals(SAMPLE, new ParcelRecord("UA-3001", 2.5, "", "Львів", ParcelStatus.IN_TRANSIT));
    }

    @Test
    void parcelDimensionsAreOptionalSeventhField() {
        assertEquals("", Parcel.fromCsv("UA-1;1.0;Київ;1;false").getDimensions());
        assertEquals("", Parcel.fromCsv("UA-1;1.0;Київ;1;false;CREATED").getDimensions());
        assertEquals("", Parcel.fromCsv("UA-1;1.0;Київ;1;false;CREATED;").getDimensions());
        assertEquals("120x60x9999", Parcel.fromCsv("UA-1;1.0;Київ;1;true;CREATED;120x60x9999").getDimensions());
        assertNotEquals(Parcel.fromCsv("UA-1;1.0;Київ;1;false;CREATED;10x10x10"),
                Parcel.fromCsv("UA-1;1.0;Київ;1;false;CREATED;10x10x11"));
    }

    @Test
    void parcelRejectsBadDimensions() {
        for (String bad : List.of("30x20", "0x10x10", "10x10x10000", "30X20X10", "30x20x", "a")) {
            assertThrows(IllegalArgumentException.class,
                    () -> Parcel.fromCsv("UA-1;1.0;Київ;1;false;CREATED;" + bad), bad);
        }
    }
}
