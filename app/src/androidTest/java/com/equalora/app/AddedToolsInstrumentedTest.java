package com.equalora.app;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class AddedToolsInstrumentedTest {
    private static Intent toolIntent(Context context, String id) {
        return new Intent(context, ToolActivity.class).putExtra("tool_id", id);
    }

    @Test public void eachNewScreenOpensWithItsSharedToolHeadingAndControls() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String[][] tools = {
                {"age_difference", "Age Difference Calculator", "Calculate difference", "Select both dates of birth. The result uses calendar years, months, and days."},
                {"working_days", "Working Days Calculator", "Count days", "The selected range is inclusive: both the start date and end date are counted."},
                {"grade", "Grade Calculator", "Calculate grade", "Your percentage is calculated from total marks, so subjects with different maximum marks are weighted correctly."},
                {"radix_converter", "Binary, Octal, Decimal and Hexadecimal Converter", "Convert", "Convert binary, octal, decimal, and hexadecimal integers. Leading zeros are accepted; values use arbitrary-precision integers."},
                {"ascii", "ASCII Converter", "Convert", "Text-to-ASCII lists decimal codes. In ASCII-to-text mode, separate one or more decimal values with spaces or commas."},
                {"base64", "Base64 Encoder/Decoder", "Convert", "Encode or decode Base64"},
                {"body_fat", "Body Fat Estimator", "Estimate body fat", "U.S. Navy circumference method for adults. Enter the measurements requested for the selected formula."}
        };
        for (String[] tool : tools) {
            try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, tool[0]))) {
                scenario.onActivity(activity -> {
                    View root = activity.findViewById(android.R.id.content);
                    assertNotNull("shared tool title for " + tool[0], findDescription(root, tool[1]));
                    assertNull("intro description removed for " + tool[0], findText(root, tool[3]));
                    assertNotNull("shared favourites control for " + tool[0], findDescription(root, "Add to favourites") != null
                            ? findDescription(root, "Add to favourites") : findDescription(root, "Remove from favourites"));
                    assertNotNull("main action for " + tool[0], findText(root, tool[2]));
                    assertNotNull("result copy control for " + tool[0], findDescription(root, "Copy result to clipboard"));
                });
            }
        }
    }

    @Test public void ageAndWorkingDaysScreensCalculateInclusiveCalendarResults() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, "age_difference"))) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                EditText first = (EditText) findDescription(root, "Person 1 date of birth, tap to select");
                EditText second = (EditText) findDescription(root, "Person 2 date of birth, tap to select");
                first.setText("2000-02-29"); second.setText("2001-02-28"); findText(root, "Calculate difference").performClick();
                assertTrue(findText(root, "Person 1 is older by 1 years, 0 months, 0 days.") != null);
            });
        }
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, "working_days"))) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                ((EditText) findDescription(root, "Start date, tap to select")).setText("2024-03-01");
                ((EditText) findDescription(root, "End date, tap to select")).setText("2024-03-04");
                RadioGroup weekends = (RadioGroup) findDescription(root, "Weekend exclusion options");
                assertTrue(findText(root, "Exclude Saturdays") instanceof RadioButton);
                assertTrue(findText(root, "Exclude Sundays") instanceof RadioButton);
                assertTrue(findText(root, "Exclude Both Saturdays and Sundays") instanceof RadioButton);
                assertTrue(findText(root, "Count all days") instanceof RadioButton);
                weekends.check(((RadioButton) findText(root, "Exclude Both Saturdays and Sundays")).getId());
                findText(root, "Count days").performClick();
                assertTrue(findText(root, "2 working days") != null);
                assertTrue(findText(root, "2 non-working days out of 4 total. Inclusive range: start and end dates are counted. Saturdays, Sundays, and selected holidays are excluded.") != null);
                weekends.check(((RadioButton) findText(root, "Exclude Saturdays")).getId());
                findText(root, "Count days").performClick();
                assertTrue(findText(root, "3 working days") != null);
                assertTrue(findText(root, "Saturdays and selected holidays are excluded.") != null);
                weekends.check(((RadioButton) findText(root, "Exclude Sundays")).getId());
                findText(root, "Count days").performClick();
                assertTrue(findText(root, "3 working days") != null);
                assertTrue(findText(root, "Sundays and selected holidays are excluded.") != null);
            });
        }
    }

    @Test public void gradeAndRadixScreensCalculateWeightedAndLargeIntegerResults() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, "grade"))) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                ((EditText) findDescription(root, "Subject 1")).setText("Course A");
                ((EditText) findDescription(root, "Obtained marks")).setText("80");
                ((EditText) findDescription(root, "Maximum marks")).setText("100");
                findTextContaining(root, "Add subject").performClick();
                ((EditText) findDescription(root, "Subject 2")).setText("Course B");
                EditText[] obtained = findAllEditTexts(root, "Obtained marks");
                EditText[] maximum = findAllEditTexts(root, "Maximum marks");
                obtained[1].setText("45"); maximum[1].setText("50");
                findText(root, "Calculate grade").performClick();
                assertTrue(findText(root, "B grade · 83.33%") != null);
                assertTrue(findText(root, "Total obtained: 125 / 150 marks. Percentage = total obtained ÷ total maximum × 100.") != null);
            });
        }
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, "radix_converter"))) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                ((EditText) findDescription(root, "Value")).setText("10000000000000000");
                ((Spinner) findDescription(root, "Source base")).setSelection(3);
                ((Spinner) findDescription(root, "Destination base")).setSelection(2);
                findText(root, "Convert").performClick();
                assertTrue(findText(root, "18446744073709551616") != null);
            });
        }
    }

    @Test public void asciiBase64AndBodyFatScreensRunTheirCoreConversions() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, "ascii"))) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                ((EditText) findDescription(root, "Input")).setText("A z"); findText(root, "Convert").performClick();
                assertTrue(findText(root, "65 32 122") != null);
                Spinner mode = (Spinner) findDescription(root, "Mode"); mode.setSelection(1);
            });
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                ((EditText) findDescription(root, "Input")).setText("65, 32 122"); findText(root, "Convert").performClick();
                assertTrue(findText(root, "A z") != null);
            });
        }
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, "base64"))) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                ((EditText) findDescription(root, "Input")).setText("Equalora ✓🙂"); findText(root, "Convert").performClick();
                assertTrue(findText(root, "RXF1YWxvcmEg4pyT8J+Zgg==") != null);
                assertNotNull(findText(root, "Base64 is an encoding format, not encryption or a security mechanism."));
            });
        }
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, "body_fat"))) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                ((EditText) findDescription(root, "Age")).setText("35");
                ((EditText) findDescription(root, "Height")).setText("180");
                ((EditText) findDescription(root, "Weight")).setText("80");
                ((EditText) findDescription(root, "Waist / abdomen circumference")).setText("90");
                ((EditText) findDescription(root, "Neck circumference")).setText("40");
                findText(root, "Estimate body fat").performClick();
                assertNotNull(findTextContaining(root, "% estimated body fat"));
                assertNotNull(findText(root, "Formula and limits"));
                assertNotNull(findTextContaining(root, "This is an estimate, not a medical diagnosis."));
            });
        }
    }

    @Test public void addedToolScrollsToSuccessfulOutputButNotValidationErrors() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(toolIntent(context, "body_fat"))) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                ScrollView scroll = findScrollView(root);
                assertNotNull(scroll);
                scroll.scrollTo(0, 0);
                findText(root, "Estimate body fat").performClick();
                assertEquals("invalid input does not trigger a result scroll", 0, scroll.getScrollY());

                ((EditText) findDescription(root, "Age")).setText("35");
                ((EditText) findDescription(root, "Height")).setText("180");
                ((EditText) findDescription(root, "Weight")).setText("80");
                ((EditText) findDescription(root, "Waist / abdomen circumference")).setText("90");
                ((EditText) findDescription(root, "Neck circumference")).setText("40");
                findText(root, "Estimate body fat").performClick();
            });
            SystemClock.sleep(500);
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                TextView result = findTextContaining(root, "% estimated body fat");
                assertNotNull(result);
                View resultCard = (View) result.getParent();
                Rect visible = new Rect();
                assertTrue("the successful result card is brought into view", resultCard.getGlobalVisibleRect(visible));
                assertEquals("the result card is fully visible", resultCard.getHeight(), visible.height());
            });
        }
    }

    @Test public void splitExpensesResetClearsOnlyTheToolInputsAndResults() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        SharedPreferences prefs = context.getSharedPreferences("equalora_expense_group", Context.MODE_PRIVATE);
        String oldName = prefs.getString("name", null);
        String oldPeople = prefs.getString("people", null);
        String oldExpenses = prefs.getString("expenses", null);
        Set<String> existingHistoryIds = new HashSet<>();
        for (JSONObject entry : LocalStore.history(context, "", "All")) {
            String entryId = entry.optString("entry_id", "");
            if (!entryId.isEmpty()) existingHistoryIds.add(entryId);
        }
        prefs.edit().remove("name").remove("people").remove("expenses").commit();
        try (ActivityScenario<SharedExpensesActivity> scenario = ActivityScenario.launch(
                new Intent(context, SharedExpensesActivity.class))) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                EditText group = findInputByHint(root, "a name for this group");
                EditText people = findInputByHint(root, "Separate names with commas");
                EditText description = findInputByHint(root, "What was this expense for?");
                EditText amount = findInputByHint(root, "the amount paid");
                assertNotNull(group); assertNotNull(people); assertNotNull(description); assertNotNull(amount);
                group.setText("Trip"); people.setText("Maya, Leo");
                findText(root, "Save group").performClick();
                description.setText("Dinner"); amount.setText("90");
                findTextContaining(root, "Add expense").performClick();
                assertNotNull(findTextContaining(root, "Dinner · Maya paid"));

                findText(root, "Reset").performClick();
                assertEquals("", group.getText().toString());
                assertEquals("", people.getText().toString());
                assertEquals("", description.getText().toString());
                assertEquals("", amount.getText().toString());
                assertNotNull(findText(root, "Add an expense to see each person's share and settlement."));
                assertNull(findTextContaining(root, "Dinner · Maya paid"));
            });
        } finally {
            SharedPreferences.Editor edit = prefs.edit();
            if (oldName == null) edit.remove("name"); else edit.putString("name", oldName);
            if (oldPeople == null) edit.remove("people"); else edit.putString("people", oldPeople);
            if (oldExpenses == null) edit.remove("expenses"); else edit.putString("expenses", oldExpenses);
            edit.apply();
            for (JSONObject entry : LocalStore.history(context, "", "All")) {
                String entryId = entry.optString("entry_id", "");
                if (!entryId.isEmpty() && !existingHistoryIds.contains(entryId)) LocalStore.removeHistory(context, entryId);
            }
        }
    }

    private static EditText[] findAllEditTexts(View view, String description) {
        java.util.ArrayList<EditText> found = new java.util.ArrayList<>(); collectEditTexts(view, description, found);
        return found.toArray(new EditText[0]);
    }
    private static void collectEditTexts(View view, String description, java.util.List<EditText> found) {
        if (view instanceof EditText && description.contentEquals(view.getContentDescription() == null ? "" : view.getContentDescription())) found.add((EditText) view);
        if (view instanceof ViewGroup) { ViewGroup group = (ViewGroup) view; for (int i=0;i<group.getChildCount();i++) collectEditTexts(group.getChildAt(i), description, found); }
    }
    private static View findDescription(View view, String description) {
        if (description.contentEquals(view.getContentDescription() == null ? "" : view.getContentDescription())) return view;
        if (view instanceof ViewGroup) { ViewGroup group=(ViewGroup)view; for(int i=0;i<group.getChildCount();i++){View found=findDescription(group.getChildAt(i),description);if(found!=null)return found;} }
        return null;
    }
    private static EditText findInputByHint(View view, String hint) {
        if (view instanceof EditText && hint.contentEquals(((EditText) view).getHint())) return (EditText) view;
        if (view instanceof ViewGroup) {
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++){EditText found=findInputByHint(group.getChildAt(i),hint);if(found!=null)return found;}
        }
        return null;
    }
    private static TextView findText(View view, String value) {
        if (view instanceof TextView && value.contentEquals(((TextView)view).getText())) return (TextView)view;
        if (view instanceof ViewGroup) { ViewGroup group=(ViewGroup)view; for(int i=0;i<group.getChildCount();i++){TextView found=findText(group.getChildAt(i),value);if(found!=null)return found;} }
        return null;
    }
    private static TextView findTextContaining(View view, String value) {
        if (view instanceof TextView && ((TextView)view).getText().toString().contains(value)) return (TextView)view;
        if (view instanceof ViewGroup) { ViewGroup group=(ViewGroup)view; for(int i=0;i<group.getChildCount();i++){TextView found=findTextContaining(group.getChildAt(i),value);if(found!=null)return found;} }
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
}
