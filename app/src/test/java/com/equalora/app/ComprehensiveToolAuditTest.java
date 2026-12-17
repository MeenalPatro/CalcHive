package com.equalora.app;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;

import static org.junit.Assert.*;

/**
 * Exhaustive calculation audit covering every tool in {@link ToolCatalog}
 * across normal, decimal, zero, negative, boundary, empty, and invalid inputs.
 */
public class ComprehensiveToolAuditTest {

    @Before
    public void resetDefaults() {
        CalculatorEngine.setDecimalPlaces(2);
    }

    @After
    public void restoreDefaults() {
        CalculatorEngine.setDecimalPlaces(2);
    }

    private CalculatorEngine.Result calc(String id, String... values) {
        return CalculatorEngine.calculate(id, values, 10, 10, 0, 1, "DEG");
    }

    private CalculatorEngine.Result conv(String id, int from, int to, String... values) {
        return CalculatorEngine.calculate(id, values, 10, 10, from, to, "DEG");
    }

    private void expectError(Runnable action, String messageFragment) {
        try {
            action.run();
            fail("Expected IllegalArgumentException containing: " + messageFragment);
        } catch (IllegalArgumentException ex) {
            if (messageFragment != null) {
                assertTrue("Unexpected message: " + ex.getMessage(),
                        ex.getMessage().toLowerCase(Locale.ROOT)
                                .contains(messageFragment.toLowerCase(Locale.ROOT)));
            }
        }
    }

    // --- A. Basic & Scientific Calculators ---

    @Test
    public void simpleAndScientificCalculatorsCoverPrecedenceTrigModesAndRegressions() {
        assertEquals("0", calc("simple", "0 * -5").value);
        assertEquals("0", calc("simple", "-0").value);
        assertEquals("11.25", calc("simple", "1.5 * (2.5 + 5)").value);
        assertEquals("512", calc("scientific", "2^3^2").value);
        assertEquals("8", calc("scientific", "2^3! / 8").value);
        assertEquals("1", calc("scientific", "0!").value);
        assertEquals("0", CalculatorEngine.expression("cos(90)", true, "DEG").value);
        assertEquals("0", CalculatorEngine.expression("cos(270)", true, "DEG").value);
        assertEquals("0", CalculatorEngine.expression("sin(180)", true, "DEG").value);
        assertEquals("0", CalculatorEngine.expression("tan(180)", true, "DEG").value);
        assertEquals("0", CalculatorEngine.expression("cos(100)", true, "GRAD").value);
        assertEquals("0", CalculatorEngine.expression("sin(200)", true, "GRAD").value);
        assertEquals(0.5, CalculatorEngine.evaluateExpression("sin(30)", true, "DEG"), 0.0);
        assertEquals(0.5, CalculatorEngine.evaluateExpression("cos(60)", true, "DEG"), 0.0);
        assertEquals(1.0, CalculatorEngine.evaluateExpression("tan(45)", true, "DEG"), 0.0);
        assertEquals(30.0, CalculatorEngine.evaluateExpression("asin(0.5)", true, "DEG"), 0.0);
        assertEquals(60.0, CalculatorEngine.evaluateExpression("acos(0.5)", true, "DEG"), 0.0);
        assertEquals(1.0, CalculatorEngine.evaluateExpression("ln(e)", true, "RAD"), 1e-12);
        assertEquals(2.0, CalculatorEngine.evaluateExpression("log(100)", true, "RAD"), 1e-12);
        assertEquals(45.0, CalculatorEngine.evaluateExpression("atan(1)", true, "DEG"), 1e-12);
        assertEquals(5.5, CalculatorEngine.evaluateExpression("abs(-5.5)", true, "DEG"), 0.0);

        // Regression: 1 / cos(90) and 1 / (sin(30) - 0.5) must divide by zero instead of floating-point noise
        expectError(() -> CalculatorEngine.evaluateExpression("1 / cos(90)", true, "DEG"), "divide by zero");
        expectError(() -> CalculatorEngine.evaluateExpression("1 / (sin(30) - 0.5)", true, "DEG"), "divide by zero");
        expectError(() -> CalculatorEngine.evaluateExpression(null, false, "DEG"), "expression");
        expectError(() -> CalculatorEngine.evaluateExpression("", true, "DEG"), "expression");
        expectError(() -> CalculatorEngine.evaluateExpression("(2 + 3", false, "DEG"), "parenthesis");
        expectError(() -> CalculatorEngine.evaluateExpression("sin(30)", false, "DEG"), "scientific");
        expectError(() -> CalculatorEngine.evaluateExpression("asin(1.1)", true, "DEG"), "Inverse sine");
        expectError(() -> CalculatorEngine.evaluateExpression("acos(-1.1)", true, "DEG"), "Inverse cosine");
        expectError(() -> CalculatorEngine.evaluateExpression("ln(0)", true, "DEG"), "Natural logarithm");
        expectError(() -> CalculatorEngine.evaluateExpression("tan(100)", true, "GRAD"), "Tangent");
    }

