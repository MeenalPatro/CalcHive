package com.equalora.app;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import static org.junit.Assert.*;

public class AddedToolCalculationsTest {
    @Test public void ageDifferenceUsesCalendarYearsMonthsAndLeapDays() {
        AddedToolCalculations.DateDifference difference = AddedToolCalculations.ageDifference("2000-02-29", "2024-03-01");
        assertEquals(1, difference.olderPerson);
        assertEquals(24, difference.years);
        assertEquals(0, difference.months);
        assertEquals(1, difference.days);
        AddedToolCalculations.DateDifference reverse = AddedToolCalculations.ageDifference("2024-03-01", "2000-02-29");
        assertEquals(2, reverse.olderPerson);
        assertEquals(difference.years, reverse.years);
        assertEquals(difference.months, reverse.months);
        assertEquals(difference.days, reverse.days);
    }

    @Test public void workingDaysAreInclusiveAndDoNotDoubleCountWeekendHoliday() {
        AddedToolCalculations.WorkingDayResult result = AddedToolCalculations.workingDays(
                "2024-03-01", "2024-03-04", true, new HashSet<>(Arrays.asList("2024-03-03")));
        assertEquals(4, result.totalDays);
        assertEquals(2, result.workingDays);
        assertEquals(2, result.nonWorkingDays);
    }

    @Test public void workingDaysCountLeapDayHolidayOnce() {
        AddedToolCalculations.WorkingDayResult result = AddedToolCalculations.workingDays(
                "2024-02-28", "2024-03-01", false, Collections.singleton("2024-02-29"));
        assertEquals(3, result.totalDays);
        assertEquals(2, result.workingDays);
        assertEquals(1, result.nonWorkingDays);
    }

    @Test public void weekendExclusionOptionsCountEachWeekendDayIndependently() {
        String start = "2024-03-04"; // Monday
        String end = "2024-03-10";   // Sunday
        assertEquals(7, AddedToolCalculations.workingDays(start, end,
                AddedToolCalculations.WEEKENDS_NONE, Collections.emptySet()).workingDays);
        assertEquals(6, AddedToolCalculations.workingDays(start, end,
                AddedToolCalculations.WEEKENDS_SATURDAY, Collections.emptySet()).workingDays);
        assertEquals(6, AddedToolCalculations.workingDays(start, end,
                AddedToolCalculations.WEEKENDS_SUNDAY, Collections.emptySet()).workingDays);
        assertEquals(5, AddedToolCalculations.workingDays(start, end,
                AddedToolCalculations.WEEKENDS_BOTH, Collections.emptySet()).workingDays);
    }

    @Test public void weekendHolidayIsOnlyExcludedOnceForSelectedWeekendDay() {
        AddedToolCalculations.WorkingDayResult result = AddedToolCalculations.workingDays(
                "2024-03-04", "2024-03-10", AddedToolCalculations.WEEKENDS_SATURDAY,
                new HashSet<>(Arrays.asList("2024-03-09", "2024-03-10")));
        assertEquals(5, result.workingDays);
        assertEquals(2, result.nonWorkingDays);
    }

    @Test public void weekendOptionsRemainCorrectAcrossLeapDayAndYearBoundary() {
        String leapRangeStart = "2024-02-28";
        String leapRangeEnd = "2024-03-03";
        assertEquals(5, AddedToolCalculations.workingDays(leapRangeStart, leapRangeEnd,
                AddedToolCalculations.WEEKENDS_NONE, Collections.emptySet()).workingDays);
        assertEquals(4, AddedToolCalculations.workingDays(leapRangeStart, leapRangeEnd,
                AddedToolCalculations.WEEKENDS_SATURDAY, Collections.emptySet()).workingDays);
        assertEquals(4, AddedToolCalculations.workingDays(leapRangeStart, leapRangeEnd,
                AddedToolCalculations.WEEKENDS_SUNDAY, Collections.emptySet()).workingDays);
        assertEquals(3, AddedToolCalculations.workingDays(leapRangeStart, leapRangeEnd,
                AddedToolCalculations.WEEKENDS_BOTH, Collections.emptySet()).workingDays);

        assertEquals(5, AddedToolCalculations.workingDays("2024-12-30", "2025-01-05",
                AddedToolCalculations.WEEKENDS_BOTH, Collections.emptySet()).workingDays);
    }

