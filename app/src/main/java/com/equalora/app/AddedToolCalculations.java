package com.equalora.app;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;
import java.util.Date;
import java.util.GregorianCalendar;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.TimeZone;

/** Calculation helpers for added tools. */
final class AddedToolCalculations {
    private static final long MILLIS_PER_DAY = 86400000L;
    private static final String BASE64 = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/";
    static final int WEEKENDS_NONE = 0;
    static final int WEEKENDS_SATURDAY = 1;
    static final int WEEKENDS_SUNDAY = 2;
    static final int WEEKENDS_BOTH = 3;

    private AddedToolCalculations() {}

    static final class DateDifference {
        final int olderPerson;
        final int years;
        final int months;
        final long days;

        DateDifference(int olderPerson, int years, int months, long days) {
            this.olderPerson = olderPerson;
            this.years = years;
            this.months = months;
            this.days = days;
        }
    }

    static final class WorkingDayResult {
        final long totalDays;
        final long workingDays;
        final long nonWorkingDays;

        WorkingDayResult(long totalDays, long workingDays, long nonWorkingDays) {
            this.totalDays = totalDays;
            this.workingDays = workingDays;
            this.nonWorkingDays = nonWorkingDays;
        }
    }

    static final class GradeEntry {
        final String name;
        final double obtained;
        final double maximum;

        GradeEntry(String name, double obtained, double maximum) {
            this.name = name;
            this.obtained = obtained;
            this.maximum = maximum;
        }
    }

    static final class GradeResult {
        final double obtained;
        final double maximum;
        final double percentage;
        final String grade;

        GradeResult(double obtained, double maximum, double percentage, String grade) {
            this.obtained = obtained;
            this.maximum = maximum;
            this.percentage = percentage;
            this.grade = grade;
        }
    }

    static final class BodyFatResult {
        final double percentage;
        final double fatMass;
        final double leanMass;
        final String weightUnit;

        BodyFatResult(double percentage, double fatMass, double leanMass, String weightUnit) {
            this.percentage = percentage;
            this.fatMass = fatMass;
            this.leanMass = leanMass;
            this.weightUnit = weightUnit;
        }
    }

    static DateDifference ageDifference(String person1Date, String person2Date) {
        Calendar first = parseDate(person1Date);
        Calendar second = parseDate(person2Date);
        int comparison = Long.compare(first.getTimeInMillis(), second.getTimeInMillis());
        Calendar older = comparison <= 0 ? first : second;
        Calendar younger = comparison <= 0 ? second : first;

        int years = younger.get(Calendar.YEAR) - older.get(Calendar.YEAR);
        Calendar cursor = (Calendar) older.clone();
        cursor.add(Calendar.YEAR, years);
        if (cursor.after(younger)) {
            years--;
            cursor = (Calendar) older.clone();
            cursor.add(Calendar.YEAR, years);
        }

        int months = (younger.get(Calendar.YEAR) - cursor.get(Calendar.YEAR)) * 12
                + younger.get(Calendar.MONTH) - cursor.get(Calendar.MONTH);
        Calendar monthCursor = (Calendar) cursor.clone();
        monthCursor.add(Calendar.MONTH, months);
        while (monthCursor.after(younger)) {
            months--;
            monthCursor = (Calendar) cursor.clone();
            monthCursor.add(Calendar.MONTH, months);
        }
        long days = dayNumber(younger) - dayNumber(monthCursor);
        return new DateDifference(comparison < 0 ? 1 : comparison > 0 ? 2 : 0, years, months, days);
    }

    static WorkingDayResult workingDays(String startDate, String endDate,
                                        boolean excludeWeekends, Set<String> holidayDates) {
        return workingDays(startDate, endDate, excludeWeekends ? WEEKENDS_BOTH : WEEKENDS_NONE, holidayDates);
    }

