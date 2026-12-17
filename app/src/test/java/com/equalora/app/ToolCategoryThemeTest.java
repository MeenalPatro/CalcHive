package com.equalora.app;

import org.junit.Test;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static org.junit.Assert.assertEquals;

public class ToolCategoryThemeTest {
    @Test
    public void everyStableCategoryHasItsOwnSurfaceIconSurfaceAndAccent() {
        List<String> categories = ToolCatalog.categories();
        int[] surfaces = {
                R.color.tool_basic_surface,
                R.color.tool_education_surface,
                R.color.tool_health_surface,
                R.color.tool_finance_surface,
                R.color.tool_units_surface,
                R.color.tool_date_surface,
                R.color.tool_utilities_surface,
                R.color.tool_shared_surface
        };
        int[] iconSurfaces = {
                R.color.tool_basic_icon_surface,
                R.color.tool_education_icon_surface,
                R.color.tool_health_icon_surface,
                R.color.tool_finance_icon_surface,
                R.color.tool_units_icon_surface,
                R.color.tool_date_icon_surface,
                R.color.tool_utilities_icon_surface,
                R.color.tool_shared_icon_surface
        };
        int[] accents = {
                R.color.tool_basic_accent,
                R.color.tool_education_accent,
                R.color.tool_health_accent,
                R.color.tool_finance_accent,
                R.color.tool_units_accent,
                R.color.tool_date_accent,
                R.color.tool_utilities_accent,
                R.color.tool_shared_accent
        };

        assertEquals(surfaces.length, categories.size());
        Set<Integer> uniqueSurfaces = new HashSet<>();
        Set<Integer> uniqueIconSurfaces = new HashSet<>();
        Set<Integer> uniqueAccents = new HashSet<>();
        for (int i = 0; i < categories.size(); i++) {
            String category = categories.get(i);
            assertEquals(category, surfaces[i], ToolCategoryTheme.surfaceRes(category));
            assertEquals(category, iconSurfaces[i], ToolCategoryTheme.iconSurfaceRes(category));
            assertEquals(category, accents[i], ToolCategoryTheme.accentRes(category));
            uniqueSurfaces.add(ToolCategoryTheme.surfaceRes(category));
            uniqueIconSurfaces.add(ToolCategoryTheme.iconSurfaceRes(category));
            uniqueAccents.add(ToolCategoryTheme.accentRes(category));
        }
        assertEquals(8, uniqueSurfaces.size());
        assertEquals(8, uniqueIconSurfaces.size());
        assertEquals(8, uniqueAccents.size());
    }
}
