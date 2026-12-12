package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Перевіряє record {@link WeightDelivery} і його обчислення в {@link ParcelStatistics}. */
class WeightDeliveryTest {

    private static final double DELTA = 0.0001;

    @Test
    void recordUsesValueEquality() {
        WeightDelivery first = new WeightDelivery(5, 4.39, 7, "UA-1004", 2);
        WeightDelivery second = new WeightDelivery(5, 4.39, 7, "UA-1004", 2);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertNotEquals(first, new WeightDelivery(5, 4.39, 7, "UA-1003", 2));
    }

    @Test
    void recordProvidesComponentAccessors() {
        WeightDelivery summary = new WeightDelivery(5, 4.39, 7, "UA-1004", 2);

        assertEquals(5, summary.validCount());
        assertEquals(4.39, summary.averageWeightKg(), DELTA);
        assertEquals(7, summary.maxDeliveryDays());
        assertEquals("UA-1004", summary.maxDeliveryId());
        assertEquals(2, summary.expressCount());
        assertTrue(summary.hasData());
    }

    @Test
    void recordAcceptsEmptySummary() {
        WeightDelivery empty = new WeightDelivery(0, 0.0, 0, "", 0);
        assertFalse(empty.hasData());
    }

    @Test
    void recordRejectsInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> new WeightDelivery(-1, 0.0, 0, "", 0));
        assertThrows(IllegalArgumentException.class, () -> new WeightDelivery(1, Double.NaN, 0, "", 0));
        assertThrows(IllegalArgumentException.class, () -> new WeightDelivery(1, -1.0, 0, "", 0));
        assertThrows(IllegalArgumentException.class, () -> new WeightDelivery(1, 1.0, 0, "", 2));
        assertThrows(NullPointerException.class, () -> new WeightDelivery(1, 1.0, 0, null, 0));
    }

    @Test
    void statisticsProduceSummaryForSampleData() {
        ParcelStatistics stats = ParcelProcessor.process(List.of(
                "UA-1001;2.50;Львів;2;false",
                "UA-1002;0.75;Київ;1;true",
                "UA-1003;12.40;Одеса;5;false",
                "UA-1004;5.20;Тернопіль;7;false",
                "UA-1005;1.10;Івано-Франківськ;1;true"));

        WeightDelivery summary = stats.summary();

        assertEquals(5, summary.validCount());
        assertEquals(21.95 / 5, summary.averageWeightKg(), DELTA);
        assertEquals(7, summary.maxDeliveryDays());
        assertEquals("UA-1004", summary.maxDeliveryId());
        assertEquals(2, summary.expressCount());
    }

    @Test
    void invalidLineDoesNotReachParcelList() {
        ParcelStatistics stats = ParcelProcessor.process(List.of(
                "UA-1;1.00;Київ;1;false",
                "UA-2;-5.00;Львів;30;true"));

        assertEquals(List.of(new Parcel("UA-1", 1.0, "Київ", 1, false)), stats.parcels());
        assertEquals(1, stats.summary().maxDeliveryDays());
    }
}
