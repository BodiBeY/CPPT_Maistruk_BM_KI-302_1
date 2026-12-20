package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Доводить, що потокові реалізації дають ті самі результати, що й циклові версії 2.0.0.
 *
 * <p>Методи {@code legacy*} — дослівні копії циклів лабораторної роботи № 3 (до рефакторингу),
 * збережені тут лише як еталон.
 */
class LoopStreamEquivalenceTest {

    private static final double DELTA = 1e-9;

    private static List<List<Parcel>> datasets() throws IOException {
        return List.of(
                ParcelProcessor.process(FileReport.readLines(Path.of("data", "input.csv"))).parcels(),
                ParcelProcessor.process(FileReport.readLines(Path.of("data", "parcels-lab04.csv"))).parcels(),
                // Нічия за терміном: цикл зі строгим «>» лишав першу посилку; потік має лишити ту саму.
                List.of(Parcel.of("TIE-1", 1.0, "Київ", 3, false),
                        Parcel.of("TIE-2", 2.0, "Львів", 3, true),
                        Parcel.of("TIE-3", 3.0, "Одеса", 1, false)),
                List.of());
    }

    /* Цикл ParcelStatistics.summary() з версії 2.0.0. */
    private static WeightDelivery legacySummary(List<Parcel> parcels) {
        double totalWeightKg = 0.0;
        int maxDays = -1;
        String maxId = "";
        int express = 0;
        for (Parcel parcel : parcels) {
            totalWeightKg += parcel.getWeightKg();
            if (parcel.getDeliveryDays() > maxDays) {
                maxDays = parcel.getDeliveryDays();
                maxId = parcel.getId();
            }
            if (parcel.isExpress()) {
                express++;
            }
        }
        int count = parcels.size();
        double average = count == 0 ? 0.0 : totalWeightKg / count;
        return new WeightDelivery(count, average, Math.max(maxDays, 0), maxId, express);
    }

    /* Цикловий відповідник запиту countByCity — так його написали б без Stream API. */
    private static Map<String, Long> legacyCountByCity(List<Parcel> parcels) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (Parcel parcel : parcels) {
            counts.merge(parcel.getCity(), 1L, Long::sum);
        }
        return counts;
    }

    /* Цикловий відповідник запиту inTransit. */
    private static List<Parcel> legacyInTransit(List<Parcel> parcels) {
        List<Parcel> result = new ArrayList<>();
        for (Parcel parcel : parcels) {
            if (parcel.getStatus() == ParcelStatus.IN_TRANSIT) {
                result.add(parcel);
            }
        }
        return result;
    }

    @Test
    void summaryMatchesLegacyLoop() throws IOException {
        for (List<Parcel> parcels : datasets()) {
            WeightDelivery expected = legacySummary(parcels);
            ParcelStatistics stats = new ParcelStatistics();
            parcels.forEach(stats::addValid);
            WeightDelivery actual = stats.summary();

            assertEquals(expected.validCount(), actual.validCount());
            // DoubleStream додає з компенсацією похибки, тож порівнюємо з допуском.
            assertEquals(expected.averageWeightKg(), actual.averageWeightKg(), DELTA);
            assertEquals(expected.maxDeliveryDays(), actual.maxDeliveryDays());
            assertEquals(expected.maxDeliveryId(), actual.maxDeliveryId());
            assertEquals(expected.expressCount(), actual.expressCount());
        }
    }

    @Test
    void tieOnMaxDaysKeepsFirstParcel() {
        ParcelStatistics stats = new ParcelStatistics();
        stats.addValid(Parcel.of("TIE-1", 1.0, "Київ", 3, false));
        stats.addValid(Parcel.of("TIE-2", 2.0, "Львів", 3, true));
        assertEquals("TIE-1", stats.summary().maxDeliveryId());
    }

    @Test
    void queriesMatchLegacyLoops() throws IOException {
        for (List<Parcel> parcels : datasets()) {
            assertEquals(legacyInTransit(parcels), ParcelQueries.inTransit(parcels));
            assertEquals(legacyCountByCity(parcels), ParcelQueries.countByCity(parcels));
        }
    }

    @Test
    void detailsTotalsMatchLegacyLoop() throws IOException {
        for (List<Parcel> parcels : datasets()) {
            double total = 0.0;
            int maxGuaranteed = 0;
            for (Parcel parcel : parcels) {
                total += parcel.deliveryCost();
                maxGuaranteed = Math.max(maxGuaranteed, parcel.guaranteedDays());
            }
            ParcelStatistics stats = new ParcelStatistics();
            parcels.forEach(stats::addValid);
            String details = ReportFormatter.formatDetails(stats);

            assertTrue(details.contains(String.format(Locale.ROOT, "%11.2f", total)), details);
            assertTrue(details.contains(String.format(Locale.ROOT, "%11d", maxGuaranteed)), details);
        }
    }
}