    @Test
    public void percentageCalculatorAllModesAndEdgeCases() {
        assertEquals("50% of 200 = 100", calc("percentage", "50", "200", "of").value);
        assertEquals("0% of -50 = 0", calc("percentage", "0", "-50", "of").value);
        assertEquals("25 is 12.5% of 200", calc("percentage", "25", "200", "as").value);
        CalculatorEngine.setDecimalPlaces(8);
        assertEquals("115", calc("percentage", "15", "100", "increase").value);
        assertEquals("85", calc("percentage", "15", "100", "decrease").value);
        CalculatorEngine.setDecimalPlaces(2);
        expectError(() -> calc("percentage", "10", "0", "as"), "non-zero");
        expectError(() -> calc("percentage", "", "100", "of"), "required");
    }

    // --- B. Education & Mathematics ---

    @Test
    public void sgpaCgpaAndGradeCalculations() {
        assertTrue(calc("sgpa", "8.0, 9.0", "").value.startsWith("8.5"));
        assertTrue(calc("sgpa", "8.0, 9.0", null).value.startsWith("8.5"));
        assertTrue(calc("sgpa", "8, 9", "2, 4").value.startsWith("8.67"));
        expectError(() -> calc("sgpa", "8, 9", "2"), "credit value");
        expectError(() -> calc("sgpa", "10.5", ""), "0 and 10");

        assertTrue(calc("cgpa_percent", "8.5", "").value.startsWith("80.75%"));
        assertTrue(calc("cgpa_percent", "8.5", null).value.startsWith("80.75%"));
        assertTrue(calc("cgpa_percent", "9", "10").value.startsWith("90%"));
        expectError(() -> calc("cgpa_percent", "10.1", "9.5"), "0–10");

        assertTrue(calc("percent_cgpa", "95", "").value.startsWith("10"));
        assertTrue(calc("percent_cgpa", "95", null).value.startsWith("10"));
        expectError(() -> calc("percent_cgpa", "101", "9.5"), "0–100");

        // Grade regression: 57/100 in double is 56.99999999999999, must still meet cutoff 57
        AddedToolCalculations.GradeResult boundary = AddedToolCalculations.grade(
                Collections.singletonList(new AddedToolCalculations.GradeEntry("Math", 57, 100)),
                90, 80, 70, 57);
        assertEquals("D", boundary.grade);
        assertEquals(57.0, boundary.percentage, 1e-12);
        AddedToolCalculations.GradeResult failing = AddedToolCalculations.grade(
                Collections.singletonList(new AddedToolCalculations.GradeEntry("Math", 56.99, 100)),
                90, 80, 70, 57);
        assertEquals("F", failing.grade);
    }

