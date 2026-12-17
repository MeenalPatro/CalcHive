package com.equalora.app;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Built-in city choices. Zone identifiers are IANA names, never fixed UTC offsets. */
final class WorldClockCityCatalog {
    private static final List<WorldClockCity> CITIES = Collections.unmodifiableList(Arrays.asList(
            city("new_delhi", "New Delhi", "India", "Asia/Kolkata"),
            city("london", "London", "United Kingdom", "Europe/London"),
            city("new_york", "New York", "United States", "America/New_York"),
            city("tokyo", "Tokyo", "Japan", "Asia/Tokyo"),
            city("dubai", "Dubai", "United Arab Emirates", "Asia/Dubai"),
            city("sydney", "Sydney", "Australia", "Australia/Sydney"),
            city("paris", "Paris", "France", "Europe/Paris"),
            city("singapore", "Singapore", "Singapore", "Asia/Singapore"),
            city("adelaide", "Adelaide", "Australia", "Australia/Adelaide"),
            city("amsterdam", "Amsterdam", "The Netherlands", "Europe/Amsterdam"),
            city("auckland", "Auckland", "New Zealand", "Pacific/Auckland"),
            city("bangkok", "Bangkok", "Thailand", "Asia/Bangkok"),
            city("beijing", "Beijing", "China", "Asia/Shanghai"),
            city("berlin", "Berlin", "Germany", "Europe/Berlin"),
            city("brussels", "Brussels", "Belgium", "Europe/Brussels"),
            city("brisbane", "Brisbane", "Australia", "Australia/Brisbane"),
            city("buenos_aires", "Buenos Aires", "Argentina", "America/Argentina/Buenos_Aires"),
            city("cairo", "Cairo", "Egypt", "Africa/Cairo"),
            city("cape_town", "Cape Town", "South Africa", "Africa/Johannesburg"),
            city("chicago", "Chicago", "United States", "America/Chicago"),
            city("copenhagen", "Copenhagen", "Denmark", "Europe/Copenhagen"),
            city("dhaka", "Dhaka", "Bangladesh", "Asia/Dhaka"),
            city("doha", "Doha", "Qatar", "Asia/Qatar"),
            city("dublin", "Dublin", "Ireland", "Europe/Dublin"),
            city("hong_kong", "Hong Kong", "Hong Kong", "Asia/Hong_Kong"),
            city("honolulu", "Honolulu", "United States", "Pacific/Honolulu"),
            city("istanbul", "Istanbul", "Turkey", "Europe/Istanbul"),
            city("jakarta", "Jakarta", "Indonesia", "Asia/Jakarta"),
            city("jerusalem", "Jerusalem", "Israel", "Asia/Jerusalem"),
            city("karachi", "Karachi", "Pakistan", "Asia/Karachi"),
            city("kathmandu", "Kathmandu", "Nepal", "Asia/Kathmandu"),
            city("kuala_lumpur", "Kuala Lumpur", "Malaysia", "Asia/Kuala_Lumpur"),
            city("lagos", "Lagos", "Nigeria", "Africa/Lagos"),
            city("los_angeles", "Los Angeles", "United States", "America/Los_Angeles"),
            city("manila", "Manila", "Philippines", "Asia/Manila"),
            city("mexico_city", "Mexico City", "Mexico", "America/Mexico_City"),
            city("moscow", "Moscow", "Russia", "Europe/Moscow"),
            city("nairobi", "Nairobi", "Kenya", "Africa/Nairobi"),
            city("oslo", "Oslo", "Norway", "Europe/Oslo"),
            city("perth", "Perth", "Australia", "Australia/Perth"),
            city("reykjavik", "Reykjavik", "Iceland", "Atlantic/Reykjavik"),
            city("rio_de_janeiro", "Rio de Janeiro", "Brazil", "America/Sao_Paulo"),
            city("riyadh", "Riyadh", "Saudi Arabia", "Asia/Riyadh"),
            city("rome", "Rome", "Italy", "Europe/Rome"),
            city("san_francisco", "San Francisco", "United States", "America/Los_Angeles"),
            city("sao_paulo", "Sao Paulo", "Brazil", "America/Sao_Paulo"),
            city("seoul", "Seoul", "South Korea", "Asia/Seoul"),
            city("shanghai", "Shanghai", "China", "Asia/Shanghai"),
            city("stockholm", "Stockholm", "Sweden", "Europe/Stockholm"),
            city("taipei", "Taipei", "Taiwan", "Asia/Taipei"),
            city("toronto", "Toronto", "Canada", "America/Toronto"),
            city("vancouver", "Vancouver", "Canada", "America/Vancouver"),
            city("vienna", "Vienna", "Austria", "Europe/Vienna"),
            city("warsaw", "Warsaw", "Poland", "Europe/Warsaw"),
            city("zurich", "Zurich", "Switzerland", "Europe/Zurich")
    ));

    private static final List<String> DEFAULT_IDS = Collections.unmodifiableList(Arrays.asList(
            "new_delhi", "london", "new_york", "tokyo", "dubai", "sydney", "paris", "singapore"));

    private WorldClockCityCatalog() { }

    private static WorldClockCity city(String id, String name, String country, String zoneId) {
        return new WorldClockCity(id, name, country, zoneId);
    }

    static List<WorldClockCity> all() { return CITIES; }
    static List<String> defaultIds() { return DEFAULT_IDS; }

    static WorldClockCity find(String id) {
        if (id == null) return null;
        for (WorldClockCity city : CITIES) if (city.id.equals(id)) return city;
        return null;
    }

    static List<WorldClockCity> search(String query, List<WorldClockCity> selected) {
        java.util.HashSet<String> selectedIds = new java.util.HashSet<>();
        if (selected != null) for (WorldClockCity city : selected) selectedIds.add(city.id);
        List<WorldClockCity> matches = new ArrayList<>();
        for (WorldClockCity city : CITIES) {
            if (!selectedIds.contains(city.id) && city.matches(query)) matches.add(city);
        }
        Collections.sort(matches, Comparator.comparing(city -> city.name,
                String.CASE_INSENSITIVE_ORDER));
        return matches;
    }
}
