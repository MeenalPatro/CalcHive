package com.equalora.app;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.espresso.matcher.RootMatchers;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class ToolNavigationInstrumentedTest {
    private static final String CATEGORY = "Basic & Scientific";

    @Test public void directDirectoryToolsReturnToDirectoryWithDeviceAndInAppBack() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(
                new Intent(context, MainActivity.class))) {
            scenario.onActivity(activity -> {
                activity.showTab("Tools");
                findDescription(activity.findViewById(android.R.id.content), "Open tool directory").performClick();
            });
            String scientific = toolRow("scientific");
            Espresso.onView(withContentDescription(scientific)).perform(androidx.test.espresso.action.ViewActions.click());
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.pressBack();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(withContentDescription(scientific)).check(matches(isDisplayed()));

            String simple = toolRow("simple");
            Espresso.onView(withContentDescription(simple)).perform(androidx.test.espresso.action.ViewActions.click());
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(withContentDescription("Back")).perform(androidx.test.espresso.action.ViewActions.click());
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(withContentDescription(simple)).check(matches(isDisplayed()));
        }
    }

    @Test public void categoryToolsReturnToTheirCategoryAndCategoryBackReturnsToDirectory() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String categoryCard = CATEGORY + ", " + ToolCatalog.category(CATEGORY).size() + " tools, open";
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(
                new Intent(context, MainActivity.class))) {
            scenario.onActivity(activity -> {
                activity.showTab("Tools");
                findDescription(activity.findViewById(android.R.id.content), categoryCard).performClick();
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();

            String scientific = toolRow("scientific");
            Espresso.onView(withContentDescription(scientific)).perform(androidx.test.espresso.action.ViewActions.click());
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(withContentDescription("Back")).perform(androidx.test.espresso.action.ViewActions.click());
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(withContentDescription(scientific)).check(matches(isDisplayed()));

            String simple = toolRow("simple");
            Espresso.onView(withContentDescription(simple)).perform(androidx.test.espresso.action.ViewActions.click());
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.pressBack();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(withContentDescription(simple)).check(matches(isDisplayed()));

            Espresso.pressBack();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(withContentDescription(categoryCard)).check(matches(isDisplayed()));
        }
    }

    @Test public void mainTabsFollowBackStackAndKeepHomeSearchWhenReturningFromATool() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(
                new Intent(context, MainActivity.class))) {
            scenario.onActivity(activity -> {
                ((android.widget.EditText) activity.findViewById(R.id.home_search)).setText("Scientific");
                View result = findClickableText(activity.findViewById(R.id.home_search_results), "Scientific Calculator");
                assertNotNull(result);
                result.performClick();
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.pressBack();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.onActivity(activity -> assertEquals("Scientific",
                    ((android.widget.EditText) activity.findViewById(R.id.home_search)).getText().toString()));

            scenario.onActivity(activity -> { activity.showTab("Tools"); activity.showTab("History"); });
            Espresso.pressBack();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(withContentDescription("Open tool directory")).check(matches(isDisplayed()));
            Espresso.pressBack();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.onActivity(activity -> assertTrue(activity.findViewById(R.id.home_search).isShown()));
        }
    }

    @Test public void historyOpenedFromAToolReturnsToThatTool() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(
                new Intent(context, MainActivity.class))) {
            scenario.onActivity(activity -> activity.startActivity(
                    new Intent(activity, ToolActivity.class).putExtra("tool_id", "simple")));
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(withContentDescription("Open calculation history"))
                    .perform(androidx.test.espresso.action.ViewActions.click());
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.pressBack();
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            Espresso.onView(withContentDescription("Simple Calculator")).check(matches(isDisplayed()));
        }
    }

    private static String toolRow(String id) {
        ToolCatalog.Tool tool = ToolCatalog.find(id);
        return tool.name + ", " + tool.category + ", open";
    }

    private static View findDescription(View view, String expected) {
        CharSequence description = view.getContentDescription();
        if (description != null && expected.contentEquals(description)) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findDescription(group.getChildAt(i), expected);
                if (found != null) return found;
            }
        }
        throw new AssertionError("Missing content description: " + expected);
    }

    private static View findClickableText(View view, String expected) {
        if (view instanceof android.widget.TextView
                && expected.contentEquals(((android.widget.TextView) view).getText())) {
            View current = view;
            while (!current.isClickable() && current.getParent() instanceof View) {
                current = (View) current.getParent();
            }
            return current.isClickable() ? current : null;
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findClickableText(group.getChildAt(i), expected);
                if (found != null) return found;
            }
        }
        return null;
    }
}