    @Test
    public void hcfLcmPrimeNprNcrProbabilityStatisticsMatrixFormula() {
        assertEquals("15 / 0", calc("hcf_lcm", "0", "15").value);
        assertEquals("6 / 36", calc("hcf_lcm", "-12", "18").value);
        expectError(() -> calc("hcf_lcm", "0", "0"), "non-zero");
        expectError(() -> calc("hcf_lcm", String.valueOf(Long.MAX_VALUE), String.valueOf(Long.MAX_VALUE - 1)), "too large");

        assertEquals("1 is not prime.", calc("prime", "1").value);
        assertEquals("-7 is not prime.", calc("prime", "-7").value);
        assertEquals("2 is prime.", calc("prime", "2").value);
        assertEquals("999999999989 is prime.", calc("prime", "999999999989").value);
        expectError(() -> calc("prime", "3.5"), "whole number");

        assertEquals("1 / 1", calc("npr_ncr", "0", "0").value);
        assertEquals("1 / 1", calc("npr_ncr", "170", "0").value);
        assertTrue(calc("npr_ncr", "170", "170").value.startsWith("1 / 7,257,415,615,307,998,"));
        // Exact BigInteger precision beyond 2^53: 50 P 10 = 37,276,043,023,296,000; 30 C 15 = 155,117,520
        assertEquals("155,117,520 / 202,843,204,931,727,360,000", calc("npr_ncr", "30", "15").value);
        assertEquals("10,272,278,170 / 37,276,043,023,296,000", calc("npr_ncr", "50", "10").value);
        expectError(() -> calc("npr_ncr", "5", "6"), "0 ≤ r ≤ n");

        String prob = calc("probability", "0.4", "0.5").value;
        assertTrue(prob.contains("0.7") && prob.contains("0.2"));
        expectError(() -> calc("probability", "1.2", "0.5"), "between 0 and 1");

        // Regression: -0 and 0 must combine in statistics mode calculation
        String statsZero = calc("statistics", "-0, 0, 5").value;
        assertTrue(statsZero.contains("Mode: 0"));
        assertTrue(statsZero.contains("Mean: 1.67"));

        // det([[1,2,3],[0,1,4],[5,6,0]]) = 1*(0-24) - 2*(0-20) + 3*(0-5) = -24 + 40 - 15 = 1
        assertEquals("1", calc("matrix", "1,2,3;0,1,4;5,6,0", "", "det").value);
        assertEquals("0", calc("matrix", "0,1;0,2", "", "det").value);

        assertEquals("5", calc("formula", "3", "4", "Hypotenuse").value);
        assertEquals("20", calc("formula", "100", "5", "Speed").value);
        assertEquals("2.5", calc("formula", "10", "4", "Density").value);
        expectError(() -> calc("formula", "10", "", "Rectangle area"), "required");
        expectError(() -> calc("formula", "10", "0", "Speed"), "non-zero");
        expectError(() -> calc("formula", "10", "0", "Density"), "non-zero");
    }

    // --- C. Health & Fitness ---

    @Test
    public void healthToolsVerifyBmiWaterCalorieBodyFatAndCycle() {
        assertTrue(calc("bmi", "70", "175", "", "cm").value.startsWith("22.86"));
        assertTrue(calc("bmi", "70", "5", "9", "ft").value.startsWith("22.79"));
        expectError(() -> calc("bmi", "70", "5", "-2", "ft"), "negative");
        expectError(() -> calc("bmi", "70", "-5", "2", "ft"), "negative");

        assertTrue(calc("water", "25", "70", "300").value.contains("2,750 ml (2.75 L)"));
        assertTrue(calc("water", "25", "70", null).value.contains("2,450 ml (2.45 L)"));
        expectError(() -> calc("water", "0", "70", "0"), "1 to 120");

        CalorieBurnGainCalculator.Result cal = CalorieBurnGainCalculator.calculate(
                "25", "Female", "60", "165", "Lightly active", "Cycling", "45", "Gain weight more quickly");
        assertEquals(1345.25, cal.bmr, 1e-6);
        assertEquals(1849.71875, cal.maintenanceCalories, 1e-6);
        assertEquals(2349.71875, cal.targetCalories, 1e-6);
        assertEquals(354.375, cal.exerciseCalories, 1e-6);

        AddedToolCalculations.BodyFatResult femaleBf = AddedToolCalculations.bodyFat(
                "Female", 30, 165, false, 62, "kg", 75, 33, 95, false);
        assertTrue(femaleBf.percentage > 15 && femaleBf.percentage < 35);
        assertEquals(62.0, femaleBf.fatMass + femaleBf.leanMass, 1e-9);

        MenstrualCycleData.Predictions cycle = MenstrualCycleData.calculate("2024-02-29", "2024-03-04", 28);
        assertEquals("2024-03-28", cycle.nextPeriod);
        assertEquals("2024-03-14", cycle.ovulation);
        assertEquals("2024-03-09", cycle.fertileStart);
        assertEquals("2024-03-15", cycle.fertileEnd);
    }

