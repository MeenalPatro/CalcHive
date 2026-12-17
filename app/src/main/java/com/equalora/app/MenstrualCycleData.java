package com.equalora.app;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.Locale;
import java.util.TimeZone;

/** Pure date validation and prediction calculations for the cycle calendar. */
final class MenstrualCycleData {
    static final int MIN_CYCLE_LENGTH = 15;
    static final int MAX_CYCLE_LENGTH = 60;

    private MenstrualCycleData() {}

    static final class Predictions {
        final String periodStart;
        final String periodEnd;
        final int cycleLength;
        final String nextPeriod;
        final String ovulation;
        final String fertileStart;
        final String fertileEnd;

        Predictions(String periodStart, String periodEnd, int cycleLength, String nextPeriod,
                    String ovulation, String fertileStart, String fertileEnd) {
            this.periodStart = periodStart;
            this.periodEnd = periodEnd;
            this.cycleLength = cycleLength;
            this.nextPeriod = nextPeriod;
            this.ovulation = ovulation;
            this.fertileStart = fertileStart;
            this.fertileEnd = fertileEnd;
        }
    }

    static Predictions calculate(String periodStart, String periodEnd, int cycleLength) {
        validatePeriodDates(periodStart, periodEnd);
        if (cycleLength < MIN_CYCLE_LENGTH || cycleLength > MAX_CYCLE_LENGTH) {
            throw new IllegalArgumentException("Cycle length must be between " + MIN_CYCLE_LENGTH
                    + " and " + MAX_CYCLE_LENGTH + " days.");
        }
        String nextPeriod = addDays(periodStart, cycleLength);
        String ovulation = addDays(nextPeriod, -14);
        return new Predictions(periodStart, periodEnd, cycleLength, nextPeriod, ovulation,
                addDays(ovulation, -5), addDays(ovulation, 1));
    }

    static void validatePeriodDates(String start, String end) {
        if (!isValid(start)) throw new IllegalArgumentException("Choose a valid period start date.");
        if (!isValid(end)) throw new IllegalArgumentException("Choose a valid period end date.");
        if (daysBetween(start, end) < 0) {
            throw new IllegalArgumentException("Period end date must be on or after the start date.");
        }
    }

    static long daysBetween(String start, String end) {
        return dayNumber(parseDate(end)) - dayNumber(parseDate(start));
    }

    static String addDays(String date, int days) {
        Calendar calendar = parseDate(date);
        calendar.add(Calendar.DAY_OF_MONTH, days);
        return formatDate(calendar);
    }

    static Calendar parseDate(String value) {
        if (value == null || !value.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
            throw new IllegalArgumentException("Choose a valid date.");
        }
        int year = Integer.parseInt(value.substring(0, 4));
        int month = Integer.parseInt(value.substring(5, 7));
        int day = Integer.parseInt(value.substring(8, 10));
        if (year < 1 || month < 1 || month > 12) throw new IllegalArgumentException("Choose a valid date.");
        GregorianCalendar calendar = new GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.US);
        calendar.setGregorianChange(new Date(Long.MIN_VALUE));
        calendar.setLenient(false);
        calendar.clear();
        calendar.set(year, month - 1, day, 12, 0, 0);
        try {
            calendar.getTimeInMillis();
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Choose a valid date.");
        }
        return calendar;
    }

    static String formatDate(Calendar calendar) {
        return String.format(Locale.US, "%04d-%02d-%02d", calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.DAY_OF_MONTH));
    }

    static String displayDate(String date) {
        SimpleDateFormat format = new SimpleDateFormat("d MMM yyyy", Locale.getDefault());
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(parseDate(date).getTime());
    }

    static String monthLabel(int year, int month) {
        Calendar calendar = new GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.US);
        calendar.clear();
        calendar.set(year, month, 1, 12, 0, 0);
        SimpleDateFormat format = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(calendar.getTime());
    }

    static boolean isValid(String date) {
        try { parseDate(date); return true; }
        catch (IllegalArgumentException ex) { return false; }
    }

    private static long dayNumber(Calendar calendar) {
        return Math.floorDiv(calendar.getTimeInMillis(), 86400000L);
    }
}
