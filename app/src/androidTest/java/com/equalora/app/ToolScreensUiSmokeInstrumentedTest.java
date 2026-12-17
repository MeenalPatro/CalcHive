package com.equalora.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.EditText;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Launch smoke coverage for every catalogue page in both saved themes. */
@RunWith(AndroidJUnit4.class)
public class ToolScreensUiSmokeInstrumentedTest {
    @Test public void longAndShortCalculatorInputsRemainAccessible() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Intent currency = new Intent(context, ToolActivity.class).putExtra("tool_id", "currency");
        String longNumber = "12345678901234567890123456789012345678901234567890123456789012345678901234567890";
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(currency)) {
            scenario.onActivity(activity -> {
                List<EditText> fields = new ArrayList<>();
                collectInputs(activity.findViewById(android.R.id.content), fields);
                assertTrue("currency converter has editable values", fields.size() >= 2);
                for (EditText field : fields) {
                    field.setText("12.5");
                    assertEquals("listed currency fields remain left-aligned while typing", Gravity.START,
                            field.getGravity() & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK);
                    field.setText(longNumber);
                    assertEquals("long numeric input is preserved", longNumber, field.getText().toString());
                    assertEquals("long single-line values align from the visible start", Gravity.START,
                            field.getGravity() & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK);
                    assertEquals("input text stays vertically centered", Gravity.CENTER_VERTICAL,
                            field.getGravity() & Gravity.VERTICAL_GRAVITY_MASK);
                }
            });
        }

        Intent base64 = new Intent(context, ToolActivity.class).putExtra("tool_id", "base64");
        StringBuilder longText = new StringBuilder();
        for (int i = 0; i < 30; i++) longText.append("Long CalcHive converter input with numbers 12345 and symbols +% ");
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(base64)) {
            scenario.onActivity(activity -> {
                List<EditText> fields = new ArrayList<>();
                collectInputs(activity.findViewById(android.R.id.content), fields);
                assertFalse("Base64 text input remains multiline", fields.get(0).isSingleLine());
                assertTrue("Base64 multiline textbox spans full card width",
                        fields.get(0).getWidth() >= Math.round(200 * activity.getResources().getDisplayMetrics().density));
                fields.get(0).setText(longText.toString());
                assertEquals("long multiline input is preserved", longText.toString(), fields.get(0).getText().toString());
            });
        }

        Intent bodyFat = new Intent(context, ToolActivity.class).putExtra("tool_id", "body_fat");
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(bodyFat)) {
            scenario.onActivity(activity -> {
                List<EditText> fields = new ArrayList<>();
                collectInputs(activity.findViewById(android.R.id.content), fields);
                assertTrue("Body fat has measurement inputs", fields.size() >= 6);
                for (EditText field : fields) {
                    if (!field.isShown()) continue;
                    assertTrue("measurement field is measured and can scroll long single-line values",
                            field.getWidth() > 0 && field.isSingleLine());
                    field.setText(longNumber);
                    assertEquals("long single-line value aligns from visible start", Gravity.START,
                            field.getGravity() & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK);
                    field.setText("12");
                    assertEquals("listed body-fat fields stay left-aligned while typing", Gravity.START,
                            field.getGravity() & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK);
                }
            });
        }

        Intent statistics = new Intent(context, ToolActivity.class).putExtra("tool_id", "statistics");
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(statistics)) {
            scenario.onActivity(activity -> {
                List<EditText> fields = new ArrayList<>();
                collectInputs(activity.findViewById(android.R.id.content), fields);
                assertEquals(1, fields.size());
                assertFalse("Statistics input stays multiline", fields.get(0).isSingleLine());
                assertTrue("Statistics input spans full card width",
                        fields.get(0).getWidth() >= Math.round(200 * activity.getResources().getDisplayMetrics().density));
            });
        }
    }

    @Test public void simpleAndScientificExpressionsAreRightAlignedAndWrapWhenLong() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String previousTheme = LocalStore.theme(context);
        StringBuilder longExpression = new StringBuilder();
        for (int i = 0; i < 80; i++) longExpression.append("1+");
        longExpression.append('1');
        try {
            for (String theme : new String[]{"Light", "Dark"}) {
                LocalStore.theme(context, theme);
                for (String toolId : new String[]{"simple", "scientific"}) {
                    Intent intent = new Intent(context, ToolActivity.class).putExtra("tool_id", toolId);
                    try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(intent)) {
                        scenario.onActivity(activity -> {
                            EditText expression = findInputByDescription(
                                    activity.findViewById(android.R.id.content), "Calculation expression");
                            assertNotNull(toolId + " expression display", expression);
                            assertFalse(toolId + " expression wraps across the display", expression.isSingleLine());
                            assertEquals(toolId + " expression aligns right", Gravity.END,
                                    expression.getGravity() & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK);
                            assertEquals(toolId + " expression starts at the top when it wraps", Gravity.TOP,
                                    expression.getGravity() & Gravity.VERTICAL_GRAVITY_MASK);
                            assertEquals(toolId + " expression text size", 18f,
                                    expression.getTextSize() / expression.getResources().getDisplayMetrics().scaledDensity, 0.1f);
                            expression.setText(longExpression.toString());
                            assertEquals(toolId + " long expression remains intact", longExpression.toString(),
                                    expression.getText().toString());
                            assertTrue(toolId + " long expression uses multiple visible lines", expression.getLineCount() > 1);
                            assertEquals(toolId + " long expression remains right aligned", Gravity.END,
                                    expression.getGravity() & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK);
                        });
                    }
                }
            }
        } finally {
            LocalStore.theme(context, previousTheme);
            AppCompatDelegate.setDefaultNightMode("Dark".equals(previousTheme)
                    ? AppCompatDelegate.MODE_NIGHT_YES
                    : "Auto".equals(previousTheme) ? AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    : AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    @Test public void allToolsSearchRouteKeepsHeadingAndRemovesSummaryText() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Intent intent = new Intent(context, ToolListActivity.class).putExtra("query", "");
        try (ActivityScenario<ToolListActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                assertEquals("All Tools heading remains", 1, countExactText(root, "All Tools"));
                assertFalse("the extra count/description line is removed",
                        findTextContaining(root, "calculators & converters") != null);
                List<EditText> inputs = new ArrayList<>();
                collectInputs(root, inputs);
                assertFalse("All Tools keeps its search box", inputs.isEmpty());
                assertEquals("Search calculators and converters...", inputs.get(0).getHint().toString());
            });
        }
    }

    @Test public void everyToolPageOpensInLightMode() {
        assertEveryToolPageOpensInTheme("Light");
    }

    @Test public void everyToolPageOpensInDarkMode() {
        assertEveryToolPageOpensInTheme("Dark");
    }

    @Test public void systemBackReturnsFromToolToPreviousActivity() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(new Intent(context, MainActivity.class))) {
            scenario.onActivity(activity -> activity.startActivity(
                    new Intent(activity, ToolActivity.class).putExtra("tool_id", "simple")));
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(android.view.KeyEvent.KEYCODE_BACK);
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            assertEquals("Back returns to the previous Home activity", androidx.lifecycle.Lifecycle.State.RESUMED,
                    scenario.getState());
        }
    }

    @Test public void sharedExpenseLongTextInputsWrapInBothThemes() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String previousTheme = LocalStore.theme(context);
        StringBuilder longText = new StringBuilder();
        for (int i = 0; i < 24; i++) longText.append("Long participant and expense details ").append(i).append(", ");
        try {
            for (String theme : new String[]{"Light", "Dark"}) {
                LocalStore.theme(context, theme);
                try (ActivityScenario<SharedExpensesActivity> scenario = ActivityScenario.launch(
                        new Intent(context, SharedExpensesActivity.class))) {
                    scenario.onActivity(activity -> {
                        View root = activity.findViewById(android.R.id.content);
                        EditText participants = findInputByHint(root, "Separate names with commas");
                        EditText description = findInputByHint(root, "What was this expense for?");
                        assertNotNull("participant names use a multiline input", participants);
                        assertNotNull("expense description uses a multiline input", description);
                        for (EditText input : new EditText[]{participants, description}) {
                            assertFalse("long shared expense text should wrap", input.isSingleLine());
                            assertTrue("multiline shared expense input has usable width", input.getWidth() > 0);
                            input.setText(longText.toString());
                            assertEquals("shared expense text remains complete", longText.toString(),
                                    input.getText().toString());
                        }
                    });
                    InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                    scenario.onActivity(activity -> {
                        EditText participants = findInputByHint(activity.findViewById(android.R.id.content),
                                "Separate names with commas");
                        EditText description = findInputByHint(activity.findViewById(android.R.id.content),
                                "What was this expense for?");
                        assertTrue("participant text wraps onto multiple lines", participants.getLineCount() > 1);
                        assertTrue("description text wraps onto multiple lines", description.getLineCount() > 1);
                    });
                }
            }
        } finally {
            LocalStore.theme(context, previousTheme);
            AppCompatDelegate.setDefaultNightMode("Dark".equals(previousTheme)
                    ? AppCompatDelegate.MODE_NIGHT_YES
                    : "Auto".equals(previousTheme) ? AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    : AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    private void assertEveryToolPageOpensInTheme(String theme) {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String previousTheme = LocalStore.theme(context);
        try {
            LocalStore.theme(context, theme);
            for (ToolCatalog.Tool tool : ToolCatalog.all()) {
                android.util.Log.i("ToolScreensSweep", "Opening " + theme + " tool " + tool.id);
                Class<? extends Activity> destination = "shared_expenses".equals(tool.id)
                        ? SharedExpensesActivity.class : ToolActivity.class;
                Intent intent = new Intent(context, destination).putExtra("tool_id", tool.id);
                try (ActivityScenario<Activity> scenario = ActivityScenario.launch(intent)) {
                    scenario.onActivity(activity -> {
                        View root = activity.findViewById(android.R.id.content);
                        assertNotNull(tool.name + " page has a content root", root);
                        assertNull(tool.name + " page has no repeated tool introduction card",
                                findIntroduction(root, tool.name));
                        assertEquals(tool.name + " has one prominent title", 1,
                                countExactText(root, tool.name));
                        assertInputsVisibleAndAligned(root, tool.id, tool.name);
                    });
                }
            }
        } finally {
            LocalStore.theme(context, previousTheme);
            AppCompatDelegate.setDefaultNightMode("Dark".equals(previousTheme)
                    ? AppCompatDelegate.MODE_NIGHT_YES
                    : "Auto".equals(previousTheme) ? AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    : AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    @Test public void homeCustomizationPersistsUniqueSelectionsAndRestoresDefaults() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        java.util.List<String> previousTools = LocalStore.homeQuickAccess(context);
        java.util.List<String> previousCategories = LocalStore.homeCategories(context);
        try {
            java.util.List<String> selectedTools = Arrays.asList("bmi", "simple", "scientific", "age", "gst", "discount", "bmi", "missing");
            java.util.List<String> expectedTools = Arrays.asList("bmi", "simple", "scientific", "age", "gst", "discount");
            java.util.List<String> selectedCategories = Arrays.asList("Finance & Money", "Health & Fitness", "Date & Time",
                    "Education & Mathematics", "Utilities & Technology", "Shared Expenses", "Finance & Money", "missing");
            java.util.List<String> expectedCategories = Arrays.asList("Finance & Money", "Health & Fitness", "Date & Time",
                    "Education & Mathematics", "Utilities & Technology", "Shared Expenses");
            LocalStore.saveHomeQuickAccess(context, selectedTools);
            assertEquals(expectedTools, LocalStore.homeQuickAccess(context));
            LocalStore.saveHomeCategories(context, selectedCategories);
            assertEquals(expectedCategories, LocalStore.homeCategories(context));

            try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(new Intent(context, MainActivity.class))) {
                scenario.onActivity(activity -> {
                    androidx.recyclerview.widget.RecyclerView quick = activity.findViewById(R.id.rvQuickAccess);
                    androidx.recyclerview.widget.RecyclerView categories = activity.findViewById(R.id.rvExploreCategories);
                    assertEquals("all selected Quick Access tools are included", 6, quick.getAdapter().getItemCount());
                    assertEquals("all selected categories are included", 6, categories.getAdapter().getItemCount());
                    quick.scrollToPosition(quick.getAdapter().getItemCount() - 1);
                    ScrollView homeScroll = findAncestorScrollView(categories);
                    assertNotNull("Explore Categories remains inside a vertical home scroller", homeScroll);
                    homeScroll.fullScroll(View.FOCUS_DOWN);
                    for (int id : new int[]{R.id.home_quick_edit, R.id.home_quick_see_all,
                            R.id.home_categories_edit, R.id.home_categories_see_all}) {
                        View button = activity.findViewById(id);
                        assertTrue("Home section action is wired to a click handler",
                                button instanceof Button && button.isClickable() && button.hasOnClickListeners());
                    }
                });
                InstrumentationRegistry.getInstrumentation().waitForIdleSync();
                scenario.onActivity(activity -> {
                    androidx.recyclerview.widget.RecyclerView quick = activity.findViewById(R.id.rvQuickAccess);
                    androidx.recyclerview.widget.RecyclerView categories = activity.findViewById(R.id.rvExploreCategories);
                    assertNotNull("the last selected Quick Access tool can be scrolled into view",
                            quick.findViewHolderForAdapterPosition(quick.getAdapter().getItemCount() - 1));
                    assertNotNull("the last selected Explore category is rendered after scrolling",
                            categories.findViewHolderForAdapterPosition(categories.getAdapter().getItemCount() - 1));
                });

                scenario.onActivity(activity -> activity.findViewById(R.id.home_quick_see_all).performClick());
                scenario.onActivity(activity -> {
                    ViewGroup pages = activity.findViewById(R.id.main_page_container);
                    View visible = null;
                    for (int i = 0; i < pages.getChildCount(); i++) {
                        if (pages.getChildAt(i).getVisibility() == View.VISIBLE) visible = pages.getChildAt(i);
                    }
                    assertTrue("Quick Access See All opens the complete tools page", visible instanceof ToolListPage);
                    activity.showTab("Home");
                });

                scenario.onActivity(activity -> {
                    activity.findViewById(R.id.home_categories_see_all).performClick();
                    ViewGroup pages = activity.findViewById(R.id.main_page_container);
                    View visible = null;
                    for (int i = 0; i < pages.getChildCount(); i++) {
                        if (pages.getChildAt(i).getVisibility() == View.VISIBLE) visible = pages.getChildAt(i);
                    }
                    assertTrue("Explore Categories See All opens the complete category directory", visible instanceof ToolListPage);
                });
            }
            try (ActivityScenario<MainActivity> reopened = ActivityScenario.launch(new Intent(context, MainActivity.class))) {
                reopened.onActivity(activity -> {
                    assertEquals("Quick Access selections survive reopening the app", expectedTools,
                            LocalStore.homeQuickAccess(activity));
                    assertEquals("Explore category selections survive reopening the app", expectedCategories,
                            LocalStore.homeCategories(activity));
                    assertEquals("reopened home renders every saved tool", expectedTools.size(),
                            ((androidx.recyclerview.widget.RecyclerView) activity.findViewById(R.id.rvQuickAccess)).getAdapter().getItemCount());
                    assertEquals("reopened home renders every saved category", expectedCategories.size(),
                            ((androidx.recyclerview.widget.RecyclerView) activity.findViewById(R.id.rvExploreCategories)).getAdapter().getItemCount());
                });
            }
            LocalStore.restoreDefaultHomeQuickAccess(context);
            LocalStore.restoreDefaultHomeCategories(context);
            assertEquals(Arrays.asList("simple", "scientific", "percentage", "bmi", "age"), LocalStore.homeQuickAccess(context));
            assertEquals(Arrays.asList("Basic & Scientific", "Education & Mathematics", "Health & Fitness", "Date & Time"), LocalStore.homeCategories(context));
        } finally {
            LocalStore.saveHomeQuickAccess(context, previousTools);
            LocalStore.saveHomeCategories(context, previousCategories);
        }
    }

    private static ScrollView findAncestorScrollView(View view) {
        ViewParent parent = view.getParent();
        while (parent instanceof View) {
            if (parent instanceof ScrollView) return (ScrollView) parent;
            parent = parent.getParent();
        }
        return null;
    }

    private static void collectInputs(View view, List<EditText> fields) {
        if (view instanceof EditText) fields.add((EditText) view);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) collectInputs(group.getChildAt(i), fields);
        }
    }

    private static EditText findInputByDescription(View view, String description) {
        if (view instanceof EditText && description.contentEquals(view.getContentDescription())) return (EditText) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                EditText found = findInputByDescription(group.getChildAt(i), description);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static EditText findInputByHint(View view, String hint) {
        if (view instanceof EditText && hint.contentEquals(((EditText) view).getHint())) return (EditText) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                EditText found = findInputByHint(group.getChildAt(i), hint);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static View findIntroduction(View view, String name) {
        Object description = view.getContentDescription();
        if (description != null && description.toString().equals("Tool introduction: " + name)) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findIntroduction(group.getChildAt(i), name);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static int countExactText(View view, String text) {
        int count = view instanceof TextView && text.contentEquals(((TextView) view).getText()) ? 1 : 0;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) count += countExactText(group.getChildAt(i), text);
        }
        return count;
    }

    private static TextView findTextContaining(View view, String value) {
        if (view instanceof TextView && ((TextView) view).getText().toString().contains(value)) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = findTextContaining(group.getChildAt(i), value);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static void assertInputsVisibleAndAligned(View view, String toolId, String toolName) {
        if (view instanceof EditText) {
            EditText input = (EditText) view;
            int gravity = input.getGravity();
            input.clearFocus();
            assertEquals(toolName + " input text is visible before focus",
                    input.getResources().getColor(R.color.textDark), input.getCurrentTextColor());
            assertEquals(toolName + " input hint contrasts with its surface",
                    input.getResources().getColor(R.color.inputHint), input.getCurrentHintTextColor());
            if ("Calculation expression".equals(input.getContentDescription())) {
                assertEquals(toolName + " expression horizontal text alignment", Gravity.END,
                        gravity & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK);
                assertEquals(toolName + " expression text size", 18f,
                        input.getTextSize() / input.getResources().getDisplayMetrics().scaledDensity, 0.1f);
                assertFalse(toolName + " expression wraps", input.isSingleLine());
                assertEquals(toolName + " expression starts at the top", Gravity.TOP,
                        gravity & Gravity.VERTICAL_GRAVITY_MASK);
            } else if (input.isSingleLine()) {
                if (requiresLeftAlignedInputs(toolId)) {
                    assertEquals(toolName + " listed input horizontal alignment", Gravity.START,
                            gravity & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK);
                } else {
                    assertEquals(toolName + " unchanged single-line input horizontal alignment", Gravity.CENTER_HORIZONTAL,
                            gravity & Gravity.HORIZONTAL_GRAVITY_MASK);
                }
                assertEquals(toolName + " single-line input vertical alignment", Gravity.CENTER_VERTICAL,
                        gravity & Gravity.VERTICAL_GRAVITY_MASK);
            } else {
                assertEquals(toolName + " multiline input starts at its upper boundary", Gravity.TOP,
                        gravity & Gravity.VERTICAL_GRAVITY_MASK);
                assertEquals(toolName + " multiline input aligns to the reading edge", Gravity.START,
                        gravity & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK);
            }
            if (requiresLeftAlignedInputs(toolId)) {
                assertEquals(toolName + " listed input reading edge", Gravity.START,
                        gravity & Gravity.RELATIVE_HORIZONTAL_GRAVITY_MASK);
            }
        }
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) assertInputsVisibleAndAligned(group.getChildAt(i), toolId, toolName);
        }
    }

    private static boolean requiresLeftAlignedInputs(String id) {
        switch (id) {
            case "percentage": case "cgpa_percent": case "formula": case "hcf_lcm": case "percent_cgpa":
            case "npr_ncr": case "prime": case "probability": case "bmi": case "body_fat":
            case "calorie_burn_gain": case "menstrual_cycle": case "water": case "compound_interest":
            case "discount": case "emi": case "fd_rd": case "gst": case "loan": case "profit_loss":
            case "salary": case "savings": case "simple_interest": case "sip": case "area": case "cooking":
            case "currency": case "energy": case "fuel": case "gold": case "land": case "large_number":
            case "length": case "prefix": case "speed": case "temperature": case "volume": case "weight":
            case "age": case "age_difference": case "days": case "time": case "working_days": case "ascii":
            case "base64": case "storage": case "electric_bill": case "electric_use": case "mileage":
            case "shared_expenses": case "tip_split":
                return true;
            default: return false;
        }
    }
}