    static WorkingDayResult workingDays(String startDate, String endDate,
                                        int weekendMode, Set<String> holidayDates) {
        if (weekendMode < WEEKENDS_NONE || weekendMode > WEEKENDS_BOTH) {
            throw new IllegalArgumentException("Choose a valid weekend exclusion option.");
        }
        Calendar start = parseDate(startDate);
        Calendar end = parseDate(endDate);
        if (end.before(start)) throw new IllegalArgumentException("End date must be on or after the start date.");

        Set<String> holidays = holidayDates == null ? new HashSet<>() : new HashSet<>(holidayDates);
        long startDay = dayNumber(start);
        long endDay = dayNumber(end);
        long total = endDay - startDay + 1;
        long working = total;
        if (weekendMode != WEEKENDS_NONE) {
            long fullWeeks = total / 7;
            working -= fullWeeks * excludedDaysPerWeek(weekendMode);
            int remainder = (int) (total % 7);
            int firstDay = start.get(Calendar.DAY_OF_WEEK);
            for (int i = 0; i < remainder; i++) {
                int weekday = ((firstDay - Calendar.SUNDAY + i) % 7) + Calendar.SUNDAY;
                if (isExcludedWeekend(weekday, weekendMode)) working--;
            }
        }
        for (String holidayDate : holidays) {
            Calendar holiday = parseDate(holidayDate);
            long holidayDay = dayNumber(holiday);
            int weekday = holiday.get(Calendar.DAY_OF_WEEK);
            if (holidayDay >= startDay && holidayDay <= endDay && !isExcludedWeekend(weekday, weekendMode)) working--;
        }
        return new WorkingDayResult(total, working, total - working);
    }

    private static int excludedDaysPerWeek(int weekendMode) {
        return weekendMode == WEEKENDS_BOTH ? 2 : 1;
    }

    private static boolean isExcludedWeekend(int weekday, int weekendMode) {
        return (weekendMode == WEEKENDS_SATURDAY && weekday == Calendar.SATURDAY)
                || (weekendMode == WEEKENDS_SUNDAY && weekday == Calendar.SUNDAY)
                || (weekendMode == WEEKENDS_BOTH
                && (weekday == Calendar.SATURDAY || weekday == Calendar.SUNDAY));
    }

    static GradeResult grade(Iterable<GradeEntry> entries, double aMin, double bMin,
                             double cMin, double dMin) {
        double[] thresholds = {aMin, bMin, cMin, dMin};
        for (int i = 0; i < thresholds.length; i++) {
            if (!Double.isFinite(thresholds[i]) || thresholds[i] < 0 || thresholds[i] > 100) {
                throw new IllegalArgumentException("Grade boundaries must be between 0 and 100.");
            }
            if (i > 0 && thresholds[i - 1] <= thresholds[i]) {
                throw new IllegalArgumentException("Grade boundaries must descend from A to D.");
            }
        }
        if (entries == null) throw new IllegalArgumentException("Add at least one subject.");
        BigDecimal obtainedBd = BigDecimal.ZERO;
        BigDecimal maximumBd = BigDecimal.ZERO;
        int count = 0;
        for (GradeEntry entry : entries) {
            count++;
            if (entry == null || entry.name == null || entry.name.trim().isEmpty()) {
                throw new IllegalArgumentException("Enter a name for every subject.");
            }
            if (!Double.isFinite(entry.obtained) || entry.obtained < 0) {
                throw new IllegalArgumentException("Obtained marks must be zero or greater.");
            }
            if (!Double.isFinite(entry.maximum) || entry.maximum <= 0) {
                throw new IllegalArgumentException("Maximum marks must be greater than zero.");
            }
            if (entry.obtained > entry.maximum) {
                throw new IllegalArgumentException("Obtained marks cannot exceed maximum marks.");
            }
            obtainedBd = obtainedBd.add(BigDecimal.valueOf(entry.obtained));
            maximumBd = maximumBd.add(BigDecimal.valueOf(entry.maximum));
        }
        if (count == 0) throw new IllegalArgumentException("Add at least one subject.");
        if (maximumBd.signum() <= 0) {
            throw new IllegalArgumentException("The entered marks exceed the supported range.");
        }
        BigDecimal percentageBd = obtainedBd.multiply(BigDecimal.valueOf(100))
                .divide(maximumBd, 12, RoundingMode.HALF_UP);
        double obtained = obtainedBd.doubleValue();
        double maximum = maximumBd.doubleValue();
        double percentage = percentageBd.doubleValue();
        if (!Double.isFinite(maximum) || maximum <= 0 || !Double.isFinite(obtained) || !Double.isFinite(percentage)) {
            throw new IllegalArgumentException("The entered marks exceed the supported range.");
        }
        String grade = percentageBd.compareTo(BigDecimal.valueOf(aMin)) >= 0 ? "A"
                : percentageBd.compareTo(BigDecimal.valueOf(bMin)) >= 0 ? "B"
                : percentageBd.compareTo(BigDecimal.valueOf(cMin)) >= 0 ? "C"
                : percentageBd.compareTo(BigDecimal.valueOf(dMin)) >= 0 ? "D" : "F";
        return new GradeResult(obtained, maximum, percentage, grade);
    }

