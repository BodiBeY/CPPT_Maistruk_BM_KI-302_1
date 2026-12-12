package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Locale;
import org.junit.jupiter.api.Test;

/** Перевіряє інваріанти, фабрику, будівник і текстове подання класу {@link Parcel}. */
class ParcelTest {

    private static final double DELTA = 0.0001;

    // ---------- конструктор: коректні та граничні випадки ----------

    @Test
    void constructorStoresAllFields() {
        // Arrange і Act
        Parcel parcel = new Parcel("UA-1001", 2.5, "Львів", 2, true);

        // Assert
        assertEquals("UA-1001", parcel.getId());
        assertEquals(2.5, parcel.getWeightKg(), DELTA);
        assertEquals("Львів", parcel.getCity());
        assertEquals(2, parcel.getDeliveryDays());
        assertTrue(parcel.isExpress());
    }

    @Test
    void constructorAcceptsBoundaryValues() {
        // Граничні коректні значення: мінімальна додатна вага і термін 0 днів.
        Parcel parcel = new Parcel("UA-1", Double.MIN_VALUE, "Київ", 0, false);
        assertEquals(0, parcel.getDeliveryDays());
        assertFalse(parcel.isExpress());
    }

    // ---------- конструктор: хибні значення ----------

    @Test
    void constructorRejectsNullText() {
        assertThrows(NullPointerException.class, () -> new Parcel(null, 1.0, "Київ", 1, false));
        assertThrows(NullPointerException.class, () -> new Parcel("UA-1", 1.0, null, 1, false));
    }

    @Test
    void constructorRejectsBlankText() {
        IllegalArgumentException blankId = assertThrows(IllegalArgumentException.class,
                () -> new Parcel("  ", 1.0, "Київ", 1, false));
        assertEquals("порожнє поле id", blankId.getMessage());

        IllegalArgumentException blankCity = assertThrows(IllegalArgumentException.class,
                () -> new Parcel("UA-1", 1.0, "", 1, false));
        assertEquals("порожнє поле city", blankCity.getMessage());
    }

    @Test
    void constructorRejectsZeroAndNegativeWeight() {
        IllegalArgumentException zero = assertThrows(IllegalArgumentException.class,
                () -> new Parcel("UA-1", 0.0, "Київ", 1, false));
        assertEquals("weightKg має бути більшим за 0: '0.00'", zero.getMessage());

        assertThrows(IllegalArgumentException.class, () -> new Parcel("UA-1", -3.0, "Київ", 1, false));
    }

    @Test
    void constructorRejectsNonFiniteWeight() {
        assertThrows(IllegalArgumentException.class, () -> new Parcel("UA-1", Double.NaN, "Київ", 1, false));
        assertThrows(IllegalArgumentException.class,
                () -> new Parcel("UA-1", Double.POSITIVE_INFINITY, "Київ", 1, false));
        assertThrows(IllegalArgumentException.class,
                () -> new Parcel("UA-1", Double.NEGATIVE_INFINITY, "Київ", 1, false));
    }

    @Test
    void constructorRejectsNegativeDeliveryDays() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new Parcel("UA-1", 1.0, "Київ", -1, false));
        assertEquals("deliveryDays не може бути від'ємним: '-1'", exception.getMessage());
    }

    // ---------- fromCsv ----------

    @Test
    void fromCsvCreatesValidParcel() {
        Parcel parcel = Parcel.fromCsv("UA-1005;1.10;Івано-Франківськ;1;true");
        assertEquals(new Parcel("UA-1005", 1.10, "Івано-Франківськ", 1, true), parcel);
    }

    @Test
    void fromCsvTrimsSpacesAroundFields() {
        Parcel parcel = Parcel.fromCsv(" UA-1 ; 2.5 ; Київ ; 1 ; false ");
        assertEquals("UA-1", parcel.getId());
        assertEquals("Київ", parcel.getCity());
    }

    @Test
    void fromCsvRejectsNullAndBlankLine() {
        assertThrows(NullPointerException.class, () -> Parcel.fromCsv(null));
        IllegalArgumentException blank = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("   "));
        assertEquals("порожній рядок", blank.getMessage());
    }

    @Test
    void fromCsvRejectsWrongFieldCount() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("UA-1;1.0;Київ;1"));
        assertEquals("очікується 5 полів, отримано 4", exception.getMessage());
    }

    @Test
    void fromCsvRejectsInvalidNumbers() {
        IllegalArgumentException weight = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("UA-1;абв;Київ;1;true"));
        assertEquals("weightKg не є числом: 'абв'", weight.getMessage());
        // Причину перетворення зберігаємо для налагодження.
        assertTrue(weight.getCause() instanceof NumberFormatException);

        IllegalArgumentException days = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("UA-1;1.0;Київ;2.5;true"));
        assertEquals("deliveryDays не є цілим числом: '2.5'", days.getMessage());
    }

    @Test
    void fromCsvRejectsInvalidExpressFlag() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("UA-1;1.0;Київ;1;так"));
        assertEquals("express має бути true або false, отримано 'так'", exception.getMessage());
    }

    @Test
    void fromCsvRejectsInvariantViolation() {
        // Структура й типи правильні, але вага від'ємна — відхиляє конструктор.
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("UA-1006;-3.00;Харків;3;false"));
        assertEquals("weightKg має бути більшим за 0: '-3.00'", exception.getMessage());
    }

    // ---------- будівник ----------

    @Test
    void builderCreatesSameParcelAsConstructor() {
        Parcel built = Parcel.builder()
                .id("UA-1").weightKg(2.0).city("Одеса").deliveryDays(3).express(true)
                .build();
        assertEquals(new Parcel("UA-1", 2.0, "Одеса", 3, true), built);
    }

    @Test
    void builderDoesNotBypassValidation() {
        Parcel.Builder builder = Parcel.builder().id("UA-1").weightKg(-1.0).city("Одеса");
        assertThrows(IllegalArgumentException.class, builder::build);
        // Не задано обов'язкові текстові поля.
        assertThrows(NullPointerException.class, () -> Parcel.builder().weightKg(1.0).build());
    }

    // ---------- equals, hashCode, toString ----------

    @Test
    void equalParcelsHaveEqualHashCodes() {
        Parcel first = new Parcel("UA-1", 1.0, "Київ", 1, false);
        Parcel second = new Parcel("UA-1", 1.0, "Київ", 1, false);
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, new Parcel("UA-2", 1.0, "Київ", 1, false));
    }

    @Test
    void toStringUsesDotRegardlessOfLocale() {
        Locale original = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("uk-UA"));
            Parcel parcel = new Parcel("UA-1001", 2.5, "Львів", 2, false);
            assertEquals("UA-1001: 2.50 кг, Львів, 2 дн., звичайна", parcel.toString());
        } finally {
            Locale.setDefault(original);
        }
    }
}
