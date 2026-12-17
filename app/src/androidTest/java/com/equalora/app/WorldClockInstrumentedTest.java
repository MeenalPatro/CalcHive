package com.equalora.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.action.ViewActions;
import androidx.test.espresso.assertion.ViewAssertions;
import androidx.test.espresso.matcher.ViewMatchers;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class WorldClockInstrumentedTest {
    private static final String WORLD_CLOCK_ROW = "World Clock, Date & Time, open";

    @Test public void directoryAndCategoryRoutesOpenWorldClockAndBackReturnsToCaller() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(
                new Intent(context, MainActivity.class))) {
            scenario.onActivity(activity -> {
                activity.showTab("Tools");
                View directory = findDescription(activity.findViewById(android.R.id.content), "Open tool directory");
                assertNotNull(directory);
                directory.performClick();
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(ViewMatchers.withContentDescription(WORLD_CLOCK_ROW))
                    .perform(ViewActions.scrollTo(), ViewActions.click());
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(ViewMatchers.withContentDescription("World Clock"))
                    .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
            Espresso.pressBack();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(ViewMatchers.withContentDescription(WORLD_CLOCK_ROW))
                    .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
            Espresso.pressBack();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        }

        String categoryCard = "Date & Time, " + ToolCatalog.category("Date & Time").size() + " tools, open";
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(
                new Intent(context, MainActivity.class))) {
            scenario.onActivity(activity -> {
                activity.showTab("Tools");
                View category = findDescription(activity.findViewById(android.R.id.content), categoryCard);
                assertNotNull(category);
                category.performClick();
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(ViewMatchers.withContentDescription(WORLD_CLOCK_ROW))
                    .perform(ViewActions.scrollTo(), ViewActions.click());
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(ViewMatchers.withContentDescription("World Clock"))
                    .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
            Espresso.pressBack();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(ViewMatchers.withContentDescription(WORLD_CLOCK_ROW))
                    .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
        }
    }

    @Test public void citiesCanBeAddedRemovedRestoredAndKeptAcrossThemeChanges() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences preferences = context.getSharedPreferences("calchive_world_clock_v1", Context.MODE_PRIVATE);
        boolean hadCityList = preferences.contains("city_ids");
        String oldCityList = preferences.getString("city_ids", null);
        String oldTheme = LocalStore.theme(context);
        preferences.edit().remove("city_ids").commit();
        LocalStore.theme(context, "Light");
        try (ActivityScenario<WorldClockActivity> scenario = ActivityScenario.launch(
                new Intent(context, WorldClockActivity.class))) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                for (String city : new String[]{"New Delhi", "London", "New York", "Tokyo", "Dubai", "Sydney", "Paris", "Singapore"}) {
                    assertNotNull("default city " + city, findText(root, city));
                }
                assertNotNull(findDescription(root, "Add a city to World Clock"));
                assertNotNull(findDescription(root, "Remove New Delhi"));
                findDescription(root, "Remove New Delhi").performClick();
                assertNull(findText(root, "New Delhi"));
            });

            Espresso.onView(ViewMatchers.withContentDescription("Add a city to World Clock"))
                    .perform(ViewActions.click());
            Espresso.onView(ViewMatchers.withHint("Search by city or country"))
                    .perform(ViewActions.typeText("Berlin"));
            Espresso.onView(ViewMatchers.withContentDescription("Add Berlin, Germany"))
                    .perform(ViewActions.click());
            Espresso.onView(ViewMatchers.withText("Berlin"))
                    .perform(ViewActions.scrollTo())
                    .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));

            Espresso.onView(ViewMatchers.withContentDescription("Add a city to World Clock"))
                    .perform(ViewActions.scrollTo(), ViewActions.click());
            Espresso.onView(ViewMatchers.withHint("Search by city or country"))
                    .perform(ViewActions.typeText("Berlin"));
            Espresso.onView(ViewMatchers.withContentDescription("Add Berlin, Germany"))
                    .check(ViewAssertions.doesNotExist());
            Espresso.pressBack();

            scenario.recreate();
            Espresso.onView(ViewMatchers.withText("Berlin"))
                    .perform(ViewActions.scrollTo())
                    .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
            Espresso.onView(ViewMatchers.withText("New Delhi"))
                    .check(ViewAssertions.doesNotExist());

            scenario.onActivity(activity -> activity.findViewById(R.id.header_theme_pill).performClick());
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(ViewMatchers.withText("Berlin"))
                    .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));
            scenario.onActivity(activity -> activity.findViewById(R.id.header_theme_pill).performClick());
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(ViewMatchers.withText("Berlin"))
                    .check(ViewAssertions.matches(ViewMatchers.isDisplayed()));

            scenario.onActivity(activity -> {
                View removeBerlin = findDescription(activity.findViewById(android.R.id.content), "Remove Berlin");
                assertNotNull(removeBerlin);
                removeBerlin.performClick();
                assertNull(findText(activity.findViewById(android.R.id.content), "Berlin"));
            });
        } finally {
            SharedPreferences.Editor restore = preferences.edit().remove("city_ids");
            if (hadCityList) restore.putString("city_ids", oldCityList == null ? "" : oldCityList);
            restore.commit();
            LocalStore.theme(context, oldTheme);
        }
    }

    private static View findDescription(View view, String description) {
        if (description.equals(view.getContentDescription())) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View match = findDescription(group.getChildAt(i), description);
                if (match != null) return match;
            }
        }
        return null;
    }

    private static TextView findText(View view, String text) {
        if (view instanceof TextView && text.contentEquals(((TextView) view).getText())) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView match = findText(group.getChildAt(i), text);
                if (match != null) return match;
            }
        }
        return null;
    }
}
