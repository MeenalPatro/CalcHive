package com.equalora.app;

import org.junit.Test;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import static org.junit.Assert.*;

public class WorldClockTest {
    @Test public void worldClockIsIntegratedOnceInDateAndTimeAndSearchable() {
        assertEquals("Date & Time", ToolCatalog.find("world_clock").category);
        assertEquals("World Clock", ToolCatalog.find("world_clock").name);
        assertEquals(1, ToolCatalog.category("Date & Time").stream()
                .filter(city -> city.id.equals("world_clock")).count());
        assertTrue(ToolCatalog.search("world clock").stream()
                .anyMatch(tool -> tool.id.equals("world_clock")));
    }

    @Test public void cityCatalogUsesValidTimeZonesAndProvidesRequestedDefaults() {
        assertEquals(8, WorldClockCityCatalog.defaultIds().size());
        assertEquals("New Delhi", WorldClockCityCatalog.find("new_delhi").name);
        assertEquals("London", WorldClockCityCatalog.find("london").name);
        assertEquals("New York", WorldClockCityCatalog.find("new_york").name);
        assertEquals("Tokyo", WorldClockCityCatalog.find("tokyo").name);
        assertEquals("Dubai", WorldClockCityCatalog.find("dubai").name);
        assertEquals("Sydney", WorldClockCityCatalog.find("sydney").name);
        assertEquals("Paris", WorldClockCityCatalog.find("paris").name);
        assertEquals("Singapore", WorldClockCityCatalog.find("singapore").name);
        for (WorldClockCity city : WorldClockCityCatalog.all()) {
            assertTrue("Invalid IANA time zone for " + city.name,
                    ZoneId.getAvailableZoneIds().contains(city.zoneId));
        }
    }

    @Test public void citySearchMatchesCityOrCountryAndHidesAlreadySelectedCities() {
        List<WorldClockCity> usa = WorldClockCityCatalog.search("USA", Collections.emptyList());
        assertTrue(usa.stream().anyMatch(city -> city.id.equals("new_york")));
        List<WorldClockCity> selected = Collections.singletonList(WorldClockCityCatalog.find("new_york"));
        assertFalse(WorldClockCityCatalog.search("United States", selected).stream()
                .anyMatch(city -> city.id.equals("new_york")));
        assertTrue(WorldClockCityCatalog.search("Tokyo", Collections.emptyList()).stream()
                .anyMatch(city -> city.id.equals("tokyo")));
    }

    @Test public void citySelectionPersistsOrderAndRejectsDuplicates() {
        List<WorldClockCity> defaults = WorldClockCitySelection.restore(null, false);
        assertEquals(WorldClockCityCatalog.defaultIds().get(0), defaults.get(0).id);
        assertEquals(WorldClockCityCatalog.defaultIds().get(7), defaults.get(7).id);
        WorldClockCity newCity = WorldClockCityCatalog.find("berlin");
        assertTrue(WorldClockCitySelection.add(defaults, newCity));
        assertFalse(WorldClockCitySelection.add(defaults, newCity));
        String saved = WorldClockCitySelection.encode(defaults);
        List<WorldClockCity> restored = WorldClockCitySelection.restore(saved, true);
        assertEquals(defaults.size(), restored.size());
        for (int i = 0; i < defaults.size(); i++) assertEquals(defaults.get(i).id, restored.get(i).id);
        assertTrue(WorldClockCitySelection.remove(restored, "new_delhi"));
        assertFalse(WorldClockCitySelection.remove(restored, "not_a_city"));
        assertTrue(WorldClockCitySelection.restore("", true).isEmpty());
    }

    @Test public void timeRefreshesEverySecondAndChangesDateAtCityMidnight() {
        long beforeMidnight = Instant.parse("2026-01-01T14:59:59Z").toEpochMilli();
        WorldClockTime.Display before = WorldClockTime.format("Asia/Tokyo", "UTC", beforeMidnight,
                true, Locale.US, true);
        WorldClockTime.Display after = WorldClockTime.format("Asia/Tokyo", "UTC", beforeMidnight + 1000,
                true, Locale.US, true);
        assertEquals("23:59:59", before.time);
        assertEquals("Thu, 1 Jan 2026", before.date);
        assertEquals("00:00:00", after.time);
        assertEquals("Fri, 2 Jan 2026", after.date);
        assertEquals("9 hours ahead", after.difference);
    }

    @Test public void timeDifferenceAndAbbreviationFollowDaylightSavingChanges() {
        long beforeSwitch = Instant.parse("2026-03-08T06:59:00Z").toEpochMilli();
        long afterSwitch = Instant.parse("2026-03-08T07:30:00Z").toEpochMilli();
        WorldClockTime.Display before = WorldClockTime.format("America/New_York", "Europe/London",
                beforeSwitch, true, Locale.US, true);
        WorldClockTime.Display after = WorldClockTime.format("America/New_York", "Europe/London",
                afterSwitch, true, Locale.US, true);
        assertEquals("01:59:00", before.time);
        assertEquals("EST", before.abbreviation);
        assertEquals("5 hours behind", before.difference);
        assertEquals("03:30:00", after.time);
        assertEquals("EDT", after.abbreviation);
        assertEquals("4 hours behind", after.difference);
    }

    @Test public void legacyTimeZoneFallbackAlsoUsesDaylightSavingRules() {
        long afterSwitch = Instant.parse("2026-03-08T07:30:00Z").toEpochMilli();
        WorldClockTime.Display after = WorldClockTime.format("America/New_York", "Europe/London",
                afterSwitch, true, Locale.US, false);
        assertEquals("03:30:00", after.time);
        assertEquals("EDT", after.abbreviation);
        assertEquals("4 hours behind", after.difference);
    }
}
