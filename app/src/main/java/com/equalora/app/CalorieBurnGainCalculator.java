package com.equalora.app;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Pure calculation and validation logic for the calorie burn and gain tool. */
final class CalorieBurnGainCalculator {
    static final List<String> SEX_OPTIONS = Collections.unmodifiableList(Arrays.asList("Male", "Female"));
    static final List<String> ACTIVITY_OPTIONS = Collections.unmodifiableList(Arrays.asList(
            "Sedentary", "Lightly active", "Moderately active", "Very active", "Extra active"));
    static final List<String> EXERCISE_OPTIONS = Collections.unmodifiableList(Arrays.asList(
            "Walking", "Running", "Cycling", "Swimming", "Strength training"));
    static final List<String> GOAL_OPTIONS = Collections.unmodifiableList(Arrays.asList(
            "Maintain current weight", "Gain weight gradually", "Gain weight more quickly"));

    enum Field { AGE, WEIGHT, HEIGHT, SEX, ACTIVITY, EXERCISE, DURATION, GOAL }

    static final class ValidationException extends IllegalArgumentException {
        final Field field;

        ValidationException(Field field, String message) {
            super(message);
            this.field = field;
        }
    }

    static final class Result {
        final int age;
        final String sex, activity, exercise, goal;
        final int durationMinutes;
        final double bmr, maintenanceCalories, dailySurplus, targetCalories, exerciseCalories;
        final double activityMultiplier, met;

        Result(int age, String sex, double bmr, String activity, double activityMultiplier,
               double maintenanceCalories, String goal, double dailySurplus, double targetCalories,
               String exercise, int durationMinutes, double met, double exerciseCalories) {
            this.age = age;
            this.sex = sex;
            this.bmr = bmr;
            this.activity = activity;
            this.activityMultiplier = activityMultiplier;
            this.maintenanceCalories = maintenanceCalories;
            this.goal = goal;
            this.dailySurplus = dailySurplus;
            this.targetCalories = targetCalories;
            this.exercise = exercise;
            this.durationMinutes = durationMinutes;
            this.met = met;
            this.exerciseCalories = exerciseCalories;
        }
    }

    private CalorieBurnGainCalculator() { }

    static Result calculate(String ageText, String sex, String weightText, String heightText,
                            String activity, String exercise, String durationText, String goal) {
        int age = integer(ageText, Field.AGE, "Enter age as a whole number.");
        if (age < 18 || age > 120) {
            throw new ValidationException(Field.AGE, "Age must be between 18 and 120 years for this adult estimate.");
        }

        double weight = number(weightText, Field.WEIGHT, "Enter your weight in kilograms.");
        if (weight < 25 || weight > 350) {
            throw new ValidationException(Field.WEIGHT, "Weight must be between 25 and 350 kg.");
        }
        double height = number(heightText, Field.HEIGHT, "Enter your height in centimetres.");
        if (height < 100 || height > 250) {
            throw new ValidationException(Field.HEIGHT, "Height must be between 100 and 250 cm.");
        }

        requireOption(sex, SEX_OPTIONS, Field.SEX, "Choose the sex used for the BMR equation.");
        requireOption(activity, ACTIVITY_OPTIONS, Field.ACTIVITY, "Choose your usual daily activity level.");
        requireOption(exercise, EXERCISE_OPTIONS, Field.EXERCISE, "Choose an exercise activity.");
        requireOption(goal, GOAL_OPTIONS, Field.GOAL, "Choose a weight goal.");

        int duration = integer(durationText, Field.DURATION, "Enter exercise duration in whole minutes.");
        if (duration < 1 || duration > 1440) {
            throw new ValidationException(Field.DURATION, "Exercise duration must be from 1 to 1,440 minutes.");
        }

        double sexConstant = "Male".equals(sex) ? 5 : -161;
        double bmr = (10 * weight) + (6.25 * height) - (5 * age) + sexConstant;
        double multiplier = activityMultiplier(activity);
        double maintenance = bmr * multiplier;
        double surplus = surplus(goal);
        double target = maintenance + surplus;
        double met = met(exercise);
        double burned = met * 3.5 * weight / 200 * duration;
        if (!Double.isFinite(bmr) || !Double.isFinite(maintenance) || !Double.isFinite(target)
                || !Double.isFinite(burned)) {
            throw new ValidationException(Field.WEIGHT, "Those values are outside the supported calculation range.");
        }
        return new Result(age, sex, bmr, activity, multiplier, maintenance, goal, surplus,
                target, exercise, duration, met, burned);
    }

    private static int integer(String raw, Field field, String emptyMessage) {
        if (raw == null || raw.trim().isEmpty()) throw new ValidationException(field, emptyMessage);
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            throw new ValidationException(field, "Enter a valid whole number.");
        }
    }

    private static double number(String raw, Field field, String emptyMessage) {
        if (raw == null || raw.trim().isEmpty()) throw new ValidationException(field, emptyMessage);
        try {
            double value = Double.parseDouble(raw.trim());
            if (!Double.isFinite(value) || value <= 0) {
                throw new ValidationException(field, "Enter a positive number.");
            }
            return value;
        } catch (NumberFormatException ex) {
            throw new ValidationException(field, "Enter a valid number.");
        }
    }

    private static void requireOption(String value, List<String> options, Field field, String message) {
        if (value == null || !options.contains(value)) throw new ValidationException(field, message);
    }

    private static double activityMultiplier(String activity) {
        switch (activity) {
            case "Sedentary": return 1.2;
            case "Lightly active": return 1.375;
            case "Moderately active": return 1.55;
            case "Very active": return 1.725;
            case "Extra active": return 1.9;
            default: throw new ValidationException(Field.ACTIVITY, "Choose your usual daily activity level.");
        }
    }

    private static double surplus(String goal) {
        switch (goal) {
            case "Maintain current weight": return 0;
            case "Gain weight gradually": return 250;
            case "Gain weight more quickly": return 500;
            default: throw new ValidationException(Field.GOAL, "Choose a weight goal.");
        }
    }

    private static double met(String exercise) {
        switch (exercise) {
            case "Walking": return 3.5;
            case "Running": return 8.3;
            case "Cycling": return 7.5;
            case "Swimming": return 6.0;
            case "Strength training": return 5.0;
            default: throw new ValidationException(Field.EXERCISE, "Choose an exercise activity.");
        }
    }
}
