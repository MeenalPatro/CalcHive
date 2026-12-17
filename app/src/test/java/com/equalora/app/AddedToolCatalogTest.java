package com.equalora.app;

import org.junit.Test;
import java.util.LinkedHashMap;
import java.util.Map;
import static org.junit.Assert.*;

public class AddedToolCatalogTest {
    @Test public void newToolsAreRegisteredInTheirRequestedCategories() {
        Map<String, String> expected = new LinkedHashMap<>();
        expected.put("age_difference", "Date & Time");
        expected.put("working_days", "Date & Time");
        expected.put("grade", "Education & Mathematics");
        expected.put("radix_converter", "Utilities & Technology");
        expected.put("ascii", "Utilities & Technology");
        expected.put("base64", "Utilities & Technology");
        expected.put("body_fat", "Health & Fitness");
        expected.put("menstrual_cycle", "Health & Fitness");
        for (Map.Entry<String, String> entry : expected.entrySet()) {
            ToolCatalog.Tool tool = ToolCatalog.find(entry.getKey());
            assertEquals(entry.getKey(), tool.id);
            assertEquals(entry.getValue(), tool.category);
            assertTrue(ToolCatalog.category(entry.getValue()).stream().anyMatch(item -> item.id.equals(entry.getKey())));
            assertTrue(ToolCatalog.search(tool.name).stream().anyMatch(item -> item.id.equals(entry.getKey())));
            assertTrue(ToolCatalog.isAvailable(entry.getKey()));
        }
    }

    @Test public void newConvertersParticipateInExistingConverterFilter() {
        for (String id : new String[]{"radix_converter", "ascii", "base64"}) {
            ToolCatalog.Tool tool = ToolCatalog.find(id);
            assertTrue(ToolCatalog.isConverter(id));
            assertTrue(ToolCatalog.matchesFilter(id, tool.category, "Converters"));
        }
    }

    @Test public void requestedToolMovesAndPredictorNameAreRegisteredOnce() {
        assertEquals("Shared Expenses", ToolCatalog.find("tip_split").category);
        assertEquals("Unit & Everyday Converters", ToolCatalog.find("time").category);
        assertEquals("Menstrual Cycle Predictor", ToolCatalog.find("menstrual_cycle").name);
        for (String id : new String[]{"tip_split", "time", "menstrual_cycle"}) {
            long occurrences = ToolCatalog.all().stream().filter(tool -> tool.id.equals(id)).count();
            assertEquals(id, 1L, occurrences);
            assertTrue(ToolCatalog.category(ToolCatalog.find(id).category).stream()
                    .anyMatch(tool -> tool.id.equals(id)));
        }
    }
}
