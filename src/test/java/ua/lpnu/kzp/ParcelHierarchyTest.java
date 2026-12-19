package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Перевіряє ієрархію Parcel: базовий тип, підтипи, поліморфізм і рівність. */
class ParcelHierarchyTest {

    private static final double DELTA = 0.0001;

    // ---------- базовий тип ----------

    @Test
    void baseTypeRejectsInvalidCommonStateForEverySubtype() {
        // Спільні інваріанти перевіряє Parcel, тому обидва підтипи відхиляють однаково.
        assertEquals("порожнє поле id", assertThrows(IllegalArgumentException.class,
                () -> new RegularParcel(" ", 1.0, "Київ", 1)).getMessage());
        assertEquals("порожнє поле id", assertThrows(IllegalArgumentException.class,
                () -> new ExpressParcel(" ", 1.0, "Київ", 1)).getMessage());
        assertThrows(NullPointerException.class, () -> new ExpressParcel("UA-1", 1.0, null, 1));
        assertThrows(IllegalArgumentException.class, () -> new RegularParcel("UA-1", 0.0, "Київ", 1));
        assertThrows(IllegalArgumentException.class, () -> new ExpressParcel("UA-1", Double.NaN, "Київ", 1));
        assertThrows(IllegalArgumentException.class, () -> new ExpressParcel("UA-1", 1.0, "Київ", -1));
    }

    @Test
    void factoryCreatesSubtypeByKind() {
        assertInstanceOf(RegularParcel.class, Parcel.of("UA-1", 1.0, "Київ", 1, false));
        assertInstanceOf(ExpressParcel.class, Parcel.of("UA-1", 1.0, "Київ", 1, true));
        assertInstanceOf(ExpressParcel.class, Parcel.fromCsv("UA-1;1.0;Київ;1;true"));
        assertInstanceOf(RegularParcel.class, Parcel.create(DeliveryKind.REGULAR, "UA-1", 1.0, "Київ", 1));
    }

    // ---------- підтипи: коректні, граничні й хибні власні поля ----------

    @Test
    void regularParcelAcceptsValidAndBoundaryWeight() {
        RegularParcel parcel = new RegularParcel("UA-1", RegularParcel.MAX_WEIGHT_KG, "Київ", 0);
        assertEquals(DeliveryKind.REGULAR, parcel.getKind());
        assertFalse(parcel.isExpress());
    }

    @Test
    void regularParcelRejectsTooHeavyWeight() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> new RegularParcel("UA-1", 100.5, "Київ", 1));
        assertEquals("weightKg для звичайного доставлення не може перевищувати 100 кг: '100.50'",
                exception.getMessage());
    }

    @Test
    void expressParcelAcceptsValidAndBoundaryWeight() {
        ExpressParcel parcel = new ExpressParcel("UA-2", ExpressParcel.MAX_WEIGHT_KG, "Львів", 1);
        assertEquals(DeliveryKind.EXPRESS, parcel.getKind());
        assertTrue(parcel.isExpress());
    }

    @Test
    void expressParcelRejectsTooHeavyWeight() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> Parcel.fromCsv("UA-2;31.00;Львів;1;true"));
        assertEquals("weightKg для експрес-доставлення не може перевищувати 30 кг: '31.00'",
                exception.getMessage());
        // Та сама вага допустима для звичайного доставлення.
        assertInstanceOf(RegularParcel.class, Parcel.fromCsv("UA-2;31.00;Львів;1;false"));
    }

    // ---------- поліморфізм ----------

    @Test
    void subtypesCalculateCostDifferently() {
        Parcel regular = Parcel.of("UA-1", 2.0, "Київ", 3, false);
        Parcel express = Parcel.of("UA-1", 2.0, "Київ", 3, true);

        assertEquals(40.0 + 8.0 * 2.0, regular.deliveryCost(), DELTA);
        assertEquals(90.0 + 15.0 * 2.0, express.deliveryCost(), DELTA);
        assertNotEquals(regular.deliveryCost(), express.deliveryCost());
    }

    @Test
    void subtypesCalculateGuaranteedDaysDifferently() {
        assertEquals(5, Parcel.of("UA-1", 2.0, "Київ", 3, false).guaranteedDays());
        assertEquals(3, Parcel.of("UA-1", 2.0, "Київ", 3, true).guaranteedDays());
    }

    @Test
    void polymorphicCollectionIsProcessedThroughBaseType() {
        // Arrange: колекція базового типу з об'єктами різних підтипів.
        List<Parcel> parcels = List.of(
                new RegularParcel("UA-1001", 2.50, "Львів", 2),
                new ExpressParcel("UA-1002", 0.75, "Київ", 1));

        // Act: однаковий виклик для кожного елемента без перевірок типу.
        double total = 0.0;
        for (Parcel parcel : parcels) {
            total += parcel.deliveryCost();
        }

        // Assert: 40 + 8·2.5 = 60; 90 + 15·0.75 = 101.25.
        assertEquals(161.25, total, DELTA);
    }

    // ---------- equals і hashCode ----------

    @Test
    void equalParcelsHaveEqualHashCodes() {
        Parcel first = new ExpressParcel("UA-1", 1.0, "Київ", 1);
        Parcel second = Parcel.fromCsv("UA-1;1.00;Київ;1;true");
        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
    }

    @Test
    void hashSetDoesNotDuplicateEqualParcels() {
        Set<Parcel> unique = new HashSet<>();
        unique.add(new RegularParcel("UA-1", 1.0, "Київ", 1));
        unique.add(new RegularParcel("UA-1", 1.0, "Київ", 1));
        unique.add(new RegularParcel("UA-2", 1.0, "Київ", 1));
        assertEquals(2, unique.size());
    }

    @Test
    void hashMapFindsValueByEqualKey() {
        Map<Parcel, String> statuses = new HashMap<>();
        statuses.put(new ExpressParcel("UA-1", 1.0, "Київ", 1), "у дорозі");
        assertEquals("у дорозі", statuses.get(new ExpressParcel("UA-1", 1.0, "Київ", 1)));
    }

    @Test
    void differentSubtypesWithSameFieldsAreNotEqual() {
        Parcel regular = new RegularParcel("UA-1", 1.0, "Київ", 1);
        Parcel express = new ExpressParcel("UA-1", 1.0, "Київ", 1);

        assertNotEquals(regular, express);
        Set<Parcel> set = new HashSet<>(List.of(regular, express));
        assertEquals(2, set.size());
    }

    @Test
    void parcelIsNotEqualToNullOrOtherType() {
        Parcel parcel = new RegularParcel("UA-1", 1.0, "Київ", 1);
        assertNotEquals(null, parcel);
        assertNotEquals("UA-1", parcel);
    }

    // ---------- звіт ----------

    @Test
    void detailsSectionUsesPolymorphicCostAndTariffNote() {
        ParcelStatistics stats = ParcelProcessor.process(List.of(
                "UA-1001;2.50;Львів;2;false",
                "UA-1002;0.75;Київ;1;true"));

        String details = ReportFormatter.formatDetails(stats);

        assertTrue(details.contains("UA-1001"), details);
        assertTrue(details.contains("60.00"), details);
        assertTrue(details.contains("101.25"), details);
        assertTrue(details.contains("тариф звичайний, +2 дн. запасу"), details);
        assertTrue(details.contains("тариф експрес, 1 дн. гарантовано"), details);
        assertTrue(details.contains("161.25"), details);
    }
}
