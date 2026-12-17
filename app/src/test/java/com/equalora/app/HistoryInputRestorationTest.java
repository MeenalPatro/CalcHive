package com.equalora.app;

import org.junit.Test;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.TimeZone;

import static org.junit.Assert.*;

public class HistoryInputRestorationTest {

    @Test
    public void testMenstrualCycleLegacyParsingAndCalculation() throws Exception {
        String inputSummary = "Period start: 1 Mar 2024 · Period end: 5 Mar 2024 · Cycle length: 28 days";
        String[] parts = inputSummary.split(" · ");
        SimpleDateFormat displayFormat = new SimpleDateFormat("d MMM yyyy", Locale.US);
        displayFormat.setTimeZone(TimeZone.getTimeZone("UTC"));

        String startIso = null, endIso = null;
        int days = 0;
        for (String part : parts) {
            part = part.trim();
            if (part.startsWith("Period start: ")) {
                Date d = displayFormat.parse(part.substring("Period start: ".length()).trim());
                Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US);
                c.setTime(d);
                startIso = MenstrualCycleData.formatDate(c);
            } else if (part.startsWith("Period end: ")) {
                Date d = displayFormat.parse(part.substring("Period end: ".length()).trim());
                Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.US);
                c.setTime(d);
                endIso = MenstrualCycleData.formatDate(c);
            } else if (part.startsWith("Cycle length: ")) {
                days = Integer.parseInt(part.substring("Cycle length: ".length()).replace(" days", "").trim());
            }
        }
        assertEquals("2024-03-01", startIso);
        assertEquals("2024-03-05", endIso);
        assertEquals(28, days);

        MenstrualCycleData.Predictions p = MenstrualCycleData.calculate(startIso, endIso, days);
        assertEquals("2024-03-29", p.nextPeriod);
        assertEquals("2024-03-15", p.ovulation);
        assertEquals("2024-03-10", p.fertileStart);
        assertEquals("2024-03-16", p.fertileEnd);
    }

    @Test
    public void testAgeDifferenceRestoredInputsCalculation() {
        String input = "1995-05-10 · 2000-11-20";
        String[] parts = input.split(" · ");
        assertEquals(2, parts.length);
        String date1 = parts[0].trim();
        String date2 = parts[1].trim();

        AddedToolCalculations.DateDifference diff = AddedToolCalculations.ageDifference(date1, date2);
        assertEquals(1, diff.olderPerson);
        assertEquals(5, diff.years);
        assertEquals(6, diff.months);
    }

    @Test
    public void testWorkingDaysRestoredInputsCalculation() {
        String input = "2024-03-01 through 2024-03-15";
        String[] parts = input.split(" through ");
        assertEquals(2, parts.length);
        String start = parts[0].trim();
        String end = parts[1].trim();

        AddedToolCalculations.WorkingDayResult result = AddedToolCalculations.workingDays(
                start, end, AddedToolCalculations.WEEKENDS_BOTH, Collections.emptySet());
        assertEquals(15, result.totalDays);
        assertEquals(11, result.workingDays);
        assertEquals(4, result.nonWorkingDays);
    }

    @Test
    public void testGradeRestoredCalculation() {
        AddedToolCalculations.GradeEntry entry1 = new AddedToolCalculations.GradeEntry("Math", 95, 100);
        AddedToolCalculations.GradeEntry entry2 = new AddedToolCalculations.GradeEntry("Physics", 85, 100);

        AddedToolCalculations.GradeResult grade = AddedToolCalculations.grade(
                java.util.Arrays.asList(entry1, entry2), 90, 80, 70, 60);
        assertEquals("A", grade.grade);
        assertEquals(90.0, grade.percentage, 0.001);
        assertEquals(180.0, grade.obtained, 0.001);
        assertEquals(200.0, grade.maximum, 0.001);
    }

    @Test
    public void testRadixConverterRestoredInputsCalculation() {
        String input = "255 · Decimal · base 10";
        int dot = input.indexOf(" · ");
        String val = input.substring(0, dot).trim();
        String src = input.substring(dot + 3).trim();
        assertEquals("255", val);
        assertTrue(src.startsWith("Decimal"));

        String converted = AddedToolCalculations.convertBase(val, 10, 16);
        assertEquals("FF", converted);
    }

    @Test
    public void testAsciiAndBase64Calculations() {
        String text = "Equalora";
        String encodedAscii = AddedToolCalculations.textToAscii(text);
        assertEquals("69 113 117 97 108 111 114 97", encodedAscii);

        String decodedAscii = AddedToolCalculations.asciiToText(encodedAscii);
        assertEquals("Equalora", decodedAscii);

        String encodedB64 = AddedToolCalculations.base64Encode(text);
        assertEquals("RXF1YWxvcmE=", encodedB64);

        String decodedB64 = AddedToolCalculations.base64Decode(encodedB64);
        assertEquals("Equalora", decodedB64);
    }

    @Test
    public void testBodyFatRestoredInputsCalculation() {
        String input = "Male · age 28";
        String[] parts = input.split(" · ");
        String sex = parts[0].trim();
        double age = Double.parseDouble(parts[1].substring(4).trim());
        assertEquals("Male", sex);
        assertEquals(28.0, age, 0.001);

        AddedToolCalculations.BodyFatResult res = AddedToolCalculations.bodyFat(
                sex, age, 175, false, 70, "kg", 80, 38, 0, false);
        assertTrue(res.percentage > 0);
        assertTrue(res.fatMass > 0);
        assertTrue(res.leanMass > 0);
    }

    @Test
    public void testSharedExpensesRestoredParsing() {
        String input = "3 expenses · Weekend Trip";
        String[] parts = input.split(" · ");
        assertEquals("3 expenses", parts[0].trim());
        assertEquals("Weekend Trip", parts[1].trim());

        String summary = ExpenseSettlement.summarizeCents(
                java.util.Arrays.asList("Alice", "Bob"),
                new long[]{10000, 0});
        assertTrue(summary.contains("Bob pays Alice"));
        assertTrue(summary.contains("Fair share"));
    }

    @Test
    public void testFormToolsCalculationsWithRestoredInputs() {
        // EMI calculation with restored inputs
        CalculatorEngine.Result emiResult = CalculatorEngine.calculate(
                "emi", new String[]{"500000", "8.5", "5", "years"}, 10, 10, 0, 0, false);
        assertNotNull(emiResult);
        assertTrue(emiResult.value.contains("10,258") || emiResult.value.contains("10258"));

        // Currency conversion with restored inputs
        CalculatorEngine.Result currResult = CalculatorEngine.calculate(
                "currency", new String[]{"100", "83.5"}, 10, 10, 0, 1, false);
        assertNotNull(currResult);
        assertTrue(currResult.value.contains("8,350") || currResult.value.contains("8350"));

        // Days calculation with restored inputs (exclusive and inclusive)
        CalculatorEngine.Result daysEx = CalculatorEngine.calculate(
                "days", new String[]{"2024-03-01", "2024-03-10", "exclusive"}, 10, 10, 0, 0, false);
        assertTrue(daysEx.value.contains("9 days"));

        CalculatorEngine.Result daysInc = CalculatorEngine.calculate(
                "days", new String[]{"2024-03-01", "2024-03-10", "inclusive"}, 10, 10, 0, 0, false);
        assertTrue(daysInc.value.contains("10 days"));

        // Percentage calculation with restored mode
        CalculatorEngine.Result pctOf = CalculatorEngine.calculate(
                "percentage", new String[]{"20", "500", "of"}, 10, 10, 0, 0, false);
        assertTrue(pctOf.value.contains("100"));

        CalculatorEngine.Result pctAs = CalculatorEngine.calculate(
                "percentage", new String[]{"100", "500", "as"}, 10, 10, 0, 0, false);
        assertTrue(pctAs.value.contains("20%"));
    }
}
