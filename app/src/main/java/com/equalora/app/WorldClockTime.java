package com.equalora.app;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Current city display values, calculated from IANA zones and the device's current time zone. */
final class WorldClockTime {
    static final class Display {
        final String time;
        final String date;
        final String abbreviation;
        final String difference;

        Display(String time, String date, String abbreviation, String difference) {
            this.time = time;
            this.date = date;
            this.abbreviation = abbreviation;
            this.difference = difference;
        }
    }

    private WorldClockTime() { }

    static String localZoneId(boolean javaTimeAvailable) {
        return javaTimeAvailable ? Api26.localZoneId() : TimeZone.getDefault().getID();
    }

    static Display format(String cityZoneId, String localZoneId, long instantMillis,
                          boolean twentyFourHour, Locale locale, boolean javaTimeAvailable) {
        Locale selectedLocale = locale == null ? Locale.getDefault() : locale;
        return javaTimeAvailable
                ? Api26.format(cityZoneId, localZoneId, instantMillis, twentyFourHour, selectedLocale)
                : formatLegacy(cityZoneId, localZoneId, instantMillis, twentyFourHour, selectedLocale);
    }

    static String describeDifference(int offsetDifferenceSeconds) {
        int totalMinutes = Math.round(offsetDifferenceSeconds / 60f);
        if (totalMinutes == 0) return "Local time";
        boolean ahead = totalMinutes > 0;
        int remaining = Math.abs(totalMinutes);
        int days = remaining / (24 * 60);
        int hours = (remaining % (24 * 60)) / 60;
        int minutes = remaining % 60;
        StringBuilder description = new StringBuilder();
        appendUnit(description, days, "day");
        appendUnit(description, hours, "hour");
        appendUnit(description, minutes, "minute");
        description.append(ahead ? " ahead" : " behind");
        return description.toString();
    }

    private static void appendUnit(StringBuilder text, int count, String unit) {
        if (count == 0) return;
        if (text.length() > 0) text.append(' ');
        text.append(count).append(' ').append(unit);
        if (count != 1) text.append('s');
    }

    private static Display formatLegacy(String cityZoneId, String localZoneId, long instantMillis,
                                        boolean twentyFourHour, Locale locale) {
        TimeZone cityZone = TimeZone.getTimeZone(cityZoneId);
        TimeZone localZone = TimeZone.getTimeZone(localZoneId);
        Date instant = new Date(instantMillis);
        SimpleDateFormat timeFormat = new SimpleDateFormat(twentyFourHour ? "HH:mm:ss" : "h:mm:ss a", locale);
        SimpleDateFormat dateFormat = new SimpleDateFormat("EEE, d MMM yyyy", locale);
        SimpleDateFormat zoneFormat = new SimpleDateFormat("z", locale);
        timeFormat.setTimeZone(cityZone);
        dateFormat.setTimeZone(cityZone);
        zoneFormat.setTimeZone(cityZone);
        int offsetDifferenceSeconds = (cityZone.getOffset(instantMillis) - localZone.getOffset(instantMillis)) / 1000;
        return new Display(timeFormat.format(instant), dateFormat.format(instant), zoneFormat.format(instant),
                describeDifference(offsetDifferenceSeconds));
    }

    /** Isolated so API 24–25 devices never load java.time classes unavailable on those versions. */
    private static final class Api26 {
        private static final java.util.Map<String, java.time.ZoneId> ZONES = new java.util.HashMap<>();

        static String localZoneId() {
            return java.time.ZoneId.systemDefault().getId();
        }

        static Display format(String cityZoneId, String localZoneId, long instantMillis,
                              boolean twentyFourHour, Locale locale) {
            java.time.Instant instant = java.time.Instant.ofEpochMilli(instantMillis);
            java.time.ZoneId cityZone = zone(cityZoneId);
            java.time.ZoneId localZone = zone(localZoneId);
            java.time.ZonedDateTime cityTime = instant.atZone(cityZone);
            java.time.ZoneOffset cityOffset = cityZone.getRules().getOffset(instant);
            java.time.ZoneOffset localOffset = localZone.getRules().getOffset(instant);
            java.time.format.DateTimeFormatter timeFormat = java.time.format.DateTimeFormatter.ofPattern(
                    twentyFourHour ? "HH:mm:ss" : "h:mm:ss a", locale);
            java.time.format.DateTimeFormatter dateFormat = java.time.format.DateTimeFormatter.ofPattern(
                    "EEE, d MMM yyyy", locale);
            java.time.format.DateTimeFormatter zoneFormat = java.time.format.DateTimeFormatter.ofPattern("z", locale);
            return new Display(timeFormat.format(cityTime), dateFormat.format(cityTime),
                    zoneFormat.format(cityTime),
                    describeDifference(cityOffset.getTotalSeconds() - localOffset.getTotalSeconds()));
        }

        private static java.time.ZoneId zone(String id) {
            java.time.ZoneId cached = ZONES.get(id);
            if (cached != null) return cached;
            java.time.ZoneId zone = java.time.ZoneId.of(id);
            ZONES.put(id, zone);
            return zone;
        }
    }
}
