package ua.lpnu.kzp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Перевіряє розбір і валідацію одного рядка. */
class ParcelFieldsTest {

    /* Повертає причину помилки або завершує тест, якщо рядок раптом коректний. */
    private static String reasonFor(String line) {
        Optional<String> error = ParcelFields.validate(line);
        assertTrue(error.isPresent(), "Очікувалася помилка для рядка: " + line);
        return error.get();
    }

    @Test
    void validLineHasNoErrors() {
        assertTrue(ParcelFields.validate("UA-1001;2.50;Львів;2;false").isEmpty());
    }

    @Test
    void ukrainianTextIsPreservedAfterSplit() {
        String[] fields = ParcelFields.split("ПОС-01;1.00;Івано-Франківськ;3;true");
        assertEquals("ПОС-01", fields[ParcelFields.ID]);
        assertEquals("Івано-Франківськ", fields[ParcelFields.CITY]);
    }

    @Test
    void spacesAroundFieldsAreIgnored() {
        assertTrue(ParcelFields.validate(" UA-1 ; 2.5 ; Київ ; 1 ; true ").isEmpty());
    }

    @Test
    void zeroDeliveryDaysIsAllowed() {
        assertTrue(ParcelFields.validate("UA-1;1.0;Київ;0;false").isEmpty());
    }

    @Test
    void emptyLineIsRejected() {
        assertEquals("порожній рядок", reasonFor(""));
        assertEquals("порожній рядок", reasonFor("   "));
    }

    @Test
    void wrongFieldCountIsRejected() {
        assertEquals("очікується 5 полів, отримано 4", reasonFor("UA-1;1.0;Київ;1"));
        // Лаба № 4: шосте поле (status) стало необов'язковим; лаба № 5: сьоме (dimensions) теж,
        // тож «зайве» поле тепер восьме.
        assertEquals("очікується не більше 7 полів, отримано 8",
                reasonFor("UA-1;1.0;Київ;1;true;IN_TRANSIT;30x20x10;x"));
    }

    @Test
    void trailingEmptyFieldIsKeptBySplit() {
        // split(";", -1) зберігає порожнє останнє поле, тому полів 5, а express порожній.
        assertEquals(5, ParcelFields.split("UA-1;1.0;Київ;1;").length);
        assertTrue(reasonFor("UA-1;1.0;Київ;1;").startsWith("express"));
    }

    @Test
    void emptyRequiredTextFieldsAreRejected() {
        assertEquals("порожнє поле id", reasonFor(" ;1.0;Київ;1;true"));
        assertEquals("порожнє поле city", reasonFor("UA-1;1.0;;1;true"));
    }

    @Test
    void nonNumericWeightIsRejected() {
        assertTrue(reasonFor("UA-1;абв;Київ;1;true").startsWith("weightKg не є числом"));
    }

    @Test
    void commaAsDecimalSeparatorIsRejected() {
        assertTrue(reasonFor("UA-1;2,5;Київ;1;true").startsWith("weightKg не є числом"));
    }

    @Test
    void negativeAndZeroWeightAreRejected() {
        assertTrue(reasonFor("UA-1;-3.0;Київ;1;true").startsWith("weightKg має бути більшим за 0"));
        assertTrue(reasonFor("UA-1;0;Київ;1;true").startsWith("weightKg має бути більшим за 0"));
    }

    @Test
    void nanAndInfinityWeightAreRejected() {
        assertTrue(reasonFor("UA-1;NaN;Київ;1;true").startsWith("weightKg має бути скінченним"));
        assertTrue(reasonFor("UA-1;Infinity;Київ;1;true").startsWith("weightKg має бути скінченним"));
    }

    @Test
    void invalidDeliveryDaysAreRejected() {
        assertTrue(reasonFor("UA-1;1.0;Київ;2.5;true").startsWith("deliveryDays не є цілим"));
        assertTrue(reasonFor("UA-1;1.0;Київ;-1;true").startsWith("deliveryDays не може бути від'ємним"));
    }

    @Test
    void invalidExpressFlagIsRejected() {
        assertTrue(reasonFor("UA-1;1.0;Київ;1;так").startsWith("express має бути true або false"));
        assertTrue(reasonFor("UA-1;1.0;Київ;1;TRUE").startsWith("express має бути true або false"));
    }

    @Test
    void parseExpressReadsBooleanValue() {
        assertTrue(ParcelFields.parseExpress("true"));
        assertFalse(ParcelFields.parseExpress("false"));
    }
}
