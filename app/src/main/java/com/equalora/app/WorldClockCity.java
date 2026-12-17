package com.equalora.app;

import java.util.Locale;

/** A searchable city entry with its IANA time-zone identifier. */
final class WorldClockCity {
    final String id;
    final String name;
    final String country;
    final String zoneId;

    WorldClockCity(String id, String name, String country, String zoneId) {
        this.id = id;
        this.name = name;
        this.country = country;
        this.zoneId = zoneId;
    }

    boolean matches(String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) return true;
        String fields = (name + " " + country + " " + zoneId + " " + id + " " + countryAliases())
                .toLowerCase(Locale.ROOT);
        return fields.contains(needle);
    }

    private String countryAliases() {
        if ("United States".equals(country)) return "USA US America";
        if ("United Arab Emirates".equals(country)) return "UAE Emirates";
        if ("United Kingdom".equals(country)) return "UK Britain England";
        if ("South Korea".equals(country)) return "Korea";
        if ("The Netherlands".equals(country)) return "Netherlands Holland";
        return "";
    }
}