    @Test(expected = IllegalArgumentException.class)
    public void workingDaysRejectReverseRange() {
        AddedToolCalculations.workingDays("2024-03-02", "2024-03-01", true, Collections.emptySet());
    }

    @Test public void gradeWeightsSubjectsByMaximumMarks() {
        AddedToolCalculations.GradeResult result = AddedToolCalculations.grade(Arrays.asList(
                new AddedToolCalculations.GradeEntry("Course A", 80, 100),
                new AddedToolCalculations.GradeEntry("Course B", 45, 50)), 90, 80, 70, 60);
        assertEquals(125, result.obtained, 0.0001);
        assertEquals(150, result.maximum, 0.0001);
        assertEquals(125.0 / 150.0 * 100.0, result.percentage, 0.0001);
        assertEquals("B", result.grade);
    }

    @Test(expected = IllegalArgumentException.class)
    public void gradeRejectsMarksAboveMaximum() {
        AddedToolCalculations.grade(Collections.singletonList(
                new AddedToolCalculations.GradeEntry("Course", 101, 100)), 90, 80, 70, 60);
    }

    @Test public void radixConversionSupportsLargeValuesAndLeadingZeros() {
        assertEquals("11111111", AddedToolCalculations.convertBase("00FF", 16, 2));
        assertEquals("18446744073709551616", AddedToolCalculations.convertBase("10000000000000000", 16, 10));
        assertEquals("0", AddedToolCalculations.convertBase("0000", 2, 16));
    }

    @Test(expected = IllegalArgumentException.class)
    public void radixConversionRejectsDigitsOutsideSourceBase() {
        AddedToolCalculations.convertBase("102", 2, 10);
    }

    @Test public void asciiConversionsPreserveSpaceAndControlCharacters() {
        assertEquals("65 32 122", AddedToolCalculations.textToAscii("A z"));
        assertEquals("A z", AddedToolCalculations.asciiToText("65, 32 122"));
        assertEquals("\\0\\t\\n", AddedToolCalculations.asciiDisplay(AddedToolCalculations.asciiToText("0 9 10")));
    }

    @Test(expected = IllegalArgumentException.class)
    public void asciiRejectsUnicodeOutsideStandardRange() {
        AddedToolCalculations.textToAscii("café");
    }

    @Test(expected = IllegalArgumentException.class)
    public void asciiRejectsOutOfRangeValues() {
        AddedToolCalculations.asciiToText("65, 128");
    }

    @Test public void base64UsesUtf8AndRejectsMalformedInput() {
        String encoded = AddedToolCalculations.base64Encode("Equalora ✓🙂");
        assertEquals("Equalora ✓🙂", AddedToolCalculations.base64Decode(encoded));
        assertEquals("SGVsbG8=", AddedToolCalculations.base64Encode("Hello"));
    }

    @Test(expected = IllegalArgumentException.class)
    public void base64RejectsMalformedEncoding() {
        AddedToolCalculations.base64Decode("!!!!");
    }

    @Test(expected = IllegalArgumentException.class)
    public void base64RejectsInvalidUtf8() {
        AddedToolCalculations.base64Decode("//8=");
    }

    @Test public void bodyFatUsesNavyFormulaAndUnitConversions() {
        AddedToolCalculations.BodyFatResult metric = AddedToolCalculations.bodyFat(
                "Male", 35, 180, false, 80, "kg", 90, 40, 0, false);
        AddedToolCalculations.BodyFatResult imperial = AddedToolCalculations.bodyFat(
                "Male", 35, 180 / 2.54, true, 176.3696, "lb", 90 / 2.54, 40 / 2.54, 0, true);
        assertTrue(metric.percentage > 0 && metric.percentage < 100);
        assertEquals(metric.percentage, imperial.percentage, 0.01);
        assertEquals(metric.fatMass + metric.leanMass, 80, 0.0001);
    }
}