    // --- D. Finance & Money ---

    @Test
    public void financeToolsCoverNormalBoundaryAndPrecisionEdgeCases() {
        assertEquals("1,500 / 11,500", calc("simple_interest", "10000", "7.5", "2").value);
        assertTrue(calc("compound_interest", "10000", "8", "2", "4").value
                .replace(",", "").contains("Maturity amount: 11716.59"));
        assertTrue(calc("compound_interest", "10000", "8", "0", "4").value
                .replace(",", "").contains("Interest earned: 0"));

        // High rate + long duration EMI should converge to principal * monthlyRate, not NaN
        String extremeEmi = calc("emi", "100000", "120", "1200", "months").value;
        assertTrue(extremeEmi.replace(",", "").startsWith("10000\n"));

        assertEquals("20 / 180", calc("discount", "200", "10", "percent").value);
        assertEquals("50 / 150", calc("discount", "200", "50", "amount").value);
        expectError(() -> calc("discount", "0", "-50", "percent"), "0 and 100");
        expectError(() -> calc("discount", "0", "150", "percent"), "0 and 100");

        assertEquals("Profit", calc("profit_loss", "100", "125").summary);
        assertEquals("25 (25%)", calc("profit_loss", "100", "125").value);
        assertEquals("Loss", calc("profit_loss", "100", "75").summary);
        assertEquals("25 (25%)", calc("profit_loss", "100", "75").value);
        expectError(() -> calc("profit_loss", "0", "50"), "non-zero");

        assertTrue(calc("salary", "50000", "10000", "5000").value.startsWith("60,000 / 5,000 / 55,000"));
        expectError(() -> calc("salary", "50000", "0", "60000"), "exceed");

        // Regression: 2.1 / 0.3 in double is 7.000000000000001 -> ceil was 8, must be 7
        assertEquals("2.1; about 7 months.", calc("savings", "2.1", "0", "0.3").value);
        assertEquals("0; about 0 months.", calc("savings", "100", "150", "20").value);

        String sip = calc("sip", "1000", "12", "1").value.replace(",", "");
        assertTrue(sip.startsWith("12000 / 809.33 / 12809.33"));
        assertTrue(calc("sip", "1000", "0", "1").value.replace(",", "").startsWith("12000 / 0 / 12000"));
    }

    // --- E. Unit & Everyday Converters ---

