package com.equalora.app;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/** Ordered city-list encoding shared by the UI and its tests. */
final class WorldClockCitySelection {
    private WorldClockCitySelection() { }

    static List<WorldClockCity> restore(String savedIds, boolean hasSavedList) {
        List<WorldClockCity> restored = new ArrayList<>();
        Iterable<String> ids;
        if (!hasSavedList) {
            ids = WorldClockCityCatalog.defaultIds();
        } else {
            List<String> parsed = new ArrayList<>();
            if (savedIds != null && !savedIds.isEmpty()) {
                for (String id : savedIds.split("\\n")) parsed.add(id.trim());
            }
            ids = parsed;
        }
        LinkedHashSet<String> seen = new LinkedHashSet<>();
        for (String id : ids) {
            WorldClockCity city = WorldClockCityCatalog.find(id);
            if (city != null && seen.add(city.id)) restored.add(city);
        }
        return restored;
    }

    static String encode(List<WorldClockCity> cities) {
        StringBuilder encoded = new StringBuilder();
        if (cities == null) return "";
        for (WorldClockCity city : cities) {
            if (city == null || city.id == null || city.id.isEmpty()) continue;
            if (encoded.length() > 0) encoded.append('\n');
            encoded.append(city.id);
        }
        return encoded.toString();
    }

    static boolean add(List<WorldClockCity> cities, WorldClockCity candidate) {
        if (cities == null || candidate == null) return false;
        for (WorldClockCity city : cities) if (city.id.equals(candidate.id)) return false;
        return cities.add(candidate);
    }

    static boolean remove(List<WorldClockCity> cities, String id) {
        if (cities == null || id == null) return false;
        for (int i = 0; i < cities.size(); i++) {
            if (id.equals(cities.get(i).id)) {
                cities.remove(i);
                return true;
            }
        }
        return false;
    }
}
