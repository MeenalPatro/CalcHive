package com.equalora.app;

import android.content.Context;
import android.content.Intent;
import android.app.DatePickerDialog;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.Espresso;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isDialog;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withClassName;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class DatePickerThemeInstrumentedTest {
    @Test public void menstrualCalendarDatesKeepReadableContrastInBothThemes() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String previousTheme = LocalStore.theme(context);
        try {
            for (String theme : new String[]{"Light", "Dark"}) {
                LocalStore.theme(context, theme);
                Intent intent = new Intent(context, ToolActivity.class).putExtra("tool_id", "menstrual_cycle");
                try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(intent)) {
                    scenario.onActivity(activity -> {
                        TextView calendarTitle = findText(activity.findViewById(android.R.id.content), "Period calendar");
                        assertNotNull(calendarTitle);
                        GridLayout grid = findGrid((ViewGroup) calendarTitle.getParent());
                        assertNotNull(grid);
                        assertEquals(49, grid.getChildCount());
                        for (int i = 7; i < grid.getChildCount(); i++) {
                            ViewGroup dateCell = (ViewGroup) grid.getChildAt(i);
                            TextView date = findFirstText(dateCell);
                            GradientDrawable fill = (GradientDrawable) dateCell.getBackground();
                            assertTrue(theme + " calendar date has readable contrast: " + date.getContentDescription(),
                                    contrast(date.getCurrentTextColor(), fill.getColor().getDefaultColor()) >= 4.5);
                        }
                    });
                }
            }
        } finally {
            restoreTheme(context, previousTheme);
        }
    }

    @Test public void everyNativeDatePickerOpensInLightAndDarkThemes() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String previousTheme = LocalStore.theme(context);
        String[] dateTools = {"age", "age_difference", "working_days", "days", "menstrual_cycle"};
        try {
            for (String theme : new String[]{"Light", "Dark"}) {
                LocalStore.theme(context, theme);
                for (String id : dateTools) {
                    Intent intent = new Intent(context, ToolActivity.class).putExtra("tool_id", id);
                    try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(intent)) {
                        scenario.onActivity(activity -> {
                            EditText field = findFirstInput(activity.findViewById(android.R.id.content));
                            assertNotNull(id + " date input exists", field);
                            field.performClick();
                        });
                        onView(withClassName(equalTo(DatePicker.class.getName())))
                                .inRoot(isDialog()).check(matches(isDisplayed()));
                        onView(androidx.test.espresso.matcher.ViewMatchers.withId(android.R.id.button1))
                                .inRoot(isDialog()).check(matches(isDisplayed()));
                        onView(androidx.test.espresso.matcher.ViewMatchers.withId(android.R.id.button2))
                                .inRoot(isDialog()).check(matches(isDisplayed()));
                        Espresso.pressBack();
                    }
                }
            }
        } finally {
            restoreTheme(context, previousTheme);
        }
    }

    @Test public void datePickerActionButtonsUsePlainThemeAwareTextColors() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String previousTheme = LocalStore.theme(context);
        try {
            for (String theme : new String[]{"Light", "Dark"}) {
                LocalStore.theme(context, theme);
                try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(
                        new Intent(context, ToolActivity.class).putExtra("tool_id", "age"))) {
                    scenario.onActivity(activity -> {
                        DatePickerDialog dialog = new DatePickerDialog(activity, R.style.Theme_Equalora_DatePicker,
                                (view, year, month, day) -> {}, 2025, 0, 1);
                        ThemeController.showDatePicker(activity, dialog);
                        for (Button button : new Button[]{dialog.getButton(DatePickerDialog.BUTTON_POSITIVE),
                                dialog.getButton(DatePickerDialog.BUTTON_NEGATIVE)}) {
                            assertNotNull(button);
                            assertTrue(button.isShown());
                            int expectedTextColor = "Dark".equals(theme) ? Color.WHITE : Color.BLACK;
                            assertEquals("action text follows " + theme + " mode", expectedTextColor,
                                    button.getCurrentTextColor());
                            assertEquals("action button has no background in " + theme, null,
                                    button.getBackground());
                            assertTrue("action remains clickable in " + theme, button.isClickable());
                        }
                        dialog.dismiss();
                    });
                }
            }
        } finally {
            restoreTheme(context, previousTheme);
        }
    }

    @Test public void cycleEventDatesUseTheirRequestedColorsInBothThemes() {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        String previousTheme = LocalStore.theme(context);
        try {
            for (String theme : new String[]{"Light", "Dark"}) {
                LocalStore.theme(context, theme);
                try (ActivityScenario<ToolActivity> scenario = ActivityScenario.launch(
                        new Intent(context, ToolActivity.class).putExtra("tool_id", "menstrual_cycle"))) {
                    scenario.onActivity(activity -> {
                        View root = activity.findViewById(android.R.id.content);
                        ((EditText) findDescription(root, "Period start date")).setText("2024-11-01");
                        ((EditText) findDescription(root, "Period end date")).setText("2024-11-05");
                        ((EditText) findDescription(root, "Menstrual cycle length in days")).setText("28");
                        findText(root, "Calculate  →").performClick();

                        int period = activity.getResources().getColor(R.color.calendarPeriod);
                        int predicted = activity.getResources().getColor(R.color.calendarPredictedPeriod);
                        int fertile = activity.getResources().getColor(R.color.calendarFertile);
                        int ovulation = activity.getResources().getColor(R.color.calendarOvulation);
                        assertEquals(period, cellColor(findDescriptionContaining(root,
                                "Period date, " + MenstrualCycleData.displayDate("2024-11-01"))));
                        assertEquals(predicted, cellColor(findDescriptionContaining(root,
                                "Next period, " + MenstrualCycleData.displayDate("2024-11-29"))));
                        assertEquals(fertile, cellColor(findDescriptionContaining(root,
                                "Fertile window, " + MenstrualCycleData.displayDate("2024-11-10"))));
                        View ovulationCell = findDescriptionContaining(root,
                                "Fertile window, Ovulation, " + MenstrualCycleData.displayDate("2024-11-15"));
                        assertEquals(ovulation, cellColor(ovulationCell));
                        assertTrue("overlapping fertile date retains a pink marker", hasMarker(ovulationCell, fertile));
                    });
                }
            }
        } finally {
            restoreTheme(context, previousTheme);
        }
    }

    private static void restoreTheme(Context context, String theme) {
        LocalStore.theme(context, theme);
        AppCompatDelegate.setDefaultNightMode("Dark".equals(theme)
                ? AppCompatDelegate.MODE_NIGHT_YES
                : "Auto".equals(theme) ? AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                : AppCompatDelegate.MODE_NIGHT_NO);
    }

    private static GridLayout findGrid(ViewGroup group) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child instanceof GridLayout) return (GridLayout) child;
            if (child instanceof ViewGroup) {
                GridLayout found = findGrid((ViewGroup) child);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static TextView findText(View view, String expected) {
        if (view instanceof TextView && expected.contentEquals(((TextView) view).getText())) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = findText(group.getChildAt(i), expected);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static TextView findFirstText(View view) {
        if (view instanceof TextView) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView found = findFirstText(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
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
        return null;
    }

    private static View findDescriptionContaining(View view, String expected) {
        CharSequence description = view.getContentDescription();
        if (description != null && description.toString().contains(expected)) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View found = findDescriptionContaining(group.getChildAt(i), expected);
                if (found != null) return found;
            }
        }
        return null;
    }

    private static int cellColor(View view) {
        assertNotNull(view);
        return ((GradientDrawable) view.getBackground()).getColor().getDefaultColor();
    }

    private static boolean hasMarker(View view, int color) {
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (child.getBackground() instanceof GradientDrawable) {
                    GradientDrawable fill = (GradientDrawable) child.getBackground();
                    if (fill.getShape() == GradientDrawable.OVAL && fill.getColor() != null
                            && fill.getColor().getDefaultColor() == color) return true;
                }
                if (hasMarker(child, color)) return true;
            }
        }
        return false;
    }

    private static EditText findFirstInput(View view) {
        if (view instanceof EditText) return (EditText) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                EditText found = findFirstInput(group.getChildAt(i));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static double contrast(int foreground, int background) {
        double first = luminance(foreground), second = luminance(background);
        return (Math.max(first, second) + 0.05) / (Math.min(first, second) + 0.05);
    }

    private static double luminance(int color) {
        double red = channel((color >> 16) & 0xff), green = channel((color >> 8) & 0xff), blue = channel(color & 0xff);
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue;
    }

    private static double channel(int value) {
        double normalized = value / 255.0;
        return normalized <= 0.04045 ? normalized / 12.92 : Math.pow((normalized + 0.055) / 1.055, 2.4);
    }
}
