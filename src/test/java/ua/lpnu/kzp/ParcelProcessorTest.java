package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Перевіряє обчислення показників варіанта 15 за набором рядків. */
class ParcelProcessorTest {

    private static final double DELTA = 0.0001;

    @Test
    void averageWeightIsComputedForSeveralRecords() {
        ParcelStatistics stats = ParcelProcessor.process(List.of(
                "UA-1;1.00;Київ;1;false",
                "UA-2;2.00;Львів;2;false",
                "UA-3;4.00;Одеса;3;false"));
        // (1 + 2 + 4) / 3 = 2.3333...
        assertEquals(7.0 / 3.0, stats.averageWeightKg(), DELTA);
    }

    @Test
    void allIndicatorsForMixedFile() {
        ParcelStatistics stats = ParcelProcessor.process(List.of(
                "UA-1001;2.50;Львів;2;false",
                "UA-1002;0.75;Київ;1;true",
                "",
                "UA-1003;-1;Одеса;5;false",
                "UA-1004;5.20;Тернопіль;7;false",
                "UA-1005;1.10;Івано-Франківськ;1;true"));

        assertEquals(4, stats.validCount());
        assertEquals((2.50 + 0.75 + 5.20 + 1.10) / 4, stats.averageWeightKg(), DELTA);
        assertEquals(7, stats.maxDeliveryDays());
        assertEquals("UA-1004", stats.maxDeliveryId());
        assertEquals(2, stats.expressCount());
    }

    @Test
    void invalidLinesDoNotChangeIndicatorsAndAreNumbered() {
        ParcelStatistics stats = ParcelProcessor.process(List.of(
                "UA-1;1.00;Київ;1;false",
                "UA-2;абв;Львів;30;true",
                "UA-3;3.00;Одеса"));

        assertEquals(1, stats.validCount());
        assertEquals(1.0, stats.averageWeightKg(), DELTA);
        assertEquals(1, stats.maxDeliveryDays());
        assertEquals(0, stats.expressCount());
        assertEquals(2, stats.errors().size());
        assertEquals("Рядок 2: weightKg не є числом: 'абв'", stats.errors().get(0));
        assertEquals("Рядок 3: очікується 5 полів, отримано 3", stats.errors().get(1));
    }

    @Test
    void fileWithoutValidRecordsGivesZeroIndicators() {
        ParcelStatistics stats = ParcelProcessor.process(List.of("", "x;y;z", "UA-1;-1;Київ;1;true"));

        assertEquals(0, stats.validCount());
        assertEquals(0.0, stats.averageWeightKg(), DELTA);
        assertEquals(-1, stats.maxDeliveryDays());
        assertEquals(0, stats.expressCount());
        assertEquals(3, stats.errors().size());
    }

    @Test
    void emptyFileGivesNoRecordsAndNoErrors() {
        ParcelStatistics stats = ParcelProcessor.process(List.of());
        assertEquals(0, stats.validCount());
        assertEquals(0, stats.errors().size());
    }

    @Test
    void byteOrderMarkOnFirstLineIsIgnored() {
        ParcelStatistics stats = ParcelProcessor.process(List.of("﻿UA-1;1.00;Київ;4;true"));
        assertEquals(1, stats.validCount());
        assertEquals("UA-1", stats.maxDeliveryId());
    }

    @Test
    void firstParcelWinsWhenDeliveryDaysAreEqual() {
        ParcelStatistics stats = ParcelProcessor.process(List.of(
                "ПЕРША;1.00;Київ;5;false",
                "ДРУГА;1.00;Львів;5;false"));
        assertEquals("ПЕРША", stats.maxDeliveryId());
    }
}