    @Test
    public void everyUnitConverterIsAccurateAndInvertible() {
        assertEquals("1,609.34 metre", conv("length", 4, 0, "1").value);
        assertEquals("1 mile", conv("length", 0, 4, "1609.344").value);

        assertEquals("16 ounce", conv("weight", 3, 4, "1").value);
        assertEquals("1 pound", conv("weight", 4, 3, "16").value);

        assertEquals("0 Kelvin", conv("temperature", 0, 2, "-273.15").value);
        assertEquals("-459.67 Fahrenheit", conv("temperature", 2, 1, "0").value);
        assertEquals("-40 Fahrenheit", conv("temperature", 0, 1, "-40").value);
        expectError(() -> conv("temperature", 0, 1, "-273.16"), "absolute zero");

        CalculatorEngine.setDecimalPlaces(3);
        assertEquals("1.852 km/h", conv("speed", 3, 1, "1").value);
        CalculatorEngine.setDecimalPlaces(2);

        assertEquals("10 L/100 km", conv("fuel", 0, 1, "10").value);
        assertEquals("23.52 mpg (US)", conv("fuel", 0, 2, "10").value);
        expectError(() -> conv("fuel", 0, 1, "0"), "positive");

        assertEquals("835 INR (from USD). Rate is target units per 1 source unit; entered by you, not live.",
                conv("currency", 1, 0, "10", "83.5").value);

        assertEquals("16 tablespoon (15 ml)", conv("cooking", 2, 3, "1").value);
        assertEquals("100 ml", conv("cooking", 5, 0, "80", "0.8").value);
        assertEquals("80 gram", conv("cooking", 0, 5, "100", "0.8").value);

        assertEquals("100 hectare", conv("area", 1, 4, "1").value);
        assertEquals("3.79 litre", conv("volume", 3, 0, "1").value);
        assertEquals("1,000,000 nano", conv("prefix", 4, 6, "1").value);
        assertEquals("-2 kilo", conv("prefix", 0, 1, "-2000").value);
        assertEquals("4.18 kilojoule", conv("energy", 0, 3, "1").value);

        // Regression: 1 acre = 40 gunthas (1 guntha = 101.17141056 m^2, NOT 1011.7141056)
        assertEquals("40 guntha", conv("land", 2, 4, "1").value);
        assertEquals("1 acre", conv("land", 4, 2, "40").value);
        assertEquals("101.17 m²", conv("land", 4, 0, "1").value);
        assertEquals("14,400 ft²", conv("land", 5, 1, "1").value);

        assertTrue(calc("large_number", "10000000").value.contains("crore: 1"));
        assertTrue(calc("large_number", "10000000").value.contains("lakh: 100"));

        assertEquals("31.1 gram", conv("gold", 4, 0, "1").value);
        assertEquals("11.66 gram", conv("gold", 3, 0, "1").value);
        assertEquals("168 hour", conv("time", 4, 2, "1").value);
    }

    // --- F. Date & Time ---

    @Test
    public void dateAndTimeToolsHandleLeapYearsMonthEndAndWorldClock() {
        // Age regressions: leap day, Jan 31 -> Apr 30 month drift, same-day birth
        assertEquals("24 years, 0 months, 1 days · 8767 total days",
                CalculatorEngine.ageAsOf("2000-02-29", "2024-03-01").value);
        assertEquals("26 years, 3 months, 0 days · 9586 total days",
                CalculatorEngine.ageAsOf("2000-01-31", "2026-04-30").value);
        assertEquals("0 years, 0 months, 0 days · 0 total days",
                CalculatorEngine.ageAsOf("2026-04-30", "2026-04-30").value);
        expectError(() -> CalculatorEngine.ageAsOf("2026-05-01", "2026-04-30"), "future");

        assertEquals("1 days (inclusive)", calc("days", "2024-02-29", "2024-02-29", "inclusive").value);
        assertEquals("0 days (exclusive)", calc("days", "2024-02-29", "2024-02-29", "exclusive").value);
        assertEquals("366 days (exclusive)", calc("days", "2024-01-01", "2025-01-01", "exclusive").value);

        AddedToolCalculations.DateDifference ageDiff = AddedToolCalculations.ageDifference("2000-01-31", "2026-04-30");
        assertEquals(26, ageDiff.years);
        assertEquals(3, ageDiff.months);
        assertEquals(0, ageDiff.days);

        AddedToolCalculations.WorkingDayResult work = AddedToolCalculations.workingDays(
                "2024-12-30", "2025-01-05", AddedToolCalculations.WEEKENDS_BOTH,
                new HashSet<>(Arrays.asList("2025-01-01", "2025-01-04")));
        assertEquals(7, work.totalDays);
        assertEquals(4, work.workingDays);
        assertEquals(3, work.nonWorkingDays);

        // World Clock: half-hour offset (New Delhi +05:30 vs UTC) and 45-min offset (Kathmandu +05:45)
        long instant = Instant.parse("2026-06-01T12:00:00Z").toEpochMilli();
        WorldClockTime.Display delhi = WorldClockTime.format("Asia/Kolkata", "UTC", instant, true, Locale.US, true);
        assertEquals("17:30:00", delhi.time);
        assertEquals("5 hours 30 minutes ahead", delhi.difference);
        WorldClockTime.Display kathmandu = WorldClockTime.format("Asia/Kathmandu", "UTC", instant, true, Locale.US, true);
        assertEquals("17:45:00", kathmandu.time);
        assertEquals("5 hours 45 minutes ahead", kathmandu.difference);
    }

