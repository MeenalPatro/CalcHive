package com.equalora.app;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class CalorieBurnGainCalculatorTest {
    private CalorieBurnGainCalculator.Result calculate(String sex, String activity, String goal,
                                                       String exercise, String duration) {
        return CalorieBurnGainCalculator.calculate("30", sex, "70", "175", activity,
                exercise, duration, goal);
    }

    @Test public void mifflinStJeorAndMetFormulaProduceExpectedEstimates() {
        CalorieBurnGainCalculator.Result male = calculate("Male", "Moderately active",
                "Gain weight gradually", "Running", "30");
        assertEquals(1648.75, male.bmr, 0.0001);
        assertEquals(2555.5625, male.maintenanceCalories, 0.0001);
        assertEquals(250, male.dailySurplus, 0.0001);
        assertEquals(2805.5625, male.targetCalories, 0.0001);
        assertEquals(305.025, male.exerciseCalories, 0.0001);
        assertEquals(8.3, male.met, 0.0001);

        CalorieBurnGainCalculator.Result female = calculate("Female", "Sedentary",
                "Maintain current weight", "Walking", "30");
        assertEquals(1482.75, female.bmr, 0.0001);
        assertEquals(female.maintenanceCalories, female.targetCalories, 0.0001);
        assertEquals(0, female.dailySurplus, 0.0001);
        assertEquals(128.625, female.exerciseCalories, 0.0001);
    }

    @Test public void activityMultipliersAndGainGoalsUseRequestedValues() {
        assertEquals(1.2, calculate("Male", "Sedentary", "Maintain current weight", "Walking", "1").activityMultiplier, 0.0001);
        assertEquals(1.375, calculate("Male", "Lightly active", "Gain weight gradually", "Walking", "1").activityMultiplier, 0.0001);
        assertEquals(1.55, calculate("Male", "Moderately active", "Gain weight gradually", "Walking", "1").activityMultiplier, 0.0001);
        assertEquals(1.725, calculate("Male", "Very active", "Gain weight more quickly", "Walking", "1").activityMultiplier, 0.0001);
        CalorieBurnGainCalculator.Result extra = calculate("Male", "Extra active", "Gain weight more quickly", "Strength training", "1");
        assertEquals(1.9, extra.activityMultiplier, 0.0001);
        assertEquals(500, extra.dailySurplus, 0.0001);
        assertEquals(5.0, extra.met, 0.0001);
    }

    @Test public void newToolIsInHealthSearchAndFavouriteRegistry() {
        ToolCatalog.Tool tool = ToolCatalog.find("calorie_burn_gain");
        assertEquals("Calorie Burn & Gain Calculator", tool.name);
        assertEquals("Health & Fitness", tool.category);
        assertTrue(ToolCatalog.category("Health & Fitness").contains(tool));
        assertTrue(ToolCatalog.search("workout calories").contains(tool));
        assertTrue(ToolCatalog.search("calorie burn").contains(tool));
        assertTrue(ToolCatalog.searchFavourites(java.util.Collections.singleton("calorie_burn_gain"), "gain", "Health").contains(tool));
    }

    @Test public void inputValidationRejectsEmptyMalformedOutOfRangeAndInvalidSelections() {
        expectInvalid("", "Male", "70", "175", "Sedentary", "Walking", "30", "Maintain current weight", CalorieBurnGainCalculator.Field.AGE);
        expectInvalid("17", "Male", "70", "175", "Sedentary", "Walking", "30", "Maintain current weight", CalorieBurnGainCalculator.Field.AGE);
        expectInvalid("30", "Male", "bad", "175", "Sedentary", "Walking", "30", "Maintain current weight", CalorieBurnGainCalculator.Field.WEIGHT);
        expectInvalid("30", "Female", "70", "99", "Sedentary", "Walking", "30", "Maintain current weight", CalorieBurnGainCalculator.Field.HEIGHT);
        expectInvalid("30", "Other", "70", "175", "Sedentary", "Walking", "30", "Maintain current weight", CalorieBurnGainCalculator.Field.SEX);
        expectInvalid("30", "Male", "70", "175", "Unknown", "Walking", "30", "Maintain current weight", CalorieBurnGainCalculator.Field.ACTIVITY);
        expectInvalid("30", "Male", "70", "175", "Sedentary", "Walking", "0", "Maintain current weight", CalorieBurnGainCalculator.Field.DURATION);
        expectInvalid("30", "Male", "70", "175", "Sedentary", "Walking", "30", "Unknown", CalorieBurnGainCalculator.Field.GOAL);
    }

    private void expectInvalid(String age, String sex, String weight, String height, String activity,
                               String exercise, String duration, String goal,
                               CalorieBurnGainCalculator.Field expectedField) {
        try {
            CalorieBurnGainCalculator.calculate(age, sex, weight, height, activity, exercise, duration, goal);
            fail("Expected input validation to fail for " + expectedField);
        } catch (CalorieBurnGainCalculator.ValidationException ex) {
            assertEquals(expectedField, ex.field);
        }
    }
}
