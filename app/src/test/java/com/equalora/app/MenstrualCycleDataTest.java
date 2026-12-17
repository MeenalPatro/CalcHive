package com.equalora.app;

import org.junit.Test;
import static org.junit.Assert.*;

public class MenstrualCycleDataTest {
    @Test public void calculatesNextPeriodOvulationAndFertileWindowFromEnteredLength() {
        MenstrualCycleData.Predictions predictions = MenstrualCycleData.calculate(
                "2024-11-01", "2024-11-05", 28);
        assertEquals("2024-11-29", predictions.nextPeriod);
        assertEquals("2024-11-15", predictions.ovulation);
        assertEquals("2024-11-10", predictions.fertileStart);
        assertEquals("2024-11-16", predictions.fertileEnd);
    }

    @Test public void cycleLengthIsProvidedByTheUserAndPeriodEndDoesNotChangePrediction() {
        MenstrualCycleData.Predictions thirtyDays = MenstrualCycleData.calculate(
                "2024-11-01", "2024-11-02", 30);
        MenstrualCycleData.Predictions sameStartDifferentEnd = MenstrualCycleData.calculate(
                "2024-11-01", "2024-11-06", 30);
        assertEquals("2024-12-01", thirtyDays.nextPeriod);
        assertEquals("2024-11-17", thirtyDays.ovulation);
        assertEquals("2024-11-12", thirtyDays.fertileStart);
        assertEquals("2024-11-18", thirtyDays.fertileEnd);
        assertEquals(thirtyDays.nextPeriod, sameStartDifferentEnd.nextPeriod);
    }

    @Test public void calculationsHandleLeapDaysMonthChangesAndYearChanges() {
        assertEquals("2024-03-01", MenstrualCycleData.addDays("2024-02-29", 1));
        MenstrualCycleData.Predictions leap = MenstrualCycleData.calculate(
                "2024-02-29", "2024-03-03", 30);
        assertEquals("2024-03-30", leap.nextPeriod);
        assertEquals("2024-03-16", leap.ovulation);
        assertEquals("2024-03-11", leap.fertileStart);
        assertEquals("2024-03-17", leap.fertileEnd);
        assertEquals("2025-01-01", MenstrualCycleData.addDays("2024-12-31", 1));
    }

    @Test public void cycleLengthMustBeWithinTheSupportedPositiveRange() {
        assertEquals("2024-11-16", MenstrualCycleData.calculate("2024-11-01", "2024-11-05",
                MenstrualCycleData.MIN_CYCLE_LENGTH).nextPeriod);
        assertEquals("2024-12-31", MenstrualCycleData.calculate("2024-11-01", "2024-11-05",
                MenstrualCycleData.MAX_CYCLE_LENGTH).nextPeriod);
        assertInvalid("2024-11-01", "2024-11-05", 0);
        assertInvalid("2024-11-01", "2024-11-05", 14);
        assertInvalid("2024-11-01", "2024-11-05", 61);
    }

    @Test public void requiredDatesAndDateOrderAreValidated() {
        assertInvalid(null, "2024-11-05", 28);
        assertInvalid("2024-11-01", null, 28);
        assertInvalid("2024-11-01", "2024-10-31", 28);
        assertInvalid("2023-02-29", "2023-03-02", 28);
        assertTrue(MenstrualCycleData.isValid("2024-02-29"));
        assertFalse(MenstrualCycleData.isValid("2023-02-29"));
    }

    private static void assertInvalid(String start, String end, int cycleLength) {
        try {
            MenstrualCycleData.calculate(start, end, cycleLength);
            fail("Invalid cycle data should be rejected.");
        } catch (IllegalArgumentException expected) { }
    }
}
