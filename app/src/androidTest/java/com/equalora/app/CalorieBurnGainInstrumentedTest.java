package com.equalora.app;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class CalorieBurnGainInstrumentedTest {
    @Test public void healthToolCardOpensCalculatorAndCalculateResetAndFavouriteWork() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Instrumentation instrumentation = InstrumentationRegistry.getInstrumentation();
        Intent listIntent = new Intent(context, ToolListActivity.class).putExtra("category", "Health & Fitness");
        Instrumentation.ActivityMonitor monitor = instrumentation.addMonitor(ToolActivity.class.getName(), null, false);
        try (ActivityScenario<ToolListActivity> scenario = ActivityScenario.launch(listIntent)) {
            scenario.onActivity(activity -> {
                View card = findDescription(activity.findViewById(android.R.id.content),
                        "Calorie Burn & Gain Calculator, Health & Fitness, open");
                assertNotNull("new calculator card in Health & Fitness", card);
                card.performClick();
            });

            Activity opened = instrumentation.waitForMonitorWithTimeout(monitor, 5000);
            assertNotNull("calculator should open from its category card", opened);
            assertTrue(opened instanceof ToolActivity);
            ToolActivity calculator = (ToolActivity) opened;
            final boolean[] wasValid = {false};
            final boolean[] favouriteWasSaved = {false};
            instrumentation.runOnMainSync(() -> {
                View calculatorRoot=calculator.findViewById(android.R.id.content);
                assertNotNull("main calculator heading remains",findDescription(calculatorRoot,"Calorie Burn & Gain Calculator"));
                assertNull("introductory heading is removed",findText(calculatorRoot,"Calorie estimates for your day"));
                assertNotNull("shared toolbar includes this calculator's category subtitle",findText(calculatorRoot,"Health & Fitness"));
                assertNull("introductory description is removed",findText(calculatorRoot,
                        "Estimate calories burned during exercise and daily calories needed to support weight gain."));
                EditText age = (EditText) findDescription(calculator.findViewById(android.R.id.content), "Age (years)");
                EditText weight = (EditText) findDescription(calculator.findViewById(android.R.id.content), "Current weight (kg)");
                EditText height = (EditText) findDescription(calculator.findViewById(android.R.id.content), "Height (cm)");
                EditText duration = (EditText) findDescription(calculator.findViewById(android.R.id.content), "Exercise duration (minutes)");
                assertNotNull(age);assertNotNull(weight);assertNotNull(height);assertNotNull(duration);
                findDescription(calculator.findViewById(android.R.id.content), "Calculate calorie estimates").performClick();
                assertEquals("age validation appears beside its field", "Enter age as a whole number.", age.getError().toString());

                age.setText("30");weight.setText("70");height.setText("175");duration.setText("30");
                ((Spinner)findDescription(calculator.findViewById(android.R.id.content), "Sex used for BMR equation")).setSelection(1);
                ((Spinner)findDescription(calculator.findViewById(android.R.id.content), "Usual activity level")).setSelection(2);
                ((Spinner)findDescription(calculator.findViewById(android.R.id.content), "Exercise or activity")).setSelection(1);
                ((Spinner)findDescription(calculator.findViewById(android.R.id.content), "Weight goal")).setSelection(1);
                findDescription(calculator.findViewById(android.R.id.content), "Calculate calorie estimates").performClick();
                assertNotNull("BMR result should appear", findText(calculator.findViewById(android.R.id.content), "Estimated BMR"));
                assertNotNull("workout result should appear", findText(calculator.findViewById(android.R.id.content), "Estimated calories burned"));
                assertNotNull("target result should appear", findText(calculator.findViewById(android.R.id.content), "Estimated target"));
                assertTrue("result cards are visible", findText(calculator.findViewById(android.R.id.content), "Daily calorie estimates").getVisibility() == View.VISIBLE);
                boolean historyWasSaved = false;
                for (org.json.JSONObject entry : LocalStore.history(calculator, "", "Health")) {
                    if ("calorie_burn_gain".equals(entry.optString("id"))) historyWasSaved = true;
                }
                assertTrue("calculation is recorded in Health history", historyWasSaved);
                favouriteWasSaved[0] = LocalStore.isFavourite(calculator, "calorie_burn_gain");
                findDescription(calculator.findViewById(android.R.id.content), favouriteWasSaved[0] ? "Remove from favourites" : "Add to favourites").performClick();
                wasValid[0] = LocalStore.isFavourite(calculator, "calorie_burn_gain") != favouriteWasSaved[0];
                findDescription(calculator.findViewById(android.R.id.content), "Reset calorie calculator").performClick();
                assertEquals("", age.getText().toString());
                assertNull("reset clears the result cards", findText(calculator.findViewById(android.R.id.content), "Daily calorie estimates"));
                findDescription(calculator.findViewById(android.R.id.content), "Back").performClick();
            });
            instrumentation.waitForIdleSync();
            assertTrue("favourite control toggles this tool", wasValid[0]);
            assertTrue("toolbar back closes calculator", opened.isFinishing());
            scenario.onActivity(activity -> assertNotNull(findDescription(activity.findViewById(android.R.id.content),
                    "Calorie Burn & Gain Calculator, Health & Fitness, open")));
            if (LocalStore.isFavourite(context, "calorie_burn_gain") != favouriteWasSaved[0]) {
                LocalStore.toggleFavourite(context, "calorie_burn_gain");
            }
        } finally {
            instrumentation.removeMonitor(monitor);
        }
    }

    private static View findDescription(View view, String description) {
        if (description.contentEquals(view.getContentDescription() == null ? "" : view.getContentDescription())) return view;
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
        if (view instanceof TextView && text.contentEquals(((TextView)view).getText())) return (TextView)view;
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
