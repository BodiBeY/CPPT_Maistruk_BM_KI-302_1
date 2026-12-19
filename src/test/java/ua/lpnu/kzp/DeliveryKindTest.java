package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Перевіряє enum {@link DeliveryKind}. */
class DeliveryKindTest {

    @Test
    void enumHasExactlyTwoKinds() {
        assertEquals(2, DeliveryKind.values().length);
    }

    @Test
    void labelsMatchReportWording() {
        assertEquals("звичайна", DeliveryKind.REGULAR.label());
        assertEquals("експрес", DeliveryKind.EXPRESS.label());
    }

    @Test
    void csvFlagsRoundTrip() {
        for (DeliveryKind kind : DeliveryKind.values()) {
            // Значення enum — одиничні екземпляри, тому assertSame (==) коректний.
            assertSame(kind, DeliveryKind.fromCsvFlag(kind.csvFlag()));
        }
    }

    @Test
    void fromCsvFlagRejectsAnyOtherText() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> DeliveryKind.fromCsvFlag("так"));
        assertEquals("express має бути true або false, отримано 'так'", exception.getMessage());
        assertThrows(IllegalArgumentException.class, () -> DeliveryKind.fromCsvFlag("TRUE"));
        assertThrows(IllegalArgumentException.class, () -> DeliveryKind.fromCsvFlag(""));
    }

    @Test
    void ofBooleanSelectsKind() {
        assertSame(DeliveryKind.EXPRESS, DeliveryKind.of(true));
        assertSame(DeliveryKind.REGULAR, DeliveryKind.of(false));
    }

    @Test
    void parcelExposesItsKind() {
        assertSame(DeliveryKind.EXPRESS, Parcel.of("UA-1", 1.0, "Київ", 1, true).getKind());
        assertTrue(Parcel.of("UA-1", 1.0, "Київ", 1, true).isExpress());
    }
}
