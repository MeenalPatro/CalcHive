package com.equalora.app;

import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ScrollView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class ToolCategoryColorsInstrumentedTest {
    @Test
    public void categoryColorsStayDistinctAndReadableInLightAndDarkThemes() {
        Context base = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertPaletteContrast(configuredContext(base, Configuration.UI_MODE_NIGHT_NO));
        assertPaletteContrast(configuredContext(base, Configuration.UI_MODE_NIGHT_YES));
    }

    @Test
    public void toolCardsStayWhiteWhileCategoryIconsRetainTheirColors() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Intent intent = new Intent(context, ToolListActivity.class);
        try (ActivityScenario<ToolListActivity> scenario = ActivityScenario.launch(intent)) {
            final ScrollView[] scrollRef = new ScrollView[1];
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                List<CategoryModel> models = new ArrayList<>();
                int toolCardSurface = activity.getResources().getColor(R.color.cardSurface);
                for (String category : ToolCatalog.categories()) {
                    List<ToolCatalog.Tool> tools = ToolCatalog.category(category);
                    assertTrue("each category should have at least one tool", !tools.isEmpty());
                    models.add(new CategoryModel(category, tools.size() + " tools", ToolIcons.drawable("", category), ToolCategoryTheme.surfaceRes(category)));
                    for (ToolCatalog.Tool tool : tools) {
                        View card = findByDescription(root, tool.name + ", " + category + ", open");
                        assertNotNull("missing tool card for " + tool.name, card);
                        assertEquals("tool cards should use the shared theme surface for " + tool.name,
                                toolCardSurface, drawableColor(card));
                        ImageView toolIcon = (ImageView) ((ViewGroup) card).getChildAt(0);
                        assertNotNull("tool icon tint for " + tool.name, toolIcon.getImageTintList());
                        assertEquals("tool icon should use its category accent for " + tool.name,
                                ToolCategoryTheme.accent(activity, category), toolIcon.getImageTintList().getDefaultColor());
                    }
                }
                RecyclerView recycler = new RecyclerView(activity);
                recycler.setLayoutManager(new LinearLayoutManager(activity));
                CategoryAdapter adapter = new CategoryAdapter(activity, models);
                CategoryAdapter.ViewHolder reused = adapter.onCreateViewHolder(recycler, 0);
                for (int i = 0; i < models.size(); i++) {
                    adapter.onBindViewHolder(reused, i);
                    String category = models.get(i).title;
                    assertEquals("reused category card background", ToolCategoryTheme.surface(activity, category), reused.itemView.getBackgroundTintList().getDefaultColor());
                    assertEquals("reused category icon tile", ToolCategoryTheme.iconSurface(activity, category), reused.bgIconLayout.getBackgroundTintList().getDefaultColor());
                }

                EditText search = findEditText(root);
                ScrollView scroll = findScrollView(root);
                assertNotNull("All Tools search field", search);
                assertNotNull("All Tools scroll container", scroll);
                search.setText("BMI");
                assertEquals(1, countToolCards(root));
                View bmi = findByDescription(root, "BMI Calculator, Health & Fitness, open");
                assertNotNull(bmi);
                assertEquals(toolCardSurface, drawableColor(bmi));
                search.setText("date of birth");
                assertEquals(1, countToolCards(root));
                View age = findByDescription(root, "Age Calculator, Date & Time, open");
                assertNotNull(age);
                assertEquals(toolCardSurface, drawableColor(age));
                search.setText("");
                scrollRef[0] = scroll;
            });

            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.onActivity(activity -> {
                ScrollView scroll = scrollRef[0];
                assertNotNull(scroll);
                View catalogue = scroll.getChildAt(0);
                assertTrue("the full catalogue should be taller than its viewport", catalogue.getHeight() > scroll.getHeight());
                scroll.scrollTo(0, catalogue.getHeight());
                assertTrue("the full catalogue should scroll", scroll.getScrollY() > 0);
                View shared = findByDescription(activity.findViewById(android.R.id.content), "Split Expenses, Shared Expenses, open");
                assertNotNull("Shared Expenses should remain present after scrolling", shared);
                assertEquals(activity.getResources().getColor(R.color.cardSurface), drawableColor(shared));
            });
        }
    }

    private static int drawableColor(View view) {
        assertTrue(view.getBackground() instanceof GradientDrawable);
        return ((GradientDrawable) view.getBackground()).getColor().getDefaultColor();
    }

    private static Context configuredContext(Context base, int nightMode) {
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.uiMode = (config.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | nightMode;
        return base.createConfigurationContext(config);
    }

    private static void assertPaletteContrast(Context context) {
        Set<Integer> unique = new HashSet<>();
        int text = context.getResources().getColor(R.color.textDark);
        for (String category : ToolCatalog.categories()) {
            int surface = ToolCategoryTheme.surface(context, category);
            int accent = ToolCategoryTheme.accent(context, category);
            assertTrue(category + " surface should be distinct", unique.add(surface));
            assertTrue(category + " title contrast", contrast(text, surface) >= 4.5);
            assertTrue(category + " icon/accent contrast", contrast(accent, surface) >= 4.5);
        }
        assertEquals(8, unique.size());
        boolean dark = (context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                == Configuration.UI_MODE_NIGHT_YES;
        assertEquals(dark ? Color.parseColor("#1F2937") : Color.parseColor("#F3F4F6"),
                ToolCategoryTheme.surface(context, "Utilities & Technology"));
        assertEquals(dark ? Color.parseColor("#374151") : Color.parseColor("#E5E7EB"),
                ToolCategoryTheme.iconSurface(context, "Utilities & Technology"));
        assertEquals(dark ? Color.parseColor("#D1D5DB") : Color.parseColor("#4B5563"),
                ToolCategoryTheme.accent(context, "Utilities & Technology"));
    }

    private static double contrast(int foreground, int background) {
        double first = luminance(foreground);
        double second = luminance(background);
        double lighter = Math.max(first, second);
        double darker = Math.min(first, second);
        return (lighter + 0.05) / (darker + 0.05);
    }

    private static double luminance(int color) {
        double red = linear(Color.red(color) / 255.0);
        double green = linear(Color.green(color) / 255.0);
        double blue = linear(Color.blue(color) / 255.0);
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue;
    }

    private static double linear(double component) {
        return component <= 0.04045 ? component / 12.92 : Math.pow((component + 0.055) / 1.055, 2.4);
    }

    private static View findByDescription(View view, String description) {
        if (description.contentEquals(view.getContentDescription() == null ? "" : view.getContentDescription())) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findByDescription(group.getChildAt(i), description);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static EditText findEditText(View view) {
        if (view instanceof EditText) return (EditText) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                EditText found = findEditText(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static ScrollView findScrollView(View view) {
        if (view instanceof ScrollView) return (ScrollView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                ScrollView found = findScrollView(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static int countToolCards(View view) {
        int count = 0;
        CharSequence description = view.getContentDescription();
        if (description != null && description.toString().endsWith(", open")) count++;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) count += countToolCards(group.getChildAt(i));
        }
        return count;
    }
}