    static String convertBase(String raw, int sourceBase, int destinationBase) {
        if (raw == null || raw.trim().isEmpty()) throw new IllegalArgumentException("Enter an integer to convert.");
        if (raw.length() > 4096) throw new IllegalArgumentException("Input is too long; the supported limit is 4,096 characters.");
        if (!isSupportedBase(sourceBase) || !isSupportedBase(destinationBase)) {
            throw new IllegalArgumentException("Choose a supported source and destination base.");
        }
        String value = raw.trim();
        int offset = value.startsWith("-") ? 1 : 0;
        if (offset == value.length()) throw new IllegalArgumentException("Enter digits after the minus sign.");
        for (int i = offset; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c > 127 || Character.digit(c, sourceBase) < 0) {
                throw new IllegalArgumentException("Input contains a digit that is invalid for base " + sourceBase + ".");
            }
        }
        try {
            return new BigInteger(value, sourceBase).toString(destinationBase).toUpperCase(Locale.ROOT);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Enter a valid integer for the selected source base.");
        }
    }

    private static boolean isSupportedBase(int base) {
        return base == 2 || base == 8 || base == 10 || base == 16;
    }

    static String textToAscii(String input) {
        if (input == null || input.isEmpty()) throw new IllegalArgumentException("Enter text to convert.");
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            char value = input.charAt(i);
            if (value > 127) throw new IllegalArgumentException("Standard ASCII supports characters from 0 to 127 only.");
            if (i > 0) result.append(' ');
            result.append((int) value);
        }
        return result.toString();
    }

    static String asciiToText(String input) {
        if (input == null || input.trim().isEmpty()) throw new IllegalArgumentException("Enter decimal ASCII values separated by spaces or commas.");
        String[] values = input.trim().split("[,\\s]+");
        if (values.length == 0) throw new IllegalArgumentException("Enter one or more decimal ASCII values.");
        StringBuilder result = new StringBuilder();
        for (String value : values) {
            final int code;
            try {
                if (!value.matches("[0-9]+")) throw new NumberFormatException();
                code = Integer.parseInt(value);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Use decimal ASCII numbers separated by spaces or commas.");
            }
            if (code < 0 || code > 127) throw new IllegalArgumentException("ASCII values must be between 0 and 127.");
            result.append((char) code);
        }
        return result.toString();
    }

    static String asciiDisplay(String decoded) {
        StringBuilder visible = new StringBuilder();
        for (int i = 0; i < decoded.length(); i++) {
            int value = decoded.charAt(i);
            switch (value) {
                case 0: visible.append("\\0"); break;
                case 9: visible.append("\\t"); break;
                case 10: visible.append("\\n"); break;
                case 11: visible.append("\\v"); break;
                case 12: visible.append("\\f"); break;
                case 13: visible.append("\\r"); break;
                default:
                    if (value < 32 || value == 127) visible.append(String.format(Locale.ROOT, "\\x%02X", value));
                    else visible.append((char) value);
            }
        }
        return visible.toString();
    }

    static String base64Encode(String input) {
        if (input == null) throw new IllegalArgumentException("Enter text to encode.");
        byte[] bytes = input.getBytes(StandardCharsets.UTF_8);
        StringBuilder output = new StringBuilder(((bytes.length + 2) / 3) * 4);
        for (int i = 0; i < bytes.length; i += 3) {
            int first = bytes[i] & 0xff;
            int second = i + 1 < bytes.length ? bytes[i + 1] & 0xff : 0;
            int third = i + 2 < bytes.length ? bytes[i + 2] & 0xff : 0;
            output.append(BASE64.charAt(first >>> 2));
            output.append(BASE64.charAt(((first & 3) << 4) | (second >>> 4)));
            output.append(i + 1 < bytes.length ? BASE64.charAt(((second & 15) << 2) | (third >>> 6)) : '=');
            output.append(i + 2 < bytes.length ? BASE64.charAt(third & 63) : '=');
        }
        return output.toString();
    }

    static String base64Decode(String input) {
        if (input == null) throw new IllegalArgumentException("Enter Base64 text to decode.");
        if (input.isEmpty()) return "";
        if ((input.length() & 3) != 0) throw new IllegalArgumentException("Base64 length must be a multiple of four.");
        int padding = input.endsWith("==") ? 2 : input.endsWith("=") ? 1 : 0;
        int dataLength = input.length() - padding;
        for (int i = 0; i < dataLength; i++) {
            if (base64Value(input.charAt(i)) < 0) throw new IllegalArgumentException("Input contains an invalid Base64 character.");
        }
        for (int i = dataLength; i < input.length(); i++) {
            if (input.charAt(i) != '=') throw new IllegalArgumentException("Base64 padding must appear only at the end.");
        }
        if (padding > 0 && input.length() < 4) throw new IllegalArgumentException("Base64 padding is malformed.");
        if (padding == 2 && (base64Value(input.charAt(input.length() - 3)) & 15) != 0) {
            throw new IllegalArgumentException("Base64 padding is malformed.");
        }
        if (padding == 1 && (base64Value(input.charAt(input.length() - 2)) & 3) != 0) {
            throw new IllegalArgumentException("Base64 padding is malformed.");
        }

        byte[] decoded = new byte[(input.length() / 4) * 3 - padding];
        int out = 0;
        for (int i = 0; i < input.length(); i += 4) {
            int a = base64Value(input.charAt(i));
            int b = base64Value(input.charAt(i + 1));
            int c = input.charAt(i + 2) == '=' ? 0 : base64Value(input.charAt(i + 2));
            int d = input.charAt(i + 3) == '=' ? 0 : base64Value(input.charAt(i + 3));
            int block = (a << 18) | (b << 12) | (c << 6) | d;
            if (out < decoded.length) decoded[out++] = (byte) (block >>> 16);
            if (out < decoded.length) decoded[out++] = (byte) (block >>> 8);
            if (out < decoded.length) decoded[out++] = (byte) block;
        }
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(decoded)).toString();
        } catch (CharacterCodingException ex) {
            throw new IllegalArgumentException("Decoded bytes are not valid UTF-8 text.");
        }
    }

    private static int base64Value(char c) {
        return c < 128 ? BASE64.indexOf(c) : -1;
    }

    static BodyFatResult bodyFat(String sex, double age, double height, boolean heightIsInches,
                                 double weight, String weightUnit, double waist, double neck,
                                 double hip, boolean circumferenceIsInches) {
        if (!"Male".equals(sex) && !"Female".equals(sex)) throw new IllegalArgumentException("Choose a sex used by the selected formula.");
        if (!Double.isFinite(age) || age < 18 || age > 120) throw new IllegalArgumentException("Age must be between 18 and 120 for this adult estimate.");
        if (!Double.isFinite(height) || height <= 0) throw new IllegalArgumentException("Height must be greater than zero.");
        if (!Double.isFinite(weight) || weight <= 0) throw new IllegalArgumentException("Weight must be greater than zero.");
        if (!Double.isFinite(waist) || waist <= 0 || !Double.isFinite(neck) || neck <= 0) {
            throw new IllegalArgumentException("Waist and neck measurements must be greater than zero.");
        }
        if (!Double.isFinite(hip) || hip < 0) throw new IllegalArgumentException("Hip measurement must be zero or greater.");

        double heightIn = heightIsInches ? height : height / 2.54;
        double waistIn = circumferenceIsInches ? waist : waist / 2.54;
        double neckIn = circumferenceIsInches ? neck : neck / 2.54;
        double hipIn = circumferenceIsInches ? hip : hip / 2.54;
        double percentage;
        if ("Male".equals(sex)) {
            double abdomenMinusNeck = waistIn - neckIn;
            if (abdomenMinusNeck <= 0) throw new IllegalArgumentException("Waist/abdomen must be larger than neck for this formula.");
            percentage = 86.010 * Math.log10(abdomenMinusNeck) - 70.041 * Math.log10(heightIn) + 36.76;
        } else {
            if (hip <= 0) throw new IllegalArgumentException("Enter a hip measurement for the female formula.");
            double waistHipMinusNeck = waistIn + hipIn - neckIn;
            if (waistHipMinusNeck <= 0) throw new IllegalArgumentException("Waist plus hip must be larger than neck for this formula.");
            percentage = 163.205 * Math.log10(waistHipMinusNeck) - 97.684 * Math.log10(heightIn) - 78.387;
        }
        if (!Double.isFinite(percentage) || percentage < 0 || percentage > 100) {
            throw new IllegalArgumentException("These measurements are outside the valid range of the estimation formula.");
        }
        double fatMass = weight * percentage / 100.0;
        return new BodyFatResult(percentage, fatMass, weight - fatMass, weightUnit);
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
        calendar.set(year, month - 1, day, 0, 0, 0);
        calendar.set(Calendar.MILLISECOND, 0);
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

    private static long dayNumber(Calendar calendar) {
        return calendar.getTimeInMillis() / MILLIS_PER_DAY;
    }
}
