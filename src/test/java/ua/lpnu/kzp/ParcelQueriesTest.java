package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Перевіряє п'ять запитів Stream API і пошук через Optional на наборі лаби № 4. */
class ParcelQueriesTest {

    private static final double DELTA = 0.0001;

    /* Набір data/parcels-lab04.csv: 8 коректних посилок, дубль UA-2003, рівна вага UA-2004/UA-2005. */
    private static List<Parcel> lab04Parcels() throws IOException {
        return ParcelProcessor.process(FileReport.readLines(Path.of("data", "parcels-lab04.csv"))).parcels();
    }

    private static List<String> ids(List<Parcel> parcels) {
        return parcels.stream().map(Parcel::getId).toList();
    }

    // ---------- 1. filter ----------

    @Test
    void inTransitKeepsOnlyInTransitStatusInInputOrder() throws IOException {
        assertEquals(List.of("UA-2001", "UA-2003", "UA-2005", "UA-2006"),
                ids(ParcelQueries.inTransit(lab04Parcels())));
    }

    @Test
    void inTransitBoundaryExcludesDefaultAndDelivered() {
        // Межа фільтра: рядок без статусу (CREATED) і DELIVERED не проходять.
        List<Parcel> parcels = List.of(
                Parcel.fromCsv("UA-1;1.0;Київ;1;false"),
                Parcel.fromCsv("UA-2;1.0;Київ;1;false;DELIVERED"),
                Parcel.fromCsv("UA-3;1.0;Київ;1;false;IN_TRANSIT"));
        assertEquals(List.of("UA-3"), ids(ParcelQueries.inTransit(parcels)));
    }

    // ---------- 2. map ----------

    @Test
    void citiesAreDistinctInOrderOfFirstAppearance() throws IOException {
        assertEquals(List.of("Львів", "Київ", "Одеса", "Харків", "Дніпро"),
                ParcelQueries.cities(lab04Parcels()));
    }

    // ---------- 3. groupingBy ----------

    @Test
    void countByCityGroupsWithStableOrder() throws IOException {
        Map<String, Long> counts = ParcelQueries.countByCity(lab04Parcels());

        assertEquals(List.of("Львів", "Київ", "Одеса", "Харків", "Дніпро"), List.copyOf(counts.keySet()));
        assertEquals(Long.valueOf(2), counts.get("Львів"));
        assertEquals(Long.valueOf(2), counts.get("Одеса"));
        assertEquals(Long.valueOf(1), counts.get("Дніпро"));
        // Сума груп дорівнює кількості посилок: жодна не загубилась і не врахована двічі.
        assertEquals(8L, counts.values().stream().mapToLong(Long::longValue).sum());
    }

    // ---------- 4. summarizingDouble ----------

    @Test
    void weightStatisticsForControlSet() throws IOException {
        DoubleSummaryStatistics stats = ParcelQueries.weightStatistics(lab04Parcels());

        assertEquals(8, stats.getCount());
        assertEquals(35.65, stats.getSum(), DELTA);
        assertEquals(0.50, stats.getMin(), DELTA);
        assertEquals(12.40, stats.getMax(), DELTA);
        assertEquals(35.65 / 8, stats.getAverage(), DELTA);
    }

    // ---------- 5. sorted + limit ----------

    @Test
    void topFiveUsesWeightDescendingThenIdAndTruncates() throws IOException {
        // UA-2004 і UA-2005 мають однакову вагу 5.20 — порядок визначає другий критерій (номер).
        // Шостий за вагою UA-2006 (1.10) відсікається limit(5).
        assertEquals(List.of("UA-2003", "UA-2007", "UA-2004", "UA-2005", "UA-2001"),
                ids(ParcelQueries.topByWeight(lab04Parcels(), ParcelQueries.TOP_N)));
    }

    @Test
    void topByWeightHandlesZeroLargeAndNegativeLimit() throws IOException {
        List<Parcel> parcels = lab04Parcels();
        assertEquals(List.of(), ParcelQueries.topByWeight(parcels, 0));
        assertEquals(8, ParcelQueries.topByWeight(parcels, 100).size());
        assertThrows(IllegalArgumentException.class, () -> ParcelQueries.topByWeight(parcels, -1));
    }

    @Test
    void secondCriterionIsAscendingNotReversed() {
        // Якби reversed() стояв після thenComparing, номери за однакової ваги йшли б за спаданням.
        List<Parcel> parcels = List.of(
                Parcel.of("B", 2.0, "Київ", 1, false),
                Parcel.of("A", 2.0, "Київ", 1, false),
                Parcel.of("C", 3.0, "Київ", 1, false));
        assertEquals(List.of("C", "A", "B"), ids(ParcelQueries.topByWeight(parcels, 3)));
    }

    // ---------- Optional ----------

    @Test
    void findByIdReturnsFirstOfDuplicates() throws IOException {
        Optional<Parcel> found = ParcelQueries.findById(lab04Parcels(), "UA-2003");
        assertTrue(found.isPresent());
        // Дубль UA-2003 (Дніпро, 0.50) стоїть пізніше — findFirst повертає перший запис.
        assertEquals("Одеса", found.get().getCity());
    }

    @Test
    void findByIdReturnsEmptyForMissingId() throws IOException {
        assertTrue(ParcelQueries.findById(lab04Parcels(), "UA-9999").isEmpty());
        assertThrows(NullPointerException.class, () -> ParcelQueries.findById(List.of(), null));
    }

    // ---------- порожній вхід і контракт ----------

    @Test
    void allQueriesHandleEmptyInput() {
        List<Parcel> empty = List.of();
        assertEquals(List.of(), ParcelQueries.inTransit(empty));
        assertEquals(List.of(), ParcelQueries.cities(empty));
        assertTrue(ParcelQueries.countByCity(empty).isEmpty());
        DoubleSummaryStatistics stats = ParcelQueries.weightStatistics(empty);
        assertEquals(0, stats.getCount());
        assertEquals(0.0, stats.getSum(), DELTA);
        assertEquals(Double.POSITIVE_INFINITY, stats.getMin());
        assertEquals(Double.NEGATIVE_INFINITY, stats.getMax());
        assertEquals(List.of(), ParcelQueries.topByWeight(empty, ParcelQueries.TOP_N));
        assertTrue(ParcelQueries.findById(empty, "UA-1").isEmpty());
    }

    @Test
    void queriesDoNotMutateInput() throws IOException {
        List<Parcel> input = new ArrayList<>(lab04Parcels());
        List<Parcel> before = List.copyOf(input);

        ParcelQueries.inTransit(input);
        ParcelQueries.cities(input);
        ParcelQueries.countByCity(input);
        ParcelQueries.weightStatistics(input);
        ParcelQueries.topByWeight(input, ParcelQueries.TOP_N);
        ParcelQueries.findById(input, "UA-2003");

        // Той самий склад і той самий порядок: sorted працює з копією в потоці, а не зі списком.
        assertEquals(before, input);
    }

    @Test
    void queriesRejectNullList() {
        assertThrows(NullPointerException.class, () -> ParcelQueries.inTransit(null));
    }

    @Test
    void resultListsAreUnmodifiable() throws IOException {
        List<Parcel> result = ParcelQueries.inTransit(lab04Parcels());
        assertThrows(UnsupportedOperationException.class, () -> result.add(result.get(0)));
    }
}