    // --- G. Utilities & Technology ---

    @Test
    public void utilityToolsVerifyStorageElectricityMileageRadixAsciiBase64() {
        assertEquals("1,024 MB", conv("storage", 3, 2, "1").value);
        assertEquals("8 bit", conv("storage", 0, 5, "1").value);

        assertEquals("1,600 (tariff estimate; provider fees may differ).", calc("electric_bill", "200", "8").value);
        assertEquals("36 kWh / 288", calc("electric_use", "100", "2", "6", "30", "8").value);
        expectError(() -> calc("electric_use", "100", "1", "25", "1", "8"), "0–24");

        assertEquals("15 km/L · 1,000 total fuel cost · 666.67 per 100 km", calc("mileage", "150", "10", "100").value);

        assertTrue(CalculatorEngine.calculate("number_base", new String[]{"FF"}, 16, 10, 0, 1, "DEG").value.contains("Decimal: 255"));
        expectError(() -> CalculatorEngine.calculate("number_base", new String[]{"١٢"}, 10, 10, 0, 1, "DEG"), "valid value");

        assertEquals("11111111", AddedToolCalculations.convertBase("255", 10, 2));
        assertEquals("-1010", AddedToolCalculations.convertBase("-A", 16, 2));

        assertEquals("72 105", AddedToolCalculations.textToAscii("Hi"));
        assertEquals("Hi", AddedToolCalculations.asciiToText("72, 105"));

        assertEquals("Q2FsY0hpdmU=", AddedToolCalculations.base64Encode("CalcHive"));
        assertEquals("CalcHive", AddedToolCalculations.base64Decode("Q2FsY0hpdmU="));
        expectError(() -> AddedToolCalculations.base64Decode("SGVsbG9="), "malformed");
    }

    // --- H. Shared Expenses ---

    @Test
    public void sharedExpensesAndTipSplitValidateAndBalanceExactly() {
        assertEquals("115 / 38.33\nTip amount: 15", calc("tip_split", "100", "15", "3").value);
        expectError(() -> calc("tip_split", "0", "-20", "2"), "non-negative");
        expectError(() -> calc("tip_split", "100", "10", "2.5"), "whole number");

        String split = calc("shared_expenses", "Alice, Bob, Charlie", "300", "Alice").value;
        assertTrue(split.contains("Fair share: 100 each"));
        assertTrue(split.contains("Bob → Alice: 100"));
        assertTrue(split.contains("Charlie → Alice: 100"));
        expectError(() -> calc("shared_expenses", "Alice, Alice", "100", "Alice"), "unique");
        expectError(() -> calc("shared_expenses", "Alice, , Bob", "100", "Alice"), "empty");

        String settlement = ExpenseSettlement.summarize(Arrays.asList("A", "B", "C"), new double[]{120.50, 30.00, 0.00});
        assertTrue(settlement.contains("Total expenses: ₹150.50"));
        assertTrue(settlement.contains("Fair share (average): ₹50.17 each"));
        assertTrue(settlement.contains("B pays A: ₹20.17"));
        assertTrue(settlement.contains("C pays A: ₹50.16"));
    }

    @Test
    public void everyCatalogToolIsCoveredAndReachable() {
        assertEquals(60, ToolCatalog.all().size());
        for (ToolCatalog.Tool tool : ToolCatalog.all()) {
            assertNotNull(tool.id);
            assertNotNull(tool.name);
            assertTrue(ToolCatalog.isAvailable(tool.id));
        }
    }
}
