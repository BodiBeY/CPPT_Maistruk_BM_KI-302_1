package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Перевіряє enum {@link ParcelStatus} і необов'язкове шосте поле CSV. */
class ParcelStatusTest {

    @Test
    void labelsAndDefault() {
        assertEquals("створено", ParcelStatus.CREATED.label());
        assertEquals("у дорозі", ParcelStatus.IN_TRANSIT.label());
        assertEquals("доставлено", ParcelStatus.DELIVERED.label());
        assertSame(ParcelStatus.CREATED, ParcelStatus.DEFAULT);
    }

    @Test
    void fromCsvAcceptsConstantNames() {
        for (ParcelStatus status : ParcelStatus.values()) {
            assertSame(status, ParcelStatus.fromCsv(status.name()));
        }
    }

    @Test
    void fromCsvRejectsUnknownText() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> ParcelStatus.fromCsv("LOST"));
        assertEquals("status має бути одним із CREATED, IN_TRANSIT, DELIVERED, отримано 'LOST'",
                exception.getMessage());
        assertThrows(IllegalArgumentException.class, () -> ParcelStatus.fromCsv("in_transit"));
        assertThrows(IllegalArgumentException.class, () -> ParcelStatus.fromCsv(""));
    }

    @Test
    void fiveFieldLineGetsDefaultStatus() {
        assertSame(ParcelStatus.DEFAULT, Parcel.fromCsv("UA-1;1.0;Київ;1;false").getStatus());
    }

    @Test
    void sixFieldLineParsesStatus() {
        Parcel parcel = Parcel.fromCsv("UA-1;1.0;Київ;1;true;IN_TRANSIT");
        assertSame(ParcelStatus.IN_TRANSIT, parcel.getStatus());
        assertSame(DeliveryKind.EXPRESS, parcel.getKind());
    }

    @Test
    void emptySixthFieldIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Parcel.fromCsv("UA-1;1.0;Київ;1;true;"));
    }

    @Test
    void statusTakesPartInEquality() {
        Parcel created = Parcel.of("UA-1", 1.0, "Київ", 1, false, ParcelStatus.CREATED);
        Parcel delivered = Parcel.of("UA-1", 1.0, "Київ", 1, false, ParcelStatus.DELIVERED);
        assertNotEquals(created, delivered);
        assertEquals(created, Parcel.fromCsv("UA-1;1.0;Київ;1;false"));
    }

    @Test
    void builderAndConstructorsAcceptStatus() {
        assertSame(ParcelStatus.DELIVERED, Parcel.builder().id("UA-1").weightKg(1.0).city("Київ")
                .status(ParcelStatus.DELIVERED).build().getStatus());
        assertSame(ParcelStatus.IN_TRANSIT,
                new ExpressParcel("UA-1", 1.0, "Київ", 1, ParcelStatus.IN_TRANSIT).getStatus());
        assertThrows(NullPointerException.class, () -> new RegularParcel("UA-1", 1.0, "Київ", 1, null));
    }
}
