package com.equalora.app;

import org.junit.Test;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import static org.junit.Assert.*;

public class SearchFilteringTest {
    private List<String> ids(List<ToolCatalog.Tool> tools) {
        return tools.stream().map(tool -> tool.id).collect(Collectors.toList());
    }

    private void assertEveryToolMatches(String query, List<ToolCatalog.Tool> tools) {
        assertFalse("non-empty query must not return every tool", tools.isEmpty());
        for (ToolCatalog.Tool tool : tools) {
            assertTrue(tool.name + " must genuinely match " + query,
                    ToolCatalog.matches(tool, query));
        }
    }

    @Test public void homeAndToolsUseStrictSubstringMatchingAndClearRestoresSource() {
        List<ToolCatalog.Tool> original = ToolCatalog.all();
        for (String query : Arrays.asList("k", "K", "C", "BI", "cal", "BMI", "no-such-tool")) {
            List<ToolCatalog.Tool> results = ToolCatalog.search(query);
            if ("no-such-tool".equals(query)) assertTrue(results.isEmpty());
            else assertEveryToolMatches(query, results);
        }
        assertEquals(ids(ToolCatalog.search("k")), ids(ToolCatalog.search("K")));
        assertEquals(Collections.singletonList("simple"), ids(ToolCatalog.search("Simple Calculator")));
        assertTrue(ToolCatalog.search("   ").isEmpty());
        assertEquals("clearing search returns the full source", original.size(), ToolCatalog.all().size());
        assertTrue(ToolCatalog.all().containsAll(original));
    }

    @Test public void favouritesSearchCannotEscapeSavedFavouriteSource() {
        Set<String> favourites = new HashSet<>(Collections.singletonList("bmi"));
        assertEquals(Collections.singletonList("bmi"), ids(ToolCatalog.searchFavourites(favourites, "BMI", "All")));
        assertTrue(ToolCatalog.searchFavourites(favourites, "k", "All").isEmpty());
        assertTrue(ToolCatalog.searchFavourites(favourites, "BMI", "Finance").isEmpty());
        assertEquals(Collections.singletonList("bmi"), ids(ToolCatalog.searchFavourites(favourites, "", "All")));
    }

    @Test public void moreSearchMatchesCategoryFieldsOnly() {
        assertTrue(ToolCatalog.matchesCategory("Finance & Money", "fin"));
        assertFalse("member tool names must not qualify an unrelated category",
                ToolCatalog.matchesCategory("Finance & Money", "cal"));
        assertFalse(ToolCatalog.matchesCategory("Finance & Money", "k"));
        assertFalse(ToolCatalog.matchesCategory("Finance & Money", "no-match"));
    }

    @Test public void historySearchChecksOnlyFieldsFromThatRecord() {
        assertTrue(LocalStore.matchesHistoryText("Simple Calculator", "Basic & Scientific",
                "", "125 × 8 + 45", "1,045", "cal"));
        assertTrue(LocalStore.matchesHistoryText("BMI Calculator", "Health & Fitness",
                "", "weight 65 kg", "23.9", "K"));
        assertFalse(LocalStore.matchesHistoryText("Simple Calculator", "Basic & Scientific",
                "", "125 × 8 + 45", "1,045", "K"));
        assertTrue(LocalStore.matchesHistoryText("", "", "a+b", "", "", "A+B"));
        assertTrue(LocalStore.matchesHistoryText("Simple Calculator", "Basic & Scientific",
                "", "", "", "  "));
    }

    @Test public void individualCategorySearchMatchesToolNameOnlyCaseInsensitively() {
        List<ToolCatalog.Tool> healthTools = ToolCatalog.category("Health & Fitness");
        assertFalse(healthTools.isEmpty());

        // 'calorie' should only match tools whose actual name contains 'calorie'
        List<ToolCatalog.Tool> calorieMatches = healthTools.stream()
                .filter(tool -> ToolCatalog.matchesCategoryTool(tool, "calorie"))
                .collect(Collectors.toList());
        assertEquals(Collections.singletonList("calorie_burn_gain"), ids(calorieMatches));

        // Case insensitivity: 'CALORIE' and 'Calorie' match the same tool
        assertEquals(ids(calorieMatches), ids(healthTools.stream()
                .filter(tool -> ToolCatalog.matchesCategoryTool(tool, "CALORIE"))
                .collect(Collectors.toList())));
        assertEquals(ids(calorieMatches), ids(healthTools.stream()
                .filter(tool -> ToolCatalog.matchesCategoryTool(tool, "Calorie"))
                .collect(Collectors.toList())));

        // 'body' should match only 'body_fat' and not unrelated tools
        List<ToolCatalog.Tool> bodyMatches = healthTools.stream()
                .filter(tool -> ToolCatalog.matchesCategoryTool(tool, "body"))
                .collect(Collectors.toList());
        assertEquals(Collections.singletonList("body_fat"), ids(bodyMatches));

        // Unrelated search terms or keywords like 'fitness' must NOT match tools whose names lack that word
        List<ToolCatalog.Tool> nonNameMatches = healthTools.stream()
                .filter(tool -> ToolCatalog.matchesCategoryTool(tool, "unknown-term"))
                .collect(Collectors.toList());
        assertTrue("No tools found for unmatched term", nonNameMatches.isEmpty());

        // For every category, verify matching against tool name is strict
        for (String cat : ToolCatalog.categories()) {
            List<ToolCatalog.Tool> catTools = ToolCatalog.category(cat);
            for (ToolCatalog.Tool tool : catTools) {
                assertTrue(ToolCatalog.matchesCategoryTool(tool, tool.name));
                assertTrue(ToolCatalog.matchesCategoryTool(tool, tool.name.toLowerCase()));
                assertTrue(ToolCatalog.matchesCategoryTool(tool, tool.name.toUpperCase()));
            }
        }
    }
}
