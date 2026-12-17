package com.equalora.app;

import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.util.HashSet;
import java.util.Set;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class MenstrualCycleInstrumentedTest {
    @Test public void predictorIsInHealthToolsAndShowsOnlyPeriodPredictionFeatures() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        assertEquals("Health & Fitness", ToolCatalog.find("menstrual_cycle").category);
        assertTrue(ToolCatalog.category("Health & Fitness").stream()
                .anyMatch(tool -> tool.id.equals("menstrual_cycle")));
        assertTrue(ToolCatalog.search("menstrual").stream().anyMatch(tool -> tool.id.equals("menstrual_cycle")));
        Set<String> previousHistoryIds = new HashSet<>();
        for (JSONObject entry : LocalStore.history(context, "", "All"))
            previousHistoryIds.add(entry.optString("entry_id"));
        String[] createdHistoryId = {null};

        Intent intent = new Intent(context, ToolActivity.class).putExtra("tool_id", "menstrual_cycle");
        try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(intent)) {
            scenario.onActivity(activity -> {
                View root = activity.findViewById(android.R.id.content);
                assertNotNull(findDescription(root, "Menstrual Cycle Predictor"));
                assertNotNull(findText(root, "Period calendar"));
                assertNotNull(findText(root, "Next period date"));
                assertNotNull(findText(root, "Estimated ovulation date"));
                assertNotNull(findText(root, "Estimated fertile period"));
                assertNull(findText(root, "Symptom tracker"));
                assertNull(findText(root, "Saved symptoms"));
                assertNull(findText(root, "Cycle history"));
                assertNull(findText(root, "Optional reminders"));

                ((EditText) findDescription(root, "Period start date")).setText("2024-11-01");
                ((EditText) findDescription(root, "Period end date")).setText("2024-11-05");
                ((EditText) findDescription(root, "Menstrual cycle length in days")).setText("28");
                TextView calculate = findText(root, "Calculate");
                assertNotNull(calculate);
                assertTrue(calculate.getHeight() >= Math.round(48 * activity.getResources().getDisplayMetrics().density));
                calculate.performClick();

                assertNotNull(findText(root, MenstrualCycleData.displayDate("2024-11-29")));
                assertNotNull(findText(root, MenstrualCycleData.displayDate("2024-11-15")));
                assertNotNull(findText(root, MenstrualCycleData.displayDate("2024-11-10") + " – "
                        + MenstrualCycleData.displayDate("2024-11-16")));
                assertNotNull(findDescriptionContaining(root, "Period date, " + MenstrualCycleData.displayDate("2024-11-01")));
                assertNotNull(findDescriptionContaining(root, "Next period, " + MenstrualCycleData.displayDate("2024-11-29")));
                assertNotNull(findDescriptionContaining(root, "Ovulation, " + MenstrualCycleData.displayDate("2024-11-15")));
                assertNotNull(findDescriptionContaining(root, "Fertile window, " + MenstrualCycleData.displayDate("2024-11-10")));

                for (JSONObject entry : LocalStore.history(activity, "", "All")) {
                    String entryId = entry.optString("entry_id");
                    if ("menstrual_cycle".equals(entry.optString("id")) && !previousHistoryIds.contains(entryId)) {
                        createdHistoryId[0] = entryId;
                        assertEquals("Menstrual Cycle Predictor", entry.optString("name"));
                        assertEquals("Health & Fitness", entry.optString("category"));
                        assertTrue(entry.optString("input").contains("Period start: " + MenstrualCycleData.displayDate("2024-11-01")));
                        assertTrue(entry.optString("input").contains("Period end: " + MenstrualCycleData.displayDate("2024-11-05")));
                        assertTrue(entry.optString("input").contains("Cycle length: 28 days"));
                        assertTrue(entry.optString("result").contains("Next period: " + MenstrualCycleData.displayDate("2024-11-29")));
                        assertTrue(entry.optString("result").contains("Ovulation: " + MenstrualCycleData.displayDate("2024-11-15")));
                        assertTrue(entry.optString("result").contains("Fertile window: " + MenstrualCycleData.displayDate("2024-11-10")
                                + " – " + MenstrualCycleData.displayDate("2024-11-16")));
                        assertTrue(entry.optLong("time") > 0);
                        break;
                    }
                }
                assertNotNull("A successful tracker calculation should be recorded in History", createdHistoryId[0]);
            });
        } finally {
            if (createdHistoryId[0] != null) LocalStore.removeHistory(context, createdHistoryId[0]);
        }
    }

    private static View findDescription(View view, String description) {
        if (description.contentEquals(view.getContentDescription() == null ? "" : view.getContentDescription())) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findDescription(group.getChildAt(i), description);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static View findDescriptionContaining(View view, String description) {
        CharSequence value = view.getContentDescription();
        if (value != null && value.toString().contains(description)) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findDescriptionContaining(group.getChildAt(i), description);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static TextView findText(View view, String text) {
        if (view instanceof TextView && text.contentEquals(((TextView) view).getText())) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = findText(group.getChildAt(i), text);
                if (found != null) return found;
            }
        }
        return null;
    }
}
